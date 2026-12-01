# LWflow — Android Work Automation Platform

> **Connect apps. Build workflows. Automate work.**

LWflow is an Android-first work automation platform built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase Firestore**, **Firebase Auth (native Google account picker via Credential Manager + Google Identity Services)**, **Firebase AI Logic (Gemini)**, **Room**, **DataStore**, **OkHttp**, and **Android Keystore (AES-256-GCM)**.

## Native Google Sign-In

Tapping **"Sign in with Google"** opens the phone's own Google account picker through AndroidX
Credential Manager and the Google Identity Services provider bundled with Google Play services.

1. The native account picker lists **every Google account on the device** (`filterByAuthorizedAccounts = false`).
2. Auto-select is disabled, so the operator always chooses an account explicitly.
3. The selected account's Google ID token is exchanged for a Firebase session with
   `GoogleAuthProvider`; the app then returns straight to the LWflow workspace.
4. A cryptographically random nonce is attached to every request to mitigate replay attacks.
5. If the picker cannot be displayed (no accounts, re-authentication required, or the known
   Android 14+ multi-account `TransactionTooLargeException`), the Google-branded button flow is used.

No browser, Chrome tab, WebView, or imitation Google login screen is ever used. Cancellations are
never auto-retried, and authentication tokens are never logged or persisted in plaintext.

## Core Capabilities

1. **Workspace Control Center**: Multi-workspace switcher (`production` / `staging` / `sandbox`), live KPI cards (`Active / Total Workflows`, `Runs Today`, `Succeeded`, `Failed`), recent failures triage, and workspace alert notifications.
2. **Visual & Structured Workflow Builder**: Touch-first mobile DAG editor with Structured and interactive Pan-and-Zoom Canvas modes, Triggers (Manual, Webhook, Schedule/Cron, App Event, Polling), Logic/Data routing (IF, Switch, Merge, Loop, Wait, Filter, Transform), Actions (HTTP Request, App Action, Sandboxed Code, Sub-Workflow, Error Handler), Intelligence (AI Model, AI Agent, MCP Tool), Undo/Redo, validation (`WorkflowEngine`), and live Test Preview execution (`mode = "test_preview"`).
3. **30-Category Integration Catalog & Credentials Vault**: Categorized connectors including Social Media, Communication, Productivity, DevOps, CRM, Payments, Databases, Cloud, and AI, with explicit API availability tiers (`Direct HTTPS / Key`, `OAuth + Backend`, `Policy / Approval Gated`). Raw API tokens are encrypted locally in `AndroidKeystoreVault` (`AES/GCM/NoPadding`), while only masked hints (`••••xxxx`) sync to Firestore.
4. **MCP Server Hub**: Connect remote **Streamable HTTP** and **SSE** Model Context Protocol servers over JSON-RPC 2.0 (`initialize`, `tools/list`, `resources/list`, `prompts/list`), inspect discovered tools, and configure human-approval policies.
5. **Custom API & Webhook Builder**: Build REST/GraphQL/Webhook connectors, attach Bearer or API-key auth, execute real HTTPS requests via `OkHttp`, inspect redacted headers/JSON responses, and publish connectors to the workspace.
6. **AI Agents & Models**: Configure Gemini (`gemini-3.8-flash`, `gemini-3.5-flash-lite`, `gemini-4-argon`) and external provider profiles, attach MCP tools, and run live Gemini prompts through **Firebase AI Logic** (`Firebase.ai` + App Check).
7. **Execution Logs & Diagnostics**: Filter runs by status (`Succeeded`, `Failed`, `Running`, `Waiting`, `Cancelled`), distinguish `Live Run`, `Test Preview`, and `AI Agent Run` modes, and inspect redacted step-by-step traces.

## Resilient Startup

`AuthManager.kt` and `AppCheckConfig.kt` safely guard `FirebaseApp`, `FirebaseAuth`, `FirebaseFirestore`, and `CredentialManager` initialization. If `app/google-services.json` is missing or contains placeholders (such as in external CI builds), the app launches cleanly and offers **Local Sandbox Mode** for offline workflow design, live HTTPS testing, and remote MCP discovery.
