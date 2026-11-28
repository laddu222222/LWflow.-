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
import com.example.data.remote.getOptionalStringResource
import com.example.data.remote.isPlaceholderClientId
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
    val clientId = getOptionalStringResource(appContext, "default_web_client_id") ?: return false
    return !isPlaceholderClientId(clientId)
  }

  suspend fun trySilentSignIn(): GoogleCredentialResult {
    val manager = credentialManager ?: return GoogleCredentialResult.Failure("Credential Manager unavailable.")
    val clientId =
      getOptionalStringResource(appContext, "default_web_client_id")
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
        val cred = manager.getCredential(appContext, request).credential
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
      getOptionalStringResource(appContext, "default_web_client_id")
        ?.takeUnless { isPlaceholderClientId(it) }
        ?: return GoogleCredentialResult.Failure("Google OAuth client configuration is missing or placeholder.")

    if (!requestMutex.tryLock()) {
      return GoogleCredentialResult.Failure("Another Google sign-in request is still finishing. Please wait a moment and tap Retry.")
    }
    return try {
      val option = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
      val request = GetCredentialRequest.Builder().addCredentialOption(option).build()
      val response = manager.getCredential(activity, request)
      extractGoogleToken(response.credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Credential Manager cancelled/blocked: type=${e.type}")
      GoogleCredentialResult.Failure(
        "Sign-in cancelled or blocked: ${e.type} - ${e.errorMessage ?: e.localizedMessage ?: "Check SHA-1 / Web Client ID"}"
      )
    } catch (e: NoCredentialException) {
      Log.w(TAG, "No credential returned: type=${e.type}")
      GoogleCredentialResult.Failure(
        "No credential returned: ${e.type} - ${e.errorMessage ?: e.localizedMessage ?: "Verify OAuth Web Client ID"}"
      )
    } catch (e: GetCredentialInterruptedException) {
      GoogleCredentialResult.Failure("Sign-in was interrupted. Please try again.")
    } catch (e: GetCredentialException) {
      val msg = e.localizedMessage.orEmpty()
      if (msg.contains("network", ignoreCase = true) || msg.contains("timeout", ignoreCase = true)) {
        GoogleCredentialResult.NetworkError("Network unavailable while contacting Google Identity Services.")
      } else {
        Log.w(TAG, "Google Credential error: ${e.javaClass.simpleName}")
        GoogleCredentialResult.Failure(msg.ifBlank { "Google Sign-In failed. Please verify OAuth configuration." })
      }
    } catch (e: Exception) {
      Log.w(TAG, "Unexpected sign-in error: ${e.javaClass.simpleName}")
      GoogleCredentialResult.Failure(e.localizedMessage ?: "Unexpected sign-in error.")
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
