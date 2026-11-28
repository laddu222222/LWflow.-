package com.example.auth.navigation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.presentation.AccountSetupScreen
import com.example.auth.presentation.SplashScreen
import com.example.ui.screens.AuthScreen

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }

enum class AuthRoute {
  SPLASH,
  WELCOME,
  ACCOUNT_SETUP,
  HOME,
}

fun resolveAuthRoute(authState: AuthUiState): AuthRoute =
  when (authState) {
    AuthUiState.Initializing,
    AuthUiState.CheckingSession -> AuthRoute.SPLASH
    AuthUiState.CreatingAccount,
    AuthUiState.LoadingWorkspace -> AuthRoute.ACCOUNT_SETUP
    is AuthUiState.Authenticated -> AuthRoute.HOME
    AuthUiState.SignedOut,
    AuthUiState.GoogleAccountSelection,
    AuthUiState.Authenticating,
    is AuthUiState.AuthenticationFailed,
    is AuthUiState.NetworkUnavailable -> AuthRoute.WELCOME
  }

@Composable
fun AuthNavigation(
  authState: AuthUiState,
  isFirebaseConfigured: Boolean,
  firebaseConfigError: String? = null,
  onGoogleSignIn: (Activity?) -> Unit,
  onRetryAuth: (Activity?) -> Unit,
  onContinueSandbox: () -> Unit,
  authenticatedContent: @Composable (AuthSession) -> Unit,
) {
  val activity = LocalContext.current.findActivity()

  when (resolveAuthRoute(authState)) {
    AuthRoute.SPLASH -> {
      SplashScreen(authState = authState)
    }
    AuthRoute.ACCOUNT_SETUP -> {
      AccountSetupScreen(authState = authState)
    }
    AuthRoute.HOME -> {
      val session = (authState as AuthUiState.Authenticated).session
      authenticatedContent(session)
    }
    AuthRoute.WELCOME -> {
      AuthScreen(
        authState = authState,
        isFirebaseConfigured = isFirebaseConfigured,
        firebaseConfigError = firebaseConfigError,
        onGoogleSignInClick = { onGoogleSignIn(activity) },
        onRetryClick = { onRetryAuth(activity) },
        onContinueSandboxClick = onContinueSandbox,
      )
    }
  }
}
