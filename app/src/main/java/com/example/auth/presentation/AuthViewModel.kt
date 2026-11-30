package com.example.auth.presentation

import android.app.Activity
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.auth.data.FirebaseAuthRepository
import com.example.auth.data.GoogleSignInManager
import com.example.auth.data.SessionManager
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.domain.usecase.AuthUseCases
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.AutomationRepository
import com.example.data.security.AndroidKeystoreVault
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch

class AuthViewModel(
  private val authUseCases: AuthUseCases,
  autoCheckOnInit: Boolean = true,
) : ViewModel() {

  val authState: StateFlow<AuthUiState> = authUseCases.authState
  val isFirebaseConfigured: Boolean get() = authUseCases.isFirebaseConfigured
  val firebaseConfigError: String? get() = authUseCases.firebaseConfigError

  private val _authNoticeEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val authNoticeEvents: SharedFlow<String> = _authNoticeEvents.asSharedFlow()

  private var activeAuthJob: Job? = null

  init {
    if (autoCheckOnInit) {
      checkSession()
    }
  }

  fun checkSession() {
    if (activeAuthJob?.isActive == true) return
    activeAuthJob = viewModelScope.launch {
      authUseCases.checkSession()
    }
  }

  fun signInWithGoogle(activity: Activity?) {
    val current = authState.value
    if (
      activeAuthJob?.isActive == true ||
        current is AuthUiState.GoogleAccountSelection ||
        current is AuthUiState.Authenticating ||
        current is AuthUiState.CreatingAccount ||
        current is AuthUiState.LoadingWorkspace
    ) {
      return
    }
    activeAuthJob = viewModelScope.launch {
      val result = authUseCases.signInWithGoogle(activity)
      emitNoticeForOutcome(result)
    }
  }

  fun signInWithEmail(
    email: String,
    password: String,
    createAccountIfMissing: Boolean = false,
  ) {
    val current = authState.value
    if (
      activeAuthJob?.isActive == true ||
        current is AuthUiState.Authenticating ||
        current is AuthUiState.CreatingAccount ||
        current is AuthUiState.LoadingWorkspace
    ) {
      return
    }
    activeAuthJob = viewModelScope.launch {
      val result = authUseCases.signInWithEmail(email, password, createAccountIfMissing)
      emitNoticeForOutcome(result)
    }
  }

  fun retryAuthentication(activity: Activity?) {
    if (isFirebaseConfigured) {
      signInWithGoogle(activity)
    } else {
      checkSession()
    }
  }

  fun refreshSessionIfNeeded(onResult: (Result<AuthSession>) -> Unit = {}) {
    if (activeAuthJob?.isActive == true) return
    activeAuthJob = viewModelScope.launch {
      val result = authUseCases.refreshSession()
      result.onFailure { err ->
        err.localizedMessage?.let { _authNoticeEvents.tryEmit(it) }
      }
      onResult(result)
    }
  }

  fun enterLocalSandbox() {
    if (activeAuthJob?.isActive == true) return
    activeAuthJob = viewModelScope.launch {
      authUseCases.enterLocalSandbox()
    }
  }

  fun signOut() {
    activeAuthJob?.cancel()
    activeAuthJob = viewModelScope.launch {
      authUseCases.signOut()
      _authNoticeEvents.tryEmit("Signed out. Switched to Guest Local mode.")
    }
  }

  fun handleSessionExpired(reason: String = "Your session expired. Please sign in again.") {
    activeAuthJob?.cancel()
    activeAuthJob = viewModelScope.launch {
      authUseCases.handleSessionExpired(reason)
      _authNoticeEvents.tryEmit(reason)
    }
  }

  private fun emitNoticeForOutcome(result: AuthUiState) {
    when (result) {
      is AuthUiState.Authenticated -> {
        if (!result.session.isLocalSandbox) {
          _authNoticeEvents.tryEmit("Signed in as ${result.session.user.email ?: result.session.user.displayName}")
        }
      }
      is AuthUiState.AuthenticationFailed -> _authNoticeEvents.tryEmit(result.message)
      is AuthUiState.NetworkUnavailable -> _authNoticeEvents.tryEmit(result.message)
      AuthUiState.SignedOut -> _authNoticeEvents.tryEmit("Google Sign-In cancelled.")
      else -> Unit
    }
  }
}

object AuthContainer {
  fun createUseCases(context: Context): AuthUseCases {
    val appContext = context.applicationContext
    val dao = LwflowDatabase.getInstance(appContext).localDao()
    val preferences = UserPreferencesDataStore(appContext)
    val keystoreVault = AndroidKeystoreVault(appContext)
    val repository =
      FirebaseAuthRepository(
        context = appContext,
        googleSignInManager = GoogleSignInManager(appContext),
        sessionManager = SessionManager(preferences, keystoreVault),
        automationRepository = AutomationRepository(appContext, dao),
        connectivityObserver = ConnectivityObserver(appContext),
      )
    return AuthUseCases(repository)
  }

  fun viewModelFactory(): ViewModelProvider.Factory =
    object : ViewModelProvider.Factory {
      @Suppress("UNCHECKED_CAST")
      override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val app =
          checkNotNull(extras[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
        return AuthViewModel(createUseCases(app)) as T
      }
    }
}
