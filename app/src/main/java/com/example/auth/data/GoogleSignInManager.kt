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
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.GetCredentialUnsupportedException
import androidx.credentials.exceptions.NoCredentialException
import com.example.auth.domain.model.GoogleCredentialResult
import com.example.data.remote.isPlaceholderClientId
import com.example.data.remote.resolveWebClientId
import com.example.data.remote.safeCredentialManager
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.android.libraries.identity.googleid.GoogleIdTokenParsingException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class GoogleSignInManager(private val context: Context) {
  companion object {
    private const val TAG = "GoogleSignInManager"

    internal fun classifyCredentialException(e: GetCredentialException): GoogleCredentialResult {
      val detail = e.errorMessage?.toString() ?: e.localizedMessage.orEmpty()
      return when (e) {
        is GetCredentialCancellationException -> {
          if (isConfigurationMismatchDetail(detail)) {
            GoogleCredentialResult.Failure(
              "Google Sign-In blocked by OAuth/SHA-1 configuration. Verify SHA-1 and Web Client ID."
            )
          } else {
            GoogleCredentialResult.Cancelled
          }
        }
        is NoCredentialException -> {
          when {
            isConfigurationMismatchDetail(detail) ->
              GoogleCredentialResult.Failure(
                "Google Sign-In configuration mismatch. Verify OAuth Web Client ID and app SHA-1."
              )
            isNetworkErrorDetail(detail) ->
              GoogleCredentialResult.NetworkError("Network unavailable while contacting Google Identity Services.")
            else -> GoogleCredentialResult.NoGoogleAccount
          }
        }
        is GetCredentialInterruptedException ->
          GoogleCredentialResult.Failure("Google Sign-In was interrupted. Please try again.")
        is GetCredentialProviderConfigurationException,
        is GetCredentialUnsupportedException ->
          GoogleCredentialResult.Failure(
            "Google Identity Services are unavailable or outdated on this device. Update Google Play services and retry."
          )
        else -> {
          if (isNetworkErrorDetail(detail)) {
            GoogleCredentialResult.NetworkError("Network unavailable while contacting Google Identity Services.")
          } else {
            GoogleCredentialResult.Failure(
              detail.ifBlank {
                "Google Sign-In failed (${e.type}). Verify Google Play services, SHA-1, and OAuth configuration."
              }
            )
          }
        }
      }
    }

    private fun isConfigurationMismatchDetail(detail: String): Boolean {
      if (detail.isBlank()) return false
      return detail.contains("developer", ignoreCase = true) ||
        detail.contains("sha", ignoreCase = true) ||
        detail.contains("10:", ignoreCase = true) ||
        detail.contains("28444", ignoreCase = true) ||
        detail.contains("developer_error", ignoreCase = true)
    }

    private fun isNetworkErrorDetail(detail: String): Boolean {
      if (detail.isBlank()) return false
      return detail.contains("network", ignoreCase = true) ||
        detail.contains("timeout", ignoreCase = true) ||
        detail.contains("offline", ignoreCase = true) ||
        detail.contains("unable to resolve host", ignoreCase = true)
    }
  }

  private val appContext = context.applicationContext
  private val credentialManager: CredentialManager? by lazy { safeCredentialManager(appContext) }
  private val requestMutex = Mutex()

  fun hasValidOAuthClientConfig(): Boolean {
    val clientId = resolveWebClientId(appContext) ?: return false
    return !isPlaceholderClientId(clientId)
  }

  suspend fun trySilentSignIn(activity: Activity?): GoogleCredentialResult {
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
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
      } catch (e: GetCredentialException) {
        Log.d(TAG, "Silent Google session check did not return a credential: ${e.javaClass.simpleName}")
        classifyCredentialException(e)
      } catch (e: Exception) {
        Log.d(TAG, "Silent Google session check did not return a credential: ${e.javaClass.simpleName}")
        GoogleCredentialResult.Failure("No cached Google credential available.")
      }
    }
  }

  suspend fun launchInteractiveSignIn(activity: Activity?): GoogleCredentialResult {
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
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
        } catch (primaryError: GetCredentialException) {
          if (primaryError is GetCredentialCancellationException ||
            primaryError is GetCredentialProviderConfigurationException ||
            primaryError is GetCredentialUnsupportedException
          ) {
            throw primaryError
          }
          // Account-picker fallback: request all Google accounts on device without pre-filtering.
          Log.d(TAG, "Primary Google sign-in returned ${primaryError.javaClass.simpleName}; trying account-picker fallback.")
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
    } catch (e: GetCredentialException) {
      Log.w(TAG, "Credential Manager returned ${e.javaClass.simpleName} (type=${e.type})")
      classifyCredentialException(e)
    } catch (e: Exception) {
      Log.w(TAG, "Unexpected sign-in error: ${e.javaClass.simpleName}")
      GoogleCredentialResult.Failure("Unexpected Google Sign-In error. Please try again.")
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
      return try {
        val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
        val token = googleCred.idToken
        if (token.isNotBlank()) {
          GoogleCredentialResult.Success(
            idToken = token,
            email = googleCred.id,
            displayName = googleCred.displayName,
          )
        } else {
          GoogleCredentialResult.Failure("Google returned an empty identity token.")
        }
      } catch (e: GoogleIdTokenParsingException) {
        Log.w(TAG, "Invalid Google ID token credential format: ${e.javaClass.simpleName}")
        GoogleCredentialResult.Failure("Received an invalid Google credential response.")
      }
    }
    return GoogleCredentialResult.Failure("Unsupported credential type returned by Google.")
  }
}
