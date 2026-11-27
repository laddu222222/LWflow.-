# LWflow System Architecture

## Layer Overview

- **Presentation (`ui/`)**: Jetpack Compose + Material 3 screens (`HomeDashboardScreen`, `WorkflowsScreen`, `WorkflowEditorScreen`, `IntegrationsHubScreen`, `McpHubScreen`, `CustomIntegrationsScreen`, `AiAgentsScreen`, `ExecutionsScreen`, `ExecutionDetailScreen`, `WorkspaceProfileScreen`, `AuthScreen`) driven by `LwflowViewModel` (`StateFlow<UiState<WorkspaceDashboardSnapshot>>`).
- **Domain (`domain/`)**: Immutable models (`AutomationModels.kt`, `IntegrationCatalogModels.kt`) and pure Kotlin `WorkflowEngine` (DAG validation, cycle detection, topological ordering, `{{ $json.* }}` expression substitution, dashboard KPI computation).
- **Data & Security (`data/`)**:
  - `AutomationRepository`: Real-time Firestore snapshot listeners, transactions, offline sandbox fallback, and workflow/AI execution logging.
  - `AutomationHttpClient`: `OkHttp` client enforcing HTTPS (plus explicit local dev hosts) for custom webhook tests and MCP JSON-RPC 2.0 capability discovery.
  - `AiAgentExecutor`: `Firebase.ai` client with `withTimeout(60_000L)` and `AppCheck` protection.
  - `AndroidKeystoreVault`: Hardware-backed AES-256-GCM encryption for API keys/tokens and log secret redaction.
  - `LwflowDatabase` (Room v2) & `UserPreferencesDataStore`: Offline workflow cache, recent search history, workspace alert feed, and theme/notification preferences.
