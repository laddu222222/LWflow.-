package com.example.auth.domain.repository

import android.app.Activity
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
  val authState: StateFlow<AuthUiState>
  val isFirebaseConfigured: Boolean
  val firebaseConfigError: String? get() = null

  suspend fun checkExistingSession(): AuthUiState

  suspend fun signInWithGoogle(activity: Activity?): AuthUiState

  suspend fun signInWithEmail(
    email: String,
    password: String,
    createAccountIfMissing: Boolean = false,
  ): AuthUiState =
    AuthUiState.AuthenticationFailed(
      "Email/Password sign-in is unavailable in this repository.",
      isRetryable = false,
    )

  suspend fun refreshSessionIfNeeded(): Result<AuthSession>

  suspend fun signOut(): AuthUiState

  suspend fun enterLocalSandbox(): AuthUiState

  suspend fun handleSessionExpired(reason: String = "Your session expired. Please sign in again.")
}
