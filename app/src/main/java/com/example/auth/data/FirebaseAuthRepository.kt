package com.example.auth.data

import android.app.Activity
import android.content.Context
import android.util.Log
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.domain.model.AuthUser
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.auth.domain.repository.AuthRepository
import com.example.data.local.ConnectivityObserver
import com.example.data.remote.AutomationRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.diagnoseFirebaseSetup
import com.example.data.remote.safeFirebaseAuth
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

class FirebaseAuthRepository(
  private val context: Context,
  private val googleSignInManager: GoogleSignInManager,
  private val sessionManager: SessionManager,
  private val automationRepository: AutomationRepository,
  private val connectivityObserver: ConnectivityObserver,
) : AuthRepository {

  companion object {
    private const val TAG = "FirebaseAuthRepo"
  }

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private val authMutex = Mutex()
  private val firebaseAuth: FirebaseAuth? get() = safeFirebaseAuth(context)

  private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Initializing)
  override val authState: StateFlow<AuthUiState> = _authState.asStateFlow()

  override val isFirebaseConfigured: Boolean
    get() = firebaseAuth != null && googleSignInManager.hasValidOAuthClientConfig()

  override val firebaseConfigError: String?
    get() = diagnoseFirebaseSetup(context)

  init {
    firebaseAuth?.let { auth ->
      scope.launch {
        auth.authStateFlow().collect { user ->
          val current = _authState.value
          if (user == null && current is AuthUiState.Authenticated && !current.session.isLocalSandbox) {
            sessionManager.clearSession(current.session.user.uid)
            _authState.value = AuthUiState.SignedOut
          }
        }
      }
    }
  }

  override suspend fun checkExistingSession(): AuthUiState =
    authMutex.withLock {
      _authState.value = AuthUiState.CheckingSession
      val auth = firebaseAuth
      if (auth == null) {
        val persisted = sessionManager.readPersistedSession()
        if (persisted?.isLocalSandbox == true) {
          val sandbox = sessionManager.saveLocalSandboxSession()
          _authState.value = AuthUiState.Authenticated(sandbox)
          return@withLock AuthUiState.Authenticated(sandbox)
        }
        _authState.value = AuthUiState.SignedOut
        return@withLock AuthUiState.SignedOut
      }

      val currentUser = auth.currentUser
      if (currentUser != null) {
        return@withLock validateAndRestoreUser(currentUser)
      }

      // Check existing persisted local mode cleanly without forcing Google One-Tap popup on launch
      val persisted = sessionManager.readPersistedSession()
      if (persisted?.isLocalSandbox == true) {
        val sandbox = sessionManager.saveLocalSandboxSession()
        _authState.value = AuthUiState.Authenticated(sandbox)
        return@withLock AuthUiState.Authenticated(sandbox)
      }

      _authState.value = AuthUiState.SignedOut
      AuthUiState.SignedOut
    }

  override suspend fun signInWithGoogle(activity: Activity?): AuthUiState =
    authMutex.withLock {
      val auth = firebaseAuth
      if (auth == null) {
        val err =
          AuthUiState.AuthenticationFailed(
            "Firebase Authentication is not configured (missing or placeholder google-services.json).",
            isRetryable = false,
          )
        _authState.value = err
        return@withLock err
      }

      val isOnline = runCatching { connectivityObserver.isOnline.first() }.getOrDefault(true)
      if (!isOnline) {
        val offline =
          AuthUiState.NetworkUnavailable(
            "No internet connection detected. Reconnect to sign in with Google."
          )
        _authState.value = offline
        return@withLock offline
      }

      _authState.value = AuthUiState.GoogleAccountSelection
      when (val credResult = googleSignInManager.launchInteractiveSignIn(activity)) {
        is GoogleCredentialResult.Success -> {
          completeFirebaseCredentialSignIn(auth, credResult.idToken)
        }
        is GoogleCredentialResult.Cancelled -> {
          _authState.value = AuthUiState.SignedOut
          AuthUiState.SignedOut
        }
        is GoogleCredentialResult.NoGoogleAccount -> {
          val err =
            AuthUiState.AuthenticationFailed(
              "No Google account is available on this device. Add a Google account in device settings and retry."
            )
          _authState.value = err
          err
        }
        is GoogleCredentialResult.NetworkError -> {
          val netErr = AuthUiState.NetworkUnavailable(credResult.message)
          _authState.value = netErr
          netErr
        }
        is GoogleCredentialResult.Failure -> {
          val err = AuthUiState.AuthenticationFailed(credResult.message)
          _authState.value = err
          err
        }
      }
    }

  override suspend fun signInWithEmail(
    email: String,
    password: String,
    createAccountIfMissing: Boolean,
  ): AuthUiState =
    authMutex.withLock {
      val cleanEmail = email.trim()
      if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
        val err = AuthUiState.AuthenticationFailed("Enter a valid email address.", isRetryable = true)
        _authState.value = err
        return@withLock err
      }
      if (password.length < 6) {
        val err = AuthUiState.AuthenticationFailed("Password must be at least 6 characters.", isRetryable = true)
        _authState.value = err
        return@withLock err
      }
      val auth = firebaseAuth
      if (auth == null) {
        val err =
          AuthUiState.AuthenticationFailed(
            "Firebase Authentication is not configured (missing or placeholder google-services.json).",
            isRetryable = false,
          )
        _authState.value = err
        return@withLock err
      }
      val isOnline = runCatching { connectivityObserver.isOnline.first() }.getOrDefault(true)
      if (!isOnline) {
        val offline = AuthUiState.NetworkUnavailable("No internet connection detected. Reconnect to sign in.")
        _authState.value = offline
        return@withLock offline
      }

      _authState.value = AuthUiState.Authenticating
      try {
        val result =
          if (createAccountIfMissing) {
            auth.createUserWithEmailAndPassword(cleanEmail, password).await()
          } else {
            auth.signInWithEmailAndPassword(cleanEmail, password).await()
          }
        val user =
          result.user
            ?: run {
              val err = AuthUiState.AuthenticationFailed("Firebase returned no authenticated user.")
              _authState.value = err
              return@withLock err
            }
        finalizeAuthenticatedFirebaseUser(user)
      } catch (e: CancellationException) {
        throw e
      } catch (_: FirebaseNetworkException) {
        val netState = AuthUiState.NetworkUnavailable("Network unavailable while signing in.")
        _authState.value = netState
        netState
      } catch (e: FirebaseAuthInvalidUserException) {
        val err = AuthUiState.AuthenticationFailed("No account found for $cleanEmail. Toggle 'Create Account' to register.")
        _authState.value = err
        err
      } catch (e: FirebaseAuthInvalidCredentialsException) {
        val err = AuthUiState.AuthenticationFailed("Incorrect email or password.")
        _authState.value = err
        err
      } catch (e: FirebaseAuthUserCollisionException) {
        val err = AuthUiState.AuthenticationFailed("An account already exists for $cleanEmail. Switch to Sign In.")
        _authState.value = err
        err
      } catch (e: FirebaseAuthException) {
        val err = AuthUiState.AuthenticationFailed(e.localizedMessage ?: "Sign-in rejected (${e.errorCode}).")
        _authState.value = err
        err
      } catch (e: Exception) {
        val err = AuthUiState.AuthenticationFailed(e.localizedMessage ?: "Email sign-in failed unexpectedly.")
        _authState.value = err
        err
      }
    }

  override suspend fun refreshSessionIfNeeded(): Result<AuthSession> =
    authMutex.withLock {
      val auth = firebaseAuth
      val currentUser = auth?.currentUser
      if (currentUser == null) {
        return@withLock Result.failure(IllegalStateException("Not authenticated"))
      }
      val persistedWs = sessionManager.readPersistedSession()?.activeWorkspaceId ?: "ws_default"
      val refreshed = sessionManager.refreshFirebaseSessionIfNeeded(currentUser, persistedWs, forceRefresh = false)
      if (refreshed.isSuccess) {
        val session = refreshed.getOrThrow()
        _authState.value = AuthUiState.Authenticated(session)
      } else {
        clearAndExpireSessionLocked("Session token refresh failed. Please sign in again.")
      }
      refreshed
    }

  override suspend fun signOut(): AuthUiState =
    authMutex.withLock {
      val uid = firebaseAuth?.currentUser?.uid
      sessionManager.clearSession(uid)
      googleSignInManager.clearCredentialState()
      try {
        firebaseAuth?.signOut()
      } catch (e: Exception) {
        Log.w(TAG, "FirebaseAuth signOut notice: ${e.javaClass.simpleName}")
      }
      _authState.value = AuthUiState.SignedOut
      AuthUiState.SignedOut
    }

  override suspend fun enterLocalSandbox(): AuthUiState =
    authMutex.withLock {
      val session = sessionManager.saveLocalSandboxSession()
      _authState.value = AuthUiState.Authenticated(session)
      AuthUiState.Authenticated(session)
    }

  override suspend fun handleSessionExpired(reason: String) {
    authMutex.withLock {
      clearAndExpireSessionLocked(reason)
    }
  }

  private suspend fun clearAndExpireSessionLocked(reason: String) {
    val uid = firebaseAuth?.currentUser?.uid
    sessionManager.clearSession(uid)
    googleSignInManager.clearCredentialState()
    runCatching { firebaseAuth?.signOut() }
    _authState.value = AuthUiState.AuthenticationFailed(reason, isRetryable = true)
  }

  private suspend fun completeFirebaseCredentialSignIn(
    auth: FirebaseAuth,
    idToken: String,
  ): AuthUiState {
    if (idToken.isBlank()) {
      val err = AuthUiState.AuthenticationFailed("Google returned an empty identity token.")
      _authState.value = err
      return err
    }
    _authState.value = AuthUiState.Authenticating
    return try {
      val firebaseCred = GoogleAuthProvider.getCredential(idToken, null)
      val authResult = auth.signInWithCredential(firebaseCred).await()
      val user =
        authResult.user
          ?: run {
            val err = AuthUiState.AuthenticationFailed("Firebase authentication returned no user profile.")
            _authState.value = err
            return err
          }
      finalizeAuthenticatedFirebaseUser(user)
    } catch (e: CancellationException) {
      throw e
    } catch (_: FirebaseNetworkException) {
      val netState = AuthUiState.NetworkUnavailable("Network unavailable while validating Google sign-in.")
      _authState.value = netState
      netState
    } catch (e: FirebaseAuthException) {
      val err =
        AuthUiState.AuthenticationFailed(
          sanitizeAuthErrorMessage(
            e.localizedMessage ?: "Firebase authentication rejected the credential (${e.errorCode})."
          )
        )
      _authState.value = err
      err
    } catch (e: Exception) {
      val msg = e.localizedMessage.orEmpty()
      val state =
        if (msg.contains("network", ignoreCase = true) ||
          msg.contains("timeout", ignoreCase = true) ||
          msg.contains("unable to resolve host", ignoreCase = true)
        ) {
          AuthUiState.NetworkUnavailable("Network unavailable while validating Google sign-in.")
        } else {
          AuthUiState.AuthenticationFailed(
            sanitizeAuthErrorMessage(msg.ifBlank { "Authentication failed unexpectedly." })
          )
        }
      _authState.value = state
      state
    }
  }

  private fun sanitizeAuthErrorMessage(raw: String): String =
    raw.replace(Regex("eyJ[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.?[A-Za-z0-9_-]*"), "[REDACTED]")

  private suspend fun finalizeAuthenticatedFirebaseUser(user: FirebaseUser): AuthUiState {
    _authState.value = AuthUiState.CreatingAccount
    runCatching {
      withTimeoutOrNull(8_000L) {
        automationRepository.ensureOperatorAndDefaultWorkspace(user).onFailure { err ->
          Log.w(TAG, "Workspace provisioning returned failure: ${err.localizedMessage}")
        }
      }
    }.onFailure { err ->
      if (err is CancellationException) throw err
      Log.w(TAG, "Workspace provisioning skipped: ${err.javaClass.simpleName}")
    }

    _authState.value = AuthUiState.LoadingWorkspace
    val persistedWs = sessionManager.readPersistedSession()?.activeWorkspaceId ?: "ws_default"
    val sessionRes = sessionManager.refreshFirebaseSessionIfNeeded(user, persistedWs, forceRefresh = false)
    return sessionRes.fold(
      onSuccess = { session ->
        _authState.value = AuthUiState.Authenticated(session)
        AuthUiState.Authenticated(session)
      },
      onFailure = { err ->
        val failState =
          AuthUiState.AuthenticationFailed(err.localizedMessage ?: "Failed to verify session token.")
        _authState.value = failState
        failState
      },
    )
  }

  private suspend fun validateAndRestoreUser(user: FirebaseUser): AuthUiState {
    val persistedWs = sessionManager.readPersistedSession()?.activeWorkspaceId ?: "ws_default"
    val isOnline = runCatching { connectivityObserver.isOnline.first() }.getOrDefault(true)
    if (!isOnline) {
      val cached = sessionManager.readPersistedSession()
      if (cached != null && cached.uid == user.uid && !sessionManager.isSessionExpired(cached.expiresAtEpochMs)) {
        val session =
          AuthSession(
            user =
              AuthUser(
                uid = user.uid,
                displayName = user.displayName ?: cached.displayName.ifBlank { "LWflow Operator" },
                email = user.email ?: cached.email,
                photoUrl = user.photoUrl?.toString(),
              ),
            activeWorkspaceId = cached.activeWorkspaceId,
            isLocalSandbox = false,
            expiresAtEpochMs = cached.expiresAtEpochMs,
            lastRefreshedEpochMs = cached.lastRefreshedEpochMs,
          )
        _authState.value = AuthUiState.Authenticated(session)
        return _authState.value
      }
    }

    _authState.value = AuthUiState.LoadingWorkspace
    val tokenRefresh = sessionManager.refreshFirebaseSessionIfNeeded(user, persistedWs, forceRefresh = false)
    if (tokenRefresh.isFailure) {
      sessionManager.clearSession(user.uid)
      runCatching { firebaseAuth?.signOut() }
      _authState.value = AuthUiState.SignedOut
      return AuthUiState.SignedOut
    }

    runCatching {
      withTimeoutOrNull(8_000L) {
        automationRepository.ensureOperatorAndDefaultWorkspace(user)
      }
    }.onFailure { err ->
      if (err is CancellationException) throw err
      Log.w(TAG, "Workspace restore check skipped: ${err.javaClass.simpleName}")
    }
    val restored = tokenRefresh.getOrThrow()
    _authState.value = AuthUiState.Authenticated(restored)
    return _authState.value
  }
}
