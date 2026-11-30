package com.example.auth.domain.usecase

import android.app.Activity
import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUiState
import com.example.auth.domain.repository.AuthRepository
import kotlinx.coroutines.flow.StateFlow

class CheckSessionUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(): AuthUiState = repository.checkExistingSession()
}

class SignInWithGoogleUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(activity: Activity?): AuthUiState = repository.signInWithGoogle(activity)
}

class SignInWithEmailUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(
    email: String,
    password: String,
    createAccountIfMissing: Boolean = false,
  ): AuthUiState = repository.signInWithEmail(email, password, createAccountIfMissing)
}

class RefreshSessionUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(): Result<AuthSession> = repository.refreshSessionIfNeeded()
}

class SignOutUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(): AuthUiState = repository.signOut()
}

class EnterLocalSandboxUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(): AuthUiState = repository.enterLocalSandbox()
}

class HandleSessionExpiredUseCase(private val repository: AuthRepository) {
  suspend operator fun invoke(reason: String) = repository.handleSessionExpired(reason)
}

class AuthUseCases(
  private val repository: AuthRepository,
) {
  val authState: StateFlow<AuthUiState> get() = repository.authState
  val isFirebaseConfigured: Boolean get() = repository.isFirebaseConfigured
  val firebaseConfigError: String? get() = repository.firebaseConfigError
  val checkSession = CheckSessionUseCase(repository)
  val signInWithGoogle = SignInWithGoogleUseCase(repository)
  val signInWithEmail = SignInWithEmailUseCase(repository)
  val refreshSession = RefreshSessionUseCase(repository)
  val signOut = SignOutUseCase(repository)
  val enterLocalSandbox = EnterLocalSandboxUseCase(repository)
  val handleSessionExpired = HandleSessionExpiredUseCase(repository)
}
