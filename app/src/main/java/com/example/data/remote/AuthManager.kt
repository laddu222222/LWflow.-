package com.example.data.remote

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private const val TAG = "Auth"

private fun isPlaceholderFirebaseOptions(options: FirebaseOptions): Boolean {
  val projectId = options.projectId.orEmpty().trim()
  val apiKey = options.apiKey.trim()
  val appId = options.applicationId.trim()
  if (projectId.isEmpty() || apiKey.isEmpty() || appId.isEmpty()) return true
  val lowerProject = projectId.lowercase()
  val lowerKey = apiKey.lowercase()
  val lowerAppId = appId.lowercase()
  return lowerProject.contains("remixed-project-id") ||
    lowerProject.contains("placeholder") ||
    lowerProject.contains("your-project") ||
    lowerKey.contains("placeholder") ||
    lowerKey.startsWith("your_") ||
    lowerAppId.contains("000000000000") ||
    lowerAppId.contains("placeholder")
}

internal fun isPlaceholderClientId(clientId: String): Boolean {
  val trimmed = clientId.trim()
  if (trimmed.isEmpty()) return true
  val lower = trimmed.lowercase()
  return lower.contains("placeholder") ||
    lower.startsWith("your_") ||
    lower.startsWith("000000000000-")
}

fun initializeFirebaseSafely(context: Context): Boolean {
  return try {
    val appContext = context.applicationContext
    val app =
      if (FirebaseApp.getApps(appContext).isNotEmpty()) {
        FirebaseApp.getInstance()
      } else {
        FirebaseApp.initializeApp(appContext)
          ?: buildFirebaseOptionsFromResources(appContext)?.let { options ->
            FirebaseApp.initializeApp(appContext, options)
          }
      }
    if (app == null) {
      Log.w(TAG, "FirebaseApp.initializeApp returned null (missing google-services.json)")
      false
    } else if (isPlaceholderFirebaseOptions(app.options)) {
      Log.w(TAG, "FirebaseApp options appear to be placeholder values; skipping Firebase activation")
      false
    } else {
      true
    }
  } catch (e: Exception) {
    Log.w(TAG, "Firebase initialization failed safely: ${e.message}", e)
    false
  }
}

private fun buildFirebaseOptionsFromResources(context: Context): FirebaseOptions? {
  val appId = getOptionalStringResource(context, "google_app_id") ?: return null
  val apiKey = getOptionalStringResource(context, "google_api_key") ?: return null
  val projectId = getOptionalStringResource(context, "project_id") ?: return null
  val builder =
    FirebaseOptions.Builder()
      .setApplicationId(appId)
      .setApiKey(apiKey)
      .setProjectId(projectId)
  getOptionalStringResource(context, "gcm_defaultSenderId")?.let { builder.setGcmSenderId(it) }
  getOptionalStringResource(context, "google_storage_bucket")?.let { builder.setStorageBucket(it) }
  return builder.build()
}

fun safeFirebaseAuth(context: Context): FirebaseAuth? {
  if (!initializeFirebaseSafely(context)) return null
  return try {
    FirebaseAuth.getInstance()
  } catch (e: Exception) {
    Log.w(TAG, "FirebaseAuth unavailable: ${e.message}", e)
    null
  }
}

internal fun resolveWebClientId(context: Context): String? =
  getOptionalStringResource(context, "default_web_client_id")

@SuppressLint("DiscouragedApi")
internal fun getOptionalStringResource(context: Context, name: String): String? {
  val appContext = context.applicationContext
  val directResId =
    when (name) {
      "default_web_client_id" -> R.string.default_web_client_id
      "firestore_database_id" -> R.string.firestore_database_id
      "recaptcha_site_key" -> R.string.recaptcha_site_key
      "google_app_id" -> R.string.google_app_id
      "google_api_key" -> R.string.google_api_key
      "project_id" -> R.string.project_id
      "gcm_defaultSenderId" -> R.string.gcm_defaultSenderId
      "google_storage_bucket" -> R.string.google_storage_bucket
      else -> 0
    }
  if (directResId != 0) {
    val directValue =
      runCatching { appContext.getString(directResId).trim().takeIf { it.isNotEmpty() } }.getOrNull()
    if (directValue != null) return directValue
  }
  return try {
    val resId = appContext.resources.getIdentifier(name, "string", appContext.packageName)
    if (resId == 0) null else appContext.getString(resId).trim().takeIf { it.isNotEmpty() }
  } catch (_: Exception) {
    null
  }
}

fun diagnoseFirebaseSetup(context: Context): String? {
  val appContext = context.applicationContext
  if (!initializeFirebaseSafely(appContext)) {
    val appId = getOptionalStringResource(appContext, "google_app_id")
    val projectId = getOptionalStringResource(appContext, "project_id")
    return "FirebaseApp init failed (projectId=${projectId ?: "missing"}, appIdPresent=${appId != null})."
  }
  val authOk =
    try {
      FirebaseAuth.getInstance()
      true
    } catch (e: Exception) {
      return "FirebaseAuth unavailable: ${e.localizedMessage ?: e.javaClass.simpleName}"
    }
  if (!authOk) return "FirebaseAuth unavailable."
  val clientId = resolveWebClientId(appContext)
  if (clientId == null) {
    return "OAuth Web Client ID resource (default_web_client_id) was not found."
  }
  if (isPlaceholderClientId(clientId)) {
    return "OAuth Web Client ID is still a placeholder value."
  }
  return null
}

fun safeFirestore(context: Context): FirebaseFirestore? {
  if (!initializeFirebaseSafely(context)) return null
  return try {
    val dbId = getOptionalStringResource(context, "firestore_database_id")
    if (dbId == null || dbId.contains("placeholder", ignoreCase = true)) {
      Log.w(TAG, "Firestore database ID is missing or placeholder")
      null
    } else {
      FirebaseFirestore.getInstance(dbId)
    }
  } catch (e: Exception) {
    Log.w(TAG, "FirebaseFirestore unavailable: ${e.message}", e)
    null
  }
}

fun safeCredentialManager(context: Context): CredentialManager? =
  try {
    CredentialManager.create(context)
  } catch (e: Exception) {
    Log.w(TAG, "CredentialManager initialization failed: ${e.message}", e)
    null
  }

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
  val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
  addAuthStateListener(listener)
  awaitClose { removeAuthStateListener(listener) }
}

fun attemptAutoSignIn(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onUnauthenticated: () -> Unit,
  scope: CoroutineScope,
) {
  val auth = safeFirebaseAuth(context)
  if (auth == null || credentialManager == null) {
    onUnauthenticated()
    return
  }
  try {
    if (auth.currentUser != null) {
      onAuthSuccess()
      return
    }
  } catch (e: Exception) {
    Log.w(TAG, "Failed checking current Firebase user: ${e.message}")
    onUnauthenticated()
    return
  }
  val clientId = getOptionalStringResource(context, "default_web_client_id")
  if (clientId == null || isPlaceholderClientId(clientId)) {
    onUnauthenticated()
    return
  }
  val googleIdOption =
    GetGoogleIdOption.Builder()
      .setFilterByAuthorizedAccounts(true)
      .setServerClientId(clientId)
      .setAutoSelectEnabled(true)
      .build()
  val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(context, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onUnauthenticated()
      }
    } catch (_: Exception) {
      onUnauthenticated()
    }
  }
}

fun onGoogleSignInClicked(
  context: Context,
  credentialManager: CredentialManager?,
  onAuthSuccess: () -> Unit,
  onAuthError: (String) -> Unit,
  scope: CoroutineScope,
  onAuthCancelled: () -> Unit = {},
) {
  val auth = safeFirebaseAuth(context)
  if (auth == null) {
    onAuthError("Firebase is not configured (missing or placeholder google-services.json).")
    return
  }
  if (credentialManager == null) {
    onAuthError("Google Credential Manager is unavailable on this device.")
    return
  }
  val clientId = getOptionalStringResource(context, "default_web_client_id")
  if (clientId == null || isPlaceholderClientId(clientId)) {
    onAuthError("Google Sign-In configuration missing or uses placeholder values.")
    return
  }
  val activity = context as? Activity
  if (activity == null) {
    onAuthError("Unable to launch Google Sign-In from non-activity context")
    return
  }
  val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
  val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
  scope.launch {
    try {
      val cred = credentialManager.getCredential(activity, request).credential
      if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
        onAuthSuccess()
      } else {
        onAuthError("Unexpected credential type received from Credential Manager")
      }
    } catch (e: GetCredentialCancellationException) {
      Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
      onAuthCancelled()
    } catch (e: Exception) {
      Log.e(TAG, "Google Sign-In failed", e)
      onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
    }
  }
}

fun signOut(
  credentialManager: CredentialManager?,
  scope: CoroutineScope,
  auth: FirebaseAuth? = null,
  onSignOutComplete: () -> Unit = {},
) {
  scope.launch {
    withContext(NonCancellable) {
      try {
        credentialManager?.clearCredentialState(ClearCredentialStateRequest())
      } catch (e: Exception) {
        Log.w(TAG, "Failed to clear credential state: ${e.message}")
      } finally {
        try {
          (auth ?: FirebaseAuth.getInstance()).signOut()
        } catch (e: Exception) {
          Log.w(TAG, "FirebaseAuth signOut skipped: ${e.message}")
        }
        onSignOutComplete()
      }
    }
  }
}
