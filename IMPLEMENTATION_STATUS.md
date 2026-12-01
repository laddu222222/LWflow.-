# LWflow Implementation Status

| Module | Status | Implementation Notes |
| --- | --- | --- |
| Firebase Auth (Google Sign-In) + Safe Fallback | Implemented | `GoogleSignInManager.kt` uses `CredentialManager` + `GetGoogleIdOption` to show the native Google account picker over every account on the device (`filterByAuthorizedAccounts = false`, auto-select disabled), falling back to `GetSignInWithGoogleOption` only when the picker cannot be displayed (no accounts, re-auth, Android 14+ `TransactionTooLargeException`). A per-request `SecureRandom` nonce mitigates replay attacks; cancellations are never auto-retried; tokens are never logged. Safe runtime fallback to Local Sandbox when `google-services.json` is absent/placeholder. |
| Firebase App Check | Implemented | `AppCheckConfig.kt` installs Debug provider in debug builds (synchronous `.commit()` debug token) and Play Integrity / reCAPTCHA in release. |
| Firestore Cloud Persistence & Rules | Implemented & Tested | 8 collections under `/users/{userId}` with strict `firestore.rules` verified by 4/4 tests in `firestore.test.js` and deployed. |
| Android Keystore Secrets Vault | Implemented & Tested | `AndroidKeystoreVault.kt` (`AES/GCM/NoPadding`) stores tokens locally; `maskSecret` and `redactSecrets` verified by unit tests. |
| Visual & Structured Workflow Editor | Implemented | `WorkflowEditorScreen.kt` + `WorkflowEditorSheets.kt` + `WorkflowEngine.kt` with DAG validation, cycle checks, undo/redo, and `test_preview` execution. |
| 30-Category Integration Catalog | Implemented | `IntegrationCatalog.kt` with Social Media, SaaS, DevOps, AI, DB, and honest `ApiAvailabilityTier` disclosures. |
| MCP Server Hub (JSON-RPC 2.0) | Implemented | `AutomationHttpClient.discoverMcpCapabilities` performs real `initialize`, `tools/list`, `resources/list`, and `prompts/list` over HTTPS. Stdio local bridges remain backend-hosted. |
| Custom API & Webhook Tester | Implemented | `CustomIntegrationsScreen` + `AutomationHttpClient.executeHttpRequest` via `OkHttp` with secret redaction. |
| AI Agents (Firebase AI Logic) | Implemented | `AiAgentExecutor` executes Gemini models via `Firebase.ai` with 60s timeout; external providers (OpenAI/Anthropic/Groq/Ollama) documented as backend worker targets. |
| Scheduled Cron / Background Workers | Architecture Documented | Workflow schedules (`trigger_schedule`) are validated and persisted in Firestore (`status = "active"`). Long-lived 24/7 cron & webhook ingress run on backend workers rather than keeping the Android device awake. |
