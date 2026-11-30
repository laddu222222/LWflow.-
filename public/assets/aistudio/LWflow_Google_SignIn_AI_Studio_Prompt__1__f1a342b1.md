# LWflow — Fix Google Sign-In (AI Studio Coding Prompt)

## Role

Act as a senior Android Kotlin + Jetpack Compose + Firebase Authentication engineer. Work directly in the existing LWflow Android project. Do not rebuild the app from scratch and do not redesign unrelated screens.

## Confirmed repository facts

- Android application ID: `com.aistudio.lwflow.k7m4xp`
- Existing Google sign-in implementation: `app/src/main/java/com/example/auth/data/GoogleSignInManager.kt`
- Existing Firebase initialization and configuration diagnostics: `app/src/main/java/com/example/data/remote/AuthManager.kt`
- Existing Firebase authentication repository: `app/src/main/java/com/example/auth/data/FirebaseAuthRepository.kt`
- The app already uses Android Credential Manager / Google ID credential APIs.
- `app/build.gradle.kts` already applies the Google Services Gradle plugin and Firebase dependencies.
- The project currently does **not** contain `app/google-services.json`.
- Current Gradle configuration uses `missingGoogleServicesStrategy = WARN`; this warning does not make Firebase sign-in work without real Firebase configuration.

## Main objective

Make the existing Google Sign-In flow work correctly after the project owner supplies the real Firebase Android configuration. Keep the current LWflow UI and local/guest mode behavior intact.

## Required implementation tasks

1. Audit the existing Google sign-in and Firebase initialization code before changing anything.
2. Keep the existing application ID exactly:
   `com.aistudio.lwflow.k7m4xp`
3. Confirm the Google Services plugin is applied once, with compatible versions managed by the existing version catalog. Do not add duplicate plugins or dependencies.
4. Confirm the app reads the generated `default_web_client_id` resource from the Firebase Google Services plugin output and passes the **Web OAuth client ID** to Credential Manager's `setServerClientId(...)`.
5. Do not use the Android OAuth client ID as `serverClientId`.
6. Keep the existing Credential Manager flow, cancellation handling, account-picker fallback, Firebase credential exchange, session restoration, and logout behavior unless a concrete defect is found.
7. Make configuration errors clear and actionable. If `google-services.json` is absent or placeholder data is detected, show a setup-required message; do not show a fake successful login.
8. Ensure Firebase Auth receives the Google ID token through `GoogleAuthProvider.getCredential(idToken, null)` and signs in using Firebase Auth.
9. On success, persist/restore the authenticated LWflow session using the existing session architecture. On cancellation, return to the signed-out state without displaying a failure. On network or provider errors, show a useful retryable error.
10. Add or update unit tests for missing configuration, placeholder configuration, cancellation, successful credential exchange, and Firebase errors where the current architecture permits.
11. Review logs and UI error messages to ensure ID tokens, access tokens, API keys, passwords, and other secrets are never logged or displayed.
12. Preserve Guest/Local mode. Google sign-in must remain optional and must not prevent local workflow editing.
13. Keep the existing Account / Workspace / Settings screen design. Do not add a new top-level tab or change the five main navigation destinations.

## Firebase configuration that the project owner must supply

The coding agent must not invent, generate, or hardcode Firebase credentials.

The project owner must create/register the Firebase Android app with this exact package ID:

`com.aistudio.lwflow.k7m4xp`

Then the owner must provide the real Firebase-generated file at:

`app/google-services.json`

The file must belong to the correct Firebase project and Android package. It must contain valid Firebase app configuration and the generated OAuth client entries, including the Web client used for Google ID token sign-in.

If this file is not present in the AI Studio workspace, stop and tell the owner exactly where to upload it. Do not create a fake JSON file or replace it with placeholder values.

## Firebase Console steps for the owner

1. Open Firebase Console: https://console.firebase.google.com/
2. Create or open the LWflow Firebase project.
3. Add an Android app using package ID `com.aistudio.lwflow.k7m4xp`.
4. Download the real `google-services.json`.
5. Upload/place it in the Android module's `app/` directory as `app/google-services.json`.
6. In Firebase Console → Project settings → Your apps → Android app, register the SHA-1 and SHA-256 fingerprints for the key that signs the APK being tested.
7. Enable Firebase Authentication → Sign-in method / providers → Google. Select a support email if prompted.
8. Download the updated `google-services.json` again after adding the fingerprints, and replace the file in `app/`.
9. Rebuild and install a fresh APK.

### Important signing-key note for AI Studio

This project contains AI Studio-specific signing configuration in `app/build.gradle.kts`. **Do not remove, rename, rewrite, or bypass** the existing `signingConfigs`, `buildTypes`, or `signingConfig` assignments.

The SHA fingerprints must match the actual signing certificate of the APK installed on the device. If AI Studio signs the APK with a different key from a local Android Studio debug build, register the fingerprint for the AI Studio signing key as well. Do not assume a locally generated debug SHA matches the AI Studio APK.

## Build and verification

After the owner supplies the real file:

1. Sync Gradle.
2. Build the debug APK using the project's existing AI Studio-compatible build configuration.
3. Confirm the Google Services plugin generated `default_web_client_id`.
4. Confirm Firebase initializes and FirebaseAuth is available.
5. Install the newly built APK.
6. Test Google account selection, successful sign-in, app restart/session restoration, cancellation, sign-out, and Guest/Local mode.
7. Report the actual build/test outcome. Never claim success if the build or sign-in was not tested.

## Do not do these things

- Do not invent a Firebase project ID, API key, app ID, OAuth client ID, SHA fingerprint, or support email.
- Do not create a placeholder `google-services.json`.
- Do not hardcode OAuth client IDs or secrets in Kotlin source.
- Do not put service-account private keys or OAuth client secrets inside the Android app.
- Do not remove the existing AI Studio signing configuration.
- Do not remove Guest/Local mode or force users to sign in.
- Do not replace the existing Google sign-in flow with a WebView-based login.
- Do not claim Google Sign-In is fixed until a real Firebase configuration has been supplied and the APK has been tested.

## Expected final report

When finished, provide:

- Files changed and why.
- Whether `app/google-services.json` was supplied and validated (never print its secret/config contents).
- Whether the Web OAuth client ID resource was generated.
- Whether Firebase Authentication initializes.
- Build result and tests actually run.
- Any remaining owner action, especially SHA fingerprint registration or enabling Google provider.

If the Firebase file is still missing, stop after safe code/config validation and clearly ask the owner to upload the real file.
