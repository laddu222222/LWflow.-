# LWflow Current Architecture Analysis (Audit)

## 1. Current System Topology
At present, LWflow operates as a **client-centric Android architecture** paired with **Google Firebase serverless primitives**:

```text
+-------------------------------------------------------------------+
| Android Jetpack Compose App (app/src/main/java/com/example/)      |
|  - UI Screens & Drawer (LwflowApp + 13 screens)                   |
|  - LwflowViewModel (MVI/MVVM reactive StateFlows)                 |
|  - WorkflowEngine (Client-side DAG validator & preview runner)    |
|  - AutomationHttpClient (OkHttp direct HTTPS / MCP JSON-RPC 2.0)  |
|  - AiAgentExecutor (Firebase AI Logic SDK -> Gemini)              |
|  - WebView (In-app Chrome browser & JS DOM automation)            |
+----------------+----------------------------------+---------------+
                 |                                  |
                 v                                  v
+----------------------------------+  +-----------------------------+
| Device-Local Storage             |  | Firebase Cloud Services     |
|  - AndroidKeystoreVault (AES-GCM)|  |  - Firebase Auth (optional  |
|  - Room DB (lwflow_local.db v2)  |  |    at runtime per UX rules) |
|  - Preferences DataStore         |  |  - Cloud Firestore          |
+----------------------------------+  |    /users/{userId}/...      |
                                      |  - Firebase App Check       |
                                      +-----------------------------+
```

---

## 2. Persistence & Data Flow Today
1. **Cloud Persistence (Firestore)**:
   - Strictly isolated by user UID (`/users/{userId}/...`) via `firestore.rules`.
   - 8 collections: `users`, `workspaces`, `workflows`, `connections`, `mcpServers`, `customIntegrations`, `aiAgents`, `executions`.
   - **Limitation**: `firestore.rules` enforces `isOwner(userId)`. Workspaces sit *under* a single `/users/{userId}` document rather than being shared first-class multi-member tenants, preventing multi-user team collaboration, RBAC invitations, or cross-member workflow ownership.
   - Furthermore, per user UX decision (`Remove sign in required`), `LwflowAppRoot()` defaults to `user_default_operator` / `isLocalSandbox = true` at launch, meaning writes go to in-memory `MutableStateFlow` stores in `AutomationRepository` unless a Firebase user session is established.
2. **Local Database (Room v2) & Keystore**:
   - Room caches workflow summaries, recent searches (last 8), and local workspace notifications.
   - `AndroidKeystoreVault` encrypts raw secrets on-device using AES-256-GCM (`AndroidKeyStore`), storing only `maskedSecretHint` and `hasLocalSecret` in Firestore.

---

## 3. Execution Architecture Today
- **Workflow Validation & Ordering**: `WorkflowEngine.kt` validates non-empty nodes, presence of at least one trigger, self-loops, dangling edges, orphan warnings, HTTPS endpoint checks, and DFS cycle detection, then executes a Kahn topological sort.
- **Preview Execution**: `AutomationRepository.runWorkflowTestPreview` iterates sorted nodes sequentially in a coroutine inside the Android app, supporting `ACTION_HTTP`, `AI_MODEL`/`AI_AGENT` (Gemini only), `LOGIC_IF`, `DATA_FILTER`/`DATA_TRANSFORM`, and simulated delays/stubs for other node types.
- **No Durable Backend Engine**:
  - Background 24/7 cron triggers (`TRIGGER_SCHEDULE`), durable waits, webhook ingress endpoints, retry queues, social OAuth server callbacks, Playwright headless browser workers, and non-Gemini AI providers (`OpenAI`, `Anthropic`, `Groq`, `Ollama`) are documented as target backend capabilities in `IMPLEMENTATION_STATUS.md` and `AutomationRepository.kt:1043`, and do not exist server-side yet.

---

## 4. Security Architecture Today
- **Strengths**:
  - Zero hardcoded keys; Gemini accessed through Firebase AI Logic + App Check (`AppCheckConfig.kt`).
  - Secrets isolated on device in `AndroidKeystoreVault` and redacted via `redactSecrets()`.
  - `AutomationHttpClient` blocks cleartext public `http://` endpoints.
  - `firestore.rules` enforces strict owner isolation, bounded collections (`<= 50` nodes, `<= 100` connections), and timestamp bounds.
- **Current Gaps vs. Server-Side Enterprise Security**:
  - No server-side authentication API (`JWT` / refresh rotation / MFA / brute-force rate limiting).
  - No centralized KMS/envelope-encrypted server Credential Vault with audit logging.
  - No server-side SSRF private-IP/metadata resolver check beyond HTTPS scheme check (e.g., DNS rebinding / RFC1918 blocklist).
  - No approval authorization enforcement on server mutations/executions.
