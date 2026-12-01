package com.example.auth.data

import android.app.Activity
import android.content.Context
import android.content.MutableContextWrapper
import android.os.TransactionTooLargeException
import android.util.Base64
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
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
import java.security.SecureRandom
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex

/**
 * Owns the native Android Google Sign-In flow for LWflow.
 *
 * The flow is entirely native: it uses AndroidX Credential Manager with the Google Identity
 * Services provider bundled with Google Play services. No browser, Chrome tab, custom WebView,
 * or in-app imitation of a Google login screen is ever used.
 *
 * Sequence for [launchInteractiveSignIn]:
 *  1. Native Google account picker ([GetGoogleIdOption]) listing every Google account available
 *     on the device, with auto-select disabled so the operator always chooses explicitly.
 *  2. If the picker cannot be displayed (no accounts, accounts needing re-authentication,
 *     bottom-sheet prompts disabled, or the known Android 14+ multi-account
 *     `TransactionTooLargeException`), the Google-branded button flow
 *     ([GetSignInWithGoogleOption]) is used instead.
 *
 * A cancellation is never retried automatically: Google explicitly advises against it because
 * it creates a disruptive experience.
 */
class GoogleSignInManager(private val context: Context) {
  companion object {
    private const val TAG = "GoogleSignInManager"
    private const val NONCE_BYTE_LENGTH = 32

    /**
     * Cryptographically strong, URL-safe nonce that is embedded in the requested Google ID
     * token to mitigate replay attacks. The value is never logged and never persisted; it
     * lives only for the duration of a single sign-in attempt.
     */
    internal fun generateSecureRandomNonce(byteLength: Int = NONCE_BYTE_LENGTH): String {
      val randomBytes = ByteArray(byteLength.coerceIn(16, 64))
      SecureRandom().nextBytes(randomBytes)
      return Base64.encodeToString(
        randomBytes,
        Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING,
      )
    }

    /**
     * Builds the native Google account picker request.
     *
     * `filterByAuthorizedAccounts = false` makes the picker list every Google account on the
     * device (not only previously authorized ones) and `autoSelectEnabled = false` guarantees
     * the operator explicitly chooses an account.
     */
    internal fun buildAccountPickerOption(
      clientId: String,
      nonce: String,
    ): GetGoogleIdOption =
      GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(false)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(false)
        .setNonce(nonce)
        .build()

    /**
     * Builds the Google-branded button request used only when the account picker cannot be
     * displayed (no accounts, re-authentication required, or the Android 14+ multi-account
     * transaction-too-large defect).
     */
    internal fun buildGoogleButtonOption(
      clientId: String,
      nonce: String,
    ): GetSignInWithGoogleOption =
      GetSignInWithGoogleOption.Builder(serverClientId = clientId)
        .setNonce(nonce)
        .build()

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
        detail.contains("developer_error", ignoreCase = true) ||
        detail.contains("api project", ignoreCase = true) ||
        detail.contains("oauth client", ignoreCase = true) ||
        detail.contains("oauth_client_id", ignoreCase = true) ||
        detail.contains("not authorized", ignoreCase = true) ||
        detail.contains("unauthorized", ignoreCase = true)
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

  /**
   * Opens the native Google account picker and returns the credential for the account the
   * operator selected. Safe to call repeatedly; concurrent requests are rejected.
   */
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
      val nonce = generateSecureRandomNonce()

      // Credential Manager updates this wrapper during Activity recreation, so the picker
      // never leaks the original Activity across configuration changes.
      val credentialContext = MutableContextWrapper(activity)

      // Step 1 (primary): native Google account picker with every account on the device.
      val pickerOption = buildAccountPickerOption(clientId, nonce)
      val pickerRequest = GetCredentialRequest.Builder().addCredentialOption(pickerOption).build()

      val credential =
        try {
          manager.getCredential(credentialContext, pickerRequest).credential
        } catch (cancellation: GetCredentialCancellationException) {
          // The operator dismissed the picker. Never auto-retry: Google advises against it.
          throw cancellation
        } catch (transactionTooLarge: TransactionTooLargeException) {
          // Known Android 14+ issue when several Google accounts exist on the device and
          // Google Play services predates 24.40.xx. The button flow is not affected.
          Log.w(TAG, "Account picker could not be displayed; using the Google button flow instead.")
          requestGoogleButtonFlow(manager, credentialContext, clientId, nonce)
        } catch (noCredential: NoCredentialException) {
          // No account available for the picker (none added, re-authentication required, or
          // bottom-sheet sign-in prompts disabled for the account).
          Log.w(TAG, "No Google account available to the picker; using the Google button flow instead.")
          requestGoogleButtonFlow(manager, credentialContext, clientId, nonce)
        }

      extractGoogleToken(credential)
    } catch (e: CancellationException) {
      throw e
    } catch (e: GetCredentialException) {
      Log.w(TAG, "Credential Manager returned ${e.javaClass.simpleName} (type=${e.type})")
      classifyCredentialException(e)
    } catch (e: TransactionTooLargeException) {
      Log.w(TAG, "Google Sign-In transaction too large; the account picker is unavailable on this device.")
      GoogleCredentialResult.Failure(
        "The Google account picker is unavailable on this device. Update Google Play services and try again."
      )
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

  /**
   * Google-branded button flow. Used only when the account picker cannot be displayed.
   */
  private suspend fun requestGoogleButtonFlow(
    manager: CredentialManager,
    credentialContext: Context,
    clientId: String,
    nonce: String,
  ): Credential {
    val signInOption = buildGoogleButtonOption(clientId, nonce)
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    return manager.getCredential(credentialContext, request).credential
  }

  private fun extractGoogleToken(credential: Credential): GoogleCredentialResult {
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
