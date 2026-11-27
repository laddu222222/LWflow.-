# LWflow Security Checklist

- [x] **No Hardcoded Secrets**: Zero API keys in source code, `metadata.json`, or `.env.example`. Gemini calls use Firebase AI Logic + App Check.
- [x] **Zero-Trust Firestore Rules**: Strict `isOwner(userId)` isolation, `FieldValue.serverTimestamp()` checks, bounded array sizes, immutable IDs, and owner-only role creation. Verified with `firestore.test.js` (`4/4` passing against emulator).
- [x] **Android Keystore Encryption**: `AndroidKeystoreVault` uses 256-bit `AES/GCM/NoPadding` keys inside `AndroidKeyStore`. Raw secrets never leave the device in Firestore payloads.
- [x] **Log & Trace Redaction**: HTTP headers, response bodies, and error strings run through `AndroidKeystoreVault.redactSecrets`.
- [x] **HTTPS Enforcement**: Outbound HTTP actions and MCP endpoints block cleartext public `http://` URLs.
- [x] **Crash-Safe Startup**: Missing/placeholder `google-services.json` never crashes `MainActivity` or `AuthManager`.
- [x] **Google Play Compliance**: Minimum-privilege `INTERNET` and `ACCESS_NETWORK_STATE` permissions only; no broad storage permissions.
