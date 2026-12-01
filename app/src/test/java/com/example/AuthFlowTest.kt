package com.example

import android.app.Activity
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.domain.model.AuthUser
import com.example.auth.domain.repository.AuthRepository
import com.example.auth.domain.usecase.AuthUseCases
import com.example.auth.navigation.AuthRoute
import com.example.auth.navigation.resolveAuthRoute
import com.example.auth.presentation.AuthViewModel
import com.example.ui.LwflowRoutes
import com.example.ui.primaryTabs
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.yield
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthFlowTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun firstAppLaunch_showsSplashThenSignedOutWelcome() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)

    assertEquals(AuthUiState.Initializing, vm.authState.value)
    assertEquals(AuthRoute.SPLASH, resolveAuthRoute(vm.authState.value))

    vm.checkSession()
    advanceUntilIdle()

    assertEquals(AuthUiState.SignedOut, vm.authState.value)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(vm.authState.value))
    assertNotEquals(AuthRoute.HOME, resolveAuthRoute(vm.authState.value))
  }

  @Test
  fun returningAuthenticatedUser_skipsLoginAndRoutesDirectToHome() = runTest {
    val repo =
      FakeAuthRepository(
        hasExistingSession = true,
        existingWorkspaceId = "ws_prod_42",
        existingWorkspaceCreated = true,
      )
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = true)

    advanceUntilIdle()

    val state = vm.authState.value
    assertTrue(state is AuthUiState.Authenticated)
    assertEquals("ws_prod_42", (state as AuthUiState.Authenticated).session.activeWorkspaceId)
    assertEquals(AuthRoute.HOME, resolveAuthRoute(state))
    assertEquals(0, repo.workspacesCreatedCount)
  }

  @Test
  fun returningSignedOutUser_routesToWelcomeSignInScreen() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = true)

    advanceUntilIdle()

    assertEquals(AuthUiState.SignedOut, vm.authState.value)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(vm.authState.value))
  }

  @Test
  fun successfulGoogleSignIn_createsDefaultWorkspaceOnceAndEntersHome() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)
    val observedStates = mutableListOf<AuthUiState>()
    val collectJob =
      launch(UnconfinedTestDispatcher(testScheduler)) {
        vm.authState.collect { observedStates.add(it) }
      }

    vm.signInWithGoogle(activity = null)
    advanceUntilIdle()

    val finalState = vm.authState.value
    assertTrue(finalState is AuthUiState.Authenticated)
    assertEquals("ws_default", (finalState as AuthUiState.Authenticated).session.activeWorkspaceId)
    assertEquals(1, repo.workspacesCreatedCount)
    assertEquals(AuthRoute.HOME, resolveAuthRoute(finalState))
    assertTrue(observedStates.any { it is AuthUiState.GoogleAccountSelection })
    assertTrue(observedStates.any { it is AuthUiState.Authenticating })
    assertTrue(observedStates.any { it is AuthUiState.CreatingAccount })
    assertTrue(observedStates.any { it is AuthUiState.LoadingWorkspace })

    // Subsequent sign-in must restore existing workspace rather than duplicating it
    vm.signOut()
    advanceUntilIdle()
    vm.signInWithGoogle(activity = null)
    advanceUntilIdle()
    assertEquals(1, repo.workspacesCreatedCount)

    collectJob.cancel()
  }

  @Test
  fun userCancellation_returnsCleanlyToSignedOut() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false, nextSignInOutcome = Outcome.CANCELLED)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)

    vm.signInWithGoogle(activity = null)
    advanceUntilIdle()

    assertEquals(AuthUiState.SignedOut, vm.authState.value)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(vm.authState.value))
  }

  @Test
  fun authenticationFailureAndNetworkUnavailable_exposeRetryableStates() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false, nextSignInOutcome = Outcome.FAILURE)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)

    vm.signInWithGoogle(activity = null)
    advanceUntilIdle()

    val failed = vm.authState.value
    assertTrue(failed is AuthUiState.AuthenticationFailed)
    assertTrue((failed as AuthUiState.AuthenticationFailed).isRetryable)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(failed))

    repo.nextSignInOutcome = Outcome.NETWORK_UNAVAILABLE
    vm.retryAuthentication(activity = null)
    advanceUntilIdle()
    assertTrue(vm.authState.value is AuthUiState.NetworkUnavailable)

    repo.nextSignInOutcome = Outcome.SUCCESS
    vm.retryAuthentication(activity = null)
    advanceUntilIdle()
    assertTrue(vm.authState.value is AuthUiState.Authenticated)
  }

  @Test
  fun duplicateSignInRequests_arePreventedWhileSignInInFlight() = runTest {
    val gate = CompletableDeferred<Unit>()
    val repo = FakeAuthRepository(hasExistingSession = false, signInGate = gate)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)

    vm.signInWithGoogle(activity = null)
    vm.signInWithGoogle(activity = null)
    vm.signInWithGoogle(activity = null)
    gate.complete(Unit)
    advanceUntilIdle()

    assertEquals(1, repo.signInCalls)
  }

  @Test
  fun expiredSession_clearsAuthenticationAndRequiresReauth() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = true)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = true)
    advanceUntilIdle()
    assertTrue(vm.authState.value is AuthUiState.Authenticated)

    repo.nextRefreshExpired = true
    vm.refreshSessionIfNeeded()
    advanceUntilIdle()

    val state = vm.authState.value
    assertTrue(state is AuthUiState.AuthenticationFailed)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(state))
  }

  @Test
  fun logout_revokesSessionAndReturnsToWelcomeScreen() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = true)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = true)
    advanceUntilIdle()
    assertEquals(AuthRoute.HOME, resolveAuthRoute(vm.authState.value))

    vm.signOut()
    advanceUntilIdle()

    assertEquals(AuthUiState.SignedOut, vm.authState.value)
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(vm.authState.value))
    assertEquals(1, repo.signOutCalls)
  }

  @Test
  fun accountSelectionAndAuthenticatingStates_stayOnTheWelcomeScreen() {
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(AuthUiState.GoogleAccountSelection))
    assertEquals(AuthRoute.WELCOME, resolveAuthRoute(AuthUiState.Authenticating))
    assertEquals(AuthRoute.ACCOUNT_SETUP, resolveAuthRoute(AuthUiState.CreatingAccount))
    assertEquals(AuthRoute.ACCOUNT_SETUP, resolveAuthRoute(AuthUiState.LoadingWorkspace))
  }

  @Test
  fun postLoginNavigation_displaysFiveMainDestinationsInExactOrder() {
    assertEquals(5, primaryTabs.size)
    assertEquals(
      listOf(
        LwflowRoutes.HOME,
        LwflowRoutes.WORKFLOWS,
        LwflowRoutes.AI_HUB,
        LwflowRoutes.INTEGRATIONS,
        LwflowRoutes.CHROME,
      ),
      primaryTabs.map { it.route },
    )
    assertEquals(
      listOf("Home", "Workflows", "AI", "App Integration", "Chrome"),
      primaryTabs.map { it.contentDescription },
    )
    assertFalse(resolveAuthRoute(AuthUiState.SignedOut) == AuthRoute.HOME)
    assertFalse(resolveAuthRoute(AuthUiState.CheckingSession) == AuthRoute.HOME)
    assertFalse(resolveAuthRoute(AuthUiState.CreatingAccount) == AuthRoute.HOME)
  }

  @Test
  fun emailSignIn_andFailedGoogleSignIn_emitClearNonLoopingNotices() = runTest {
    val repo = FakeAuthRepository(hasExistingSession = false, nextSignInOutcome = Outcome.FAILURE)
    val vm = AuthViewModel(AuthUseCases(repo), autoCheckOnInit = false)
    val notices = mutableListOf<String>()
    val job =
      launch(UnconfinedTestDispatcher(testScheduler)) {
        vm.authNoticeEvents.collect { notices.add(it) }
      }

    vm.signInWithGoogle(activity = null)
    advanceUntilIdle()
    assertTrue(vm.authState.value is AuthUiState.AuthenticationFailed)
    assertEquals(1, notices.size)
    assertTrue(notices.last().contains("failed", ignoreCase = true))

    vm.signInWithEmail("alex@example.com", "secret1234", createAccountIfMissing = false)
    advanceUntilIdle()
    assertTrue(vm.authState.value is AuthUiState.Authenticated)
    assertTrue(notices.last().contains("Signed in as"))

    job.cancel()
  }
}

private enum class Outcome {
  SUCCESS,
  CANCELLED,
  FAILURE,
  NETWORK_UNAVAILABLE,
}

private class FakeAuthRepository(
  private val hasExistingSession: Boolean,
  private val existingWorkspaceId: String = "ws_default",
  private var existingWorkspaceCreated: Boolean = false,
  var nextSignInOutcome: Outcome = Outcome.SUCCESS,
  var nextRefreshExpired: Boolean = false,
  private val signInGate: CompletableDeferred<Unit>? = null,
) : AuthRepository {

  private val _authState = MutableStateFlow<AuthUiState>(AuthUiState.Initializing)
  override val authState: StateFlow<AuthUiState> = _authState.asStateFlow()
  override val isFirebaseConfigured: Boolean = true

  var workspacesCreatedCount = 0
  var signInCalls = 0
  var signOutCalls = 0

  private val demoUser =
    AuthUser(
      uid = "uid_google_123",
      displayName = "Alex Rivera",
      email = "alex@example.com",
      photoUrl = null,
    )

  override suspend fun checkExistingSession(): AuthUiState {
    _authState.value = AuthUiState.CheckingSession
    return if (hasExistingSession) {
      val session =
        AuthSession(
          user = demoUser,
          activeWorkspaceId = existingWorkspaceId,
          isLocalSandbox = false,
          expiresAtEpochMs = System.currentTimeMillis() + 3600_000L,
          lastRefreshedEpochMs = System.currentTimeMillis(),
        )
      _authState.value = AuthUiState.Authenticated(session)
      _authState.value
    } else {
      _authState.value = AuthUiState.SignedOut
      AuthUiState.SignedOut
    }
  }

  override suspend fun signInWithGoogle(activity: Activity?): AuthUiState {
    signInCalls++
    _authState.value = AuthUiState.GoogleAccountSelection
    signInGate?.await()

    return when (nextSignInOutcome) {
      Outcome.CANCELLED -> {
        _authState.value = AuthUiState.SignedOut
        AuthUiState.SignedOut
      }
      Outcome.FAILURE -> {
        val err = AuthUiState.AuthenticationFailed("Google token verification failed.")
        _authState.value = err
        err
      }
      Outcome.NETWORK_UNAVAILABLE -> {
        val err = AuthUiState.NetworkUnavailable("No internet connection.")
        _authState.value = err
        err
      }
      Outcome.SUCCESS -> {
        yield()
        _authState.value = AuthUiState.Authenticating
        yield()
        _authState.value = AuthUiState.CreatingAccount
        if (!existingWorkspaceCreated) {
          existingWorkspaceCreated = true
          workspacesCreatedCount++
        }
        yield()
        _authState.value = AuthUiState.LoadingWorkspace
        yield()
        val session =
          AuthSession(
            user = demoUser,
            activeWorkspaceId = existingWorkspaceId,
            isLocalSandbox = false,
            expiresAtEpochMs = System.currentTimeMillis() + 3600_000L,
            lastRefreshedEpochMs = System.currentTimeMillis(),
          )
        _authState.value = AuthUiState.Authenticated(session)
        _authState.value
      }
    }
  }

  override suspend fun signInWithEmail(
    email: String,
    password: String,
    createAccountIfMissing: Boolean,
  ): AuthUiState {
    _authState.value = AuthUiState.Authenticating
    val session =
      AuthSession(
        user = demoUser.copy(email = email),
        activeWorkspaceId = existingWorkspaceId,
        isLocalSandbox = false,
      )
    _authState.value = AuthUiState.Authenticated(session)
    return _authState.value
  }

  override suspend fun refreshSessionIfNeeded(): Result<AuthSession> {
    if (nextRefreshExpired) {
      handleSessionExpired("Your session expired. Please sign in again.")
      return Result.failure(IllegalStateException("Session expired"))
    }
    val session =
      AuthSession(
        user = demoUser,
        activeWorkspaceId = existingWorkspaceId,
        expiresAtEpochMs = System.currentTimeMillis() + 3600_000L,
        lastRefreshedEpochMs = System.currentTimeMillis(),
      )
    _authState.value = AuthUiState.Authenticated(session)
    return Result.success(session)
  }

  override suspend fun signOut(): AuthUiState {
    signOutCalls++
    _authState.value = AuthUiState.SignedOut
    return AuthUiState.SignedOut
  }

  override suspend fun enterLocalSandbox(): AuthUiState {
    val session =
      AuthSession(
        user = AuthUser("local_sandbox", "Sandbox Operator", "Local sandbox mode", null),
        activeWorkspaceId = "ws_default",
        isLocalSandbox = true,
      )
    _authState.value = AuthUiState.Authenticated(session)
    return _authState.value
  }

  override suspend fun handleSessionExpired(reason: String) {
    _authState.value = AuthUiState.AuthenticationFailed(reason, isRetryable = true)
  }
}
