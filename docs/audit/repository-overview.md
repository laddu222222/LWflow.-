# LWflow Repository Overview (Audit)

**Audit Date:** 2026-11-29
**Workspace Root:** `/app/applet`
**Current Repository State:** Android (Kotlin + Jetpack Compose) client application with Firebase Firestore / Auth / AI Logic and local Room + Keystore persistence. No dedicated backend service directory (`lwflow-backend/`) exists yet.

---

## 1. Repository Structure Inventory

### Root Configuration & Metadata
- `settings.gradle.kts`: Project name `"LWflow"`, includes single Gradle module `:app`.
- `gradle/libs.versions.toml`: Central dependency catalog (AGP `9.1.1`, Kotlin `2.4.21`, KSP `2.3.5`, Compose BOM `2024.09.00`, Firebase BOM `35.1.0`, Room `2.7.0`, OkHttp `4.10.0`, DataStore `1.1.7`, Robolectric `4.16.1`).
- `app/build.gradle.kts`: `namespace = "com.example"`, `applicationId = "com.aistudio.lwflow.k7m4xp"`, `compileSdk = 36`, `minSdk = 24`, `targetSdk = 36`.
- `firebase.json` & `firebase-blueprint.json`: Firebase Firestore configuration (`database`: `ai-studio-android-readthis-c0ad9529-728b-4008-8337-6a11a53b4256`) and schema blueprint.
- `firestore.rules` & `firestore.test.js`: Zero-trust user-scoped Firestore rules and 4 emulator rules tests.
- `.env.example`: Environment placeholder documentation (Firebase App Check model, zero secrets).
- `README.md` & `IMPLEMENTATION_STATUS.md`: High-level project notes and Android feature matrix.

### Existing Android Application (`app/src/main/java/com/example/`)
| Package / Layer | Files | Purpose |
| --- | --- | --- |
| Entry | `MainActivity.kt`, `ui/LwflowApp.kt` | Edge-to-edge Compose host, navigation routes, drawer + adaptive bottom bar / rail |
| `auth/` | `AuthModels.kt`, `AuthRepository.kt`, `FirebaseAuthRepository.kt`, `GoogleSignInManager.kt`, `SessionManager.kt`, `AuthUseCases.kt`, `AuthNavigation.kt`, `AccountSetupScreen.kt`, `AuthViewModel.kt`, `SplashScreen.kt` | Firebase Google Sign-In (`CredentialManager`), session refresh & optional sandbox profile fallback |
| `domain/model/` | `AutomationModels.kt`, `IntegrationCatalogModels.kt`, `UiState.kt` | Core domain data classes (`UserProfile`, `Workspace`, `WorkflowDocument`, `WorkflowNode`, `WorkflowConnection`, `ConnectedAccount`, `McpServerConnection`, `CustomIntegration`, `AiAgentConfig`, `WorkflowExecution`, etc.) |
| `domain/engine/` | `WorkflowEngine.kt`, `AiWorkflowGenerator.kt` | Pure Kotlin DAG validation, cycle detection, topological ordering, `{{ $json.* }}` resolution, condition evaluation, dashboard metrics, prompt enhancer & AI workflow generator (`Firebase.ai`) |
| `data/catalog/` | `IntegrationCatalog.kt` | 30-category catalog with `ApiAvailabilityTier` disclosures |
| `data/local/` | `LwflowDatabase.kt`, `UserPreferencesDataStore.kt`, `ConnectivityObserver.kt` | Room v2 (`cached_workflows`, `recent_searches`, `workspace_notifications`), DataStore theme/font/corner-radius prefs, network observer |
| `data/remote/` | `AutomationRepository.kt`, `AutomationClients.kt`, `AuthManager.kt`, `AppCheckConfig.kt`, `FirestoreErrorHandler.kt` | Firestore realtime listeners & transactions, OkHttp custom HTTP & MCP JSON-RPC 2.0 client, Firebase AI executor (`gemini-3.8-flash` etc.) |
| `data/security/` | `AndroidKeystoreVault.kt` | Device-local AES-256-GCM encryption via `AndroidKeyStore`, `maskSecret()`, `redactSecrets()` |
| `ui/screens/` | `HomeDashboardScreen.kt`, `WorkflowsScreen.kt`, `WorkflowEditorScreen.kt`, `WorkflowEditorSheets.kt`, `AiWorkflowCreatorScreen.kt`, `AiAgentsAndExecutionsScreens.kt`, `ChromeAutomationScreen.kt`, `IntegrationsHubScreen.kt`, `McpAndCustomScreens.kt`, `WorkspaceProfileScreen.kt`, `DrawerFeatureScreens.kt`, `AuthScreen.kt` | Material 3 Compose UI across Home, Workflows, AI Creator/Agents, Chrome Browser+Automation, Integrations Hub, MCP, Custom HTTP, Credentials, Team/Governance, Dev Tools, Theme Studio, Support |
| `ui/viewmodel/` | `LwflowViewModel.kt` | Central reactive `StateFlow<UiState<WorkspaceDashboardSnapshot>>`, undo/redo editor state, execution runner, error diagnosis trigger |
| `ui/theme/` & `ui/components/` | `Color.kt`, `Theme.kt`, `Type.kt`, `LwflowComponents.kt`, `LWflowNavigationDrawer.kt` | M3 dynamic/preset themes, bundled TTF fonts, drawer menu |
| `app/src/test/` | `ExampleUnitTest.kt`, `ExampleRobolectricTest.kt`, `LwflowAutomationEngineTest.kt`, `AuthFlowTest.kt` | JVM unit tests & Robolectric tests |

### Existing Documentation (`docs/`)
- `docs/architecture/system-overview.md`
- `docs/api/contracts.md`
- `docs/database/schema.md`
- `docs/security/security-checklist.md`

---

## 2. Container Runtime Audit
Verified directly in the container:
- **Available**: `Node.js v22.23.4`, `npm 10.9.9` (with registry connectivity verified via `npm ping`), `Java` + `Gradle 9.3.1`, `Python 3`, `Firebase CLI 15.35.0`.
- **Absent**: `docker`, `docker-compose`, `psql` (PostgreSQL daemon/CLI), `redis-server`, `temporal` server/CLI.

---

## 3. Summary Assessment
The repository currently contains a rich, working **Android client** that executes lightweight single-device operations (`WorkflowEngine` test preview, direct `OkHttp` calls, `Firebase.ai` prompts, local `WebView` browser automation) and persists user-scoped documents in Firestore or offline in-memory/Room state. **There is no dedicated server-side modular backend (`lwflow-backend/`), relational database, durable Temporal orchestration engine, BullMQ worker fleet, server-side OAuth token broker, or multi-tenant RBAC engine yet.**
