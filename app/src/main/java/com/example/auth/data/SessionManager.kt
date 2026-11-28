package com.example.auth.data

import com.example.auth.domain.model.AuthSession
import com.example.auth.domain.model.AuthUser
import com.example.data.local.PersistedSessionMetadata
import com.example.data.local.UserPreferencesDataStore
import com.example.data.security.AndroidKeystoreVault
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

class SessionManager(
  private val preferences: UserPreferencesDataStore,
  private val keystoreVault: AndroidKeystoreVault,
) {
  companion object {
    private const val REFRESH_BUFFER_MS = 5 * 60 * 1000L
    private const val SANDBOX_SESSION_DURATION_MS = 30L * 24 * 60 * 60 * 1000L
  }

  suspend fun saveAuthenticatedSession(
    user: AuthUser,
    activeWorkspaceId: String,
    expiresAtEpochMs: Long,
    isLocalSandbox: Boolean = false,
  ): AuthSession {
    val now = System.currentTimeMillis()
    val effectiveExpiry =
      if (expiresAtEpochMs > 0L) expiresAtEpochMs else now + 3600_000L

    // Store a hardware-backed integrity marker in Android Keystore without logging or persisting raw OAuth tokens.
    val sessionNonce = "${user.uid}:$effectiveExpiry:${UUID.randomUUID().toString().take(8)}"
    keystoreVault.storeSecret(vaultKeyFor(user.uid), sessionNonce)

    preferences.saveSessionMetadata(
      PersistedSessionMetadata(
        uid = user.uid,
        displayName = user.displayName,
        email = user.email.orEmpty(),
        activeWorkspaceId = activeWorkspaceId.ifBlank { "ws_default" },
        expiresAtEpochMs = effectiveExpiry,
        lastRefreshedEpochMs = now,
        isLocalSandbox = isLocalSandbox,
      )
    )
    preferences.setOnboardingCompleted(true)

    return AuthSession(
      user = user,
      activeWorkspaceId = activeWorkspaceId.ifBlank { "ws_default" },
      isLocalSandbox = isLocalSandbox,
      expiresAtEpochMs = effectiveExpiry,
      lastRefreshedEpochMs = now,
    )
  }

  suspend fun readPersistedSession(): PersistedSessionMetadata? {
    val meta = preferences.readSessionMetadata() ?: return null
    if (!meta.isLocalSandbox && meta.uid.isNotBlank()) {
      // Verify Keystore-bound marker exists on device for this user session
      val marker = keystoreVault.readSecret(vaultKeyFor(meta.uid))
      if (marker.isNullOrBlank()) {
        return null
      }
    }
    return meta
  }

  fun isSessionExpired(expiresAtEpochMs: Long, nowEpochMs: Long = System.currentTimeMillis()): Boolean =
    expiresAtEpochMs > 0L && nowEpochMs >= expiresAtEpochMs

  suspend fun refreshFirebaseSessionIfNeeded(
    firebaseUser: FirebaseUser,
    activeWorkspaceId: String,
    forceRefresh: Boolean = false,
  ): Result<AuthSession> {
    return try {
      val cached = readPersistedSession()
      val now = System.currentTimeMillis()
      val needsRefresh =
        forceRefresh ||
          cached == null ||
          cached.expiresAtEpochMs <= now + REFRESH_BUFFER_MS

      val tokenResult = firebaseUser.getIdToken(needsRefresh).await()
      val expiryMs = tokenResult.expirationTimestamp * 1000L
      if (expiryMs in 1L..now) {
        return Result.failure(IllegalStateException("Authenticated session token has expired."))
      }

      val authUser =
        AuthUser(
          uid = firebaseUser.uid,
          displayName = firebaseUser.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "LWflow Operator",
          email = firebaseUser.email,
          photoUrl = firebaseUser.photoUrl?.toString(),
        )
      val saved =
        saveAuthenticatedSession(
          user = authUser,
          activeWorkspaceId = activeWorkspaceId,
          expiresAtEpochMs = expiryMs,
          isLocalSandbox = false,
        )
      Result.success(saved)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveLocalSandboxSession(): AuthSession {
    val now = System.currentTimeMillis()
    val user =
      AuthUser(
        uid = "local_sandbox",
        displayName = "Sandbox Operator",
        email = "Local sandbox mode",
        photoUrl = null,
      )
    return saveAuthenticatedSession(
      user = user,
      activeWorkspaceId = "ws_default",
      expiresAtEpochMs = now + SANDBOX_SESSION_DURATION_MS,
      isLocalSandbox = true,
    )
  }

  suspend fun clearSession(uid: String? = null) {
    val existing = preferences.readSessionMetadata()
    val targetUid = uid ?: existing?.uid
    if (!targetUid.isNullOrBlank()) {
      keystoreVault.deleteSecret(vaultKeyFor(targetUid))
    }
    preferences.clearSessionMetadata()
  }

  private fun vaultKeyFor(uid: String): String = "auth_session_marker_$uid"
}
