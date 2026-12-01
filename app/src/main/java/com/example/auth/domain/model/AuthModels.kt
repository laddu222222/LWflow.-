package com.example.auth.domain.model

data class AuthUser(
  val uid: String,
  val displayName: String,
  val email: String?,
  val photoUrl: String?,
)

data class AuthSession(
  val user: AuthUser,
  val activeWorkspaceId: String = "ws_default",
  val isLocalSandbox: Boolean = false,
  val expiresAtEpochMs: Long = 0L,
  val lastRefreshedEpochMs: Long = 0L,
)

sealed interface AuthUiState {
  data object Initializing : AuthUiState

  data object CheckingSession : AuthUiState

  data object SignedOut : AuthUiState

  data object GoogleAccountSelection : AuthUiState

  data object Authenticating : AuthUiState

  data object CreatingAccount : AuthUiState

  data object LoadingWorkspace : AuthUiState

  data class Authenticated(val session: AuthSession) : AuthUiState

  data class AuthenticationFailed(
    val message: String,
    val isRetryable: Boolean = true,
  ) : AuthUiState

  data class NetworkUnavailable(val message: String) : AuthUiState
}

sealed interface GoogleCredentialResult {
  data class Success(
    val idToken: String,
    val email: String = "",
    val displayName: String? = null,
  ) : GoogleCredentialResult {
    override fun toString(): String =
      "Success(email=$email, displayName=$displayName, idToken=[REDACTED])"
  }

  data object Cancelled : GoogleCredentialResult

  data object NoGoogleAccount : GoogleCredentialResult

  data class NetworkError(val message: String) : GoogleCredentialResult

  data class Failure(val message: String) : GoogleCredentialResult
}
