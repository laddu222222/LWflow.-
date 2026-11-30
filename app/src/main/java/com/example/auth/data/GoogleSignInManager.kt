package com.example.auth.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.data.remote.isPlaceholderClientId
import com.example.data.remote.resolveWebClientId
import com.example.data.remote.safeCredentialManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GoogleSignInManager(private val context: Context) {
  companion object {
    private const val TAG = "GoogleSignInManager"
  }

  private val appContext = context.applicationContext
  private val credentialManager: CredentialManager? by lazy { safeCredentialManager(appContext) }
  private val requestMutex = Mutex()

  fun hasValidOAuthClientConfig(): Boolean {
    val clientId = resolveWebClientId(appContext) ?: return false
    return !isPlaceholderClientId(clientId)
  }

  suspend fun trySilentSignIn(activity: Activity?): GoogleCredentialResult {
    if (activity == null) {
      return GoogleCredentialResult.Failure("Activity context unavailable for silent sign-in.")
    }
    val manager = credentialManager ?: return GoogleCredentialResult.Failure("Credential Manager unavailable.")
    val clientId =
      resolveWebClientId(appContext)
        ?.takeUnless { isPlaceholderClientId(it) }
        ?: return GoogleCredentialResult.Failure("OAuth client ID missing or placeholder.")

    return requestMutex.withLock {
      try {
        val option =
          GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(true)
            .setServerClientId(clientId)
            .setAutoSelectEnabled(true)
            .build()
        val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
        val cred = manager.getCredential(activity, request).credential
        extractGoogleToken(cred)
      } catch (e: CancellationException) {
        throw e
      } catch (_: NoCredentialException) {
        GoogleCredentialResult.NoGoogleAccount
      } catch (_: GetCredentialCancellationException) {
        GoogleCredentialResult.Cancelled
      } catch (e: Exception) {
        Log.d(TAG, "Silent Google session check did not return a credential: ${e.javaClass.simpleName}")
        GoogleCredentialResult.Failure("No cached Google credential available.")
      }
    }
  }

  suspend fun launchInteractiveSignIn(activity: Activity?): GoogleCredentialResult {
    if (activity == null) {
      return GoogleCredentialResult.Failure("Unable to launch Google account picker without an active screen.")
    }
    val manager =
      credentialManager
        ?: return GoogleCredentialResult.Failure("Google Credential Manager is unavailable on this device.")
    val clientId =
      resolveWebClientId(appContext)
        ?.takeUnless { isPlaceholderClientId(it) }
        ?: return GoogleCredentialResult.Failure("Google OAuth client configuration is missing or placeholder.")

    if (!requestMutex.tryLock()) {
      return GoogleCredentialResult.Failure("Another Google sign-in request is still finishing. Please wait a moment and retry.")
    }
    return try {
      // Primary: explicit Sign in with Google flow via Web OAuth client ID (default_web_client_id).
      val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
      val primaryRequest = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
      val response =
        try {
          manager.getCredential(activity, primaryRequest)
        } catch (primaryNoCred: NoCredentialException) {
          // Account-picker fallback: request all Google accounts on device without pre-filtering.
          Log.d(TAG, "Primary Google sign-in returned NoCredentialException; trying account-picker fallback.")
          val pickerOption =
            GetGoogleIdOption.Builder()
              .setFilterByAuthorizedAccounts(false)
              .setServerClientId(clientId)
              .setAutoSelectEnabled(false)
              .build()
          val fallbackRequest = GetCredentialRequest.Builder().addCredentialOption(pickerOption).build()
          manager.getCredential(activity, fallbackRequest)
        }
      extractGoogleToken(response.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      val detail = e.errorMessage?.toString().orEmpty()
      Log.w(TAG, "Credential Manager cancelled/blocked: type=${e.type} detail=$detail")
      if (detail.contains("developer", ignoreCase = true) ||
        detail.contains("sha", ignoreCase = true) ||
        detail.contains("10:", ignoreCase = true)
      ) {
        GoogleCredentialResult.Failure(
          "Google Sign-In blocked by OAuth/SHA-1 configuration: $detail"
        )
      } else {
        GoogleCredentialResult.Cancelled
      }
    } catch (e: NoCredentialException) {
      val detail = e.errorMessage?.toString() ?: e.localizedMessage
      Log.w(TAG, "No credential returned after fallback: type=${e.type} detail=$detail")
      GoogleCredentialResult.Failure(
        "NoCredentialException: ${detail ?: "No Google account available or verify SHA-1 / OAuth Web Client ID."}"
      )
    } catch (e: GetCredentialInterruptedException) {
      GoogleCredentialResult.Failure("Google Sign-In was interrupted. Please try again.")
    } catch (e: GetCredentialException) {
      val msg = e.errorMessage?.toString() ?: e.localizedMessage.orEmpty()
      if (msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true)) {
        GoogleCredentialResult.NetworkError("Network unavailable while contacting Google Identity Services.")
      } else {
        Log.w(TAG, "Google Credential error (${e.type}): $msg")
        GoogleCredentialResult.Failure(
          msg.ifBlank { "Google Sign-In failed (${e.type}). Verify SHA-1 & OAuth Web Client ID." }
        )
      }
    } catch (e: Exception) {
      Log.w(TAG, "Unexpected sign-in error: ${e.javaClass.simpleName}")
      GoogleCredentialResult.Failure(e.localizedMessage ?: "Unexpected Google Sign-In error.")
    } finally {
      requestMutex.unlock()
    }
  }

  suspend fun clearCredentialState() {
    try {
      credentialManager?.clearCredentialState(ClearCredentialStateRequest())
    } catch (e: Exception) {
      Log.w(TAG, "Clearing credential state skipped: ${e.javaClass.simpleName}")
    }
  }

  private fun extractGoogleToken(credential: androidx.credentials.Credential): GoogleCredentialResult {
    if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
      val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
      val token = googleCred.idToken
      return if (token.isNotBlank()) {
        GoogleCredentialResult.Success(idToken = token)
      } else {
        GoogleCredentialResult.Failure("Google returned an empty identity token.")
      }
    }
    return GoogleCredentialResult.Failure("Unsupported credential type returned by Google.")
  }
}
