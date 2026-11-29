# LWflow Frontend-to-Backend Gap Analysis (Audit)

This audit classifies every required capability across the existing Android client and the target backend specification into **Implemented**, **Partially Implemented**, **Missing**, or **Refactoring Needed**.

---

## 1. Feature Classification Matrix

| Capability Domain | Classification | Current State (Evidence) | Backend Gap / Action Required |
| --- | --- | --- | --- |
| **Android App Shell & Navigation** | **Implemented** | 5 primary tabs, drawer menu, adaptive rail, theme studio (`LwflowApp.kt`, `DrawerFeatureScreens.kt`) | Preserve working Android frontend; document unified `/api/v1/` contracts for future sync |
| **Auth & Session Management** | **Partially Implemented** (Client Firebase only) | Google Sign-In via `CredentialManager` (`AuthManager.kt`), bypassed at startup for immediate workspace access | **Missing backend auth**: Email/password registration, scrypt/argon2id hashing, JWT + refresh token rotation, device sessions, MFA, verification/reset tokens, brute-force rate limit |
| **Workspaces, Teams & RBAC** | **Refactoring Needed** | `Workspace` nested under `/users/{userId}` (`firestore.rules`); drawer team UI is client-only metadata | Move to first-class multi-tenant `Workspace`, `WorkspaceMember`, `Role` (Owner..Viewer + Custom), `Permission`, workspace invitations & strict server RBAC guards |
| **Workflow CRUD & Versioning** | **Partially Implemented** | Client creates/edits workflows with integer `version` counter; overwrites document in Firestore | Add immutable `WorkflowVersion` snapshots, lifecycle statuses (`Draft`..`Archived`), rollback, folders, favorites, search, duplication |
| **Workflow Graph & Validation** | **Partially Implemented** | `WorkflowEngine.kt` validates triggers, dangling edges, cycles, `{{ $json.* }}` tokens, `IF` expressions | Elevate to server executable graph with typed ports, switch/loop/merge/error/AI-agent connections, and credential checks |
| **Node Registry & 40 Categories** | **Partially Implemented** | `WorkflowNodeType` has 20 enum values (`AutomationModels.kt`); limited node fields | Build central Versioned Node Registry covering all **40 catalog categories** with schemas, operations, test handlers, and verified runnable handlers |
| **Node Testing & Field Assistant** | **Partially Implemented** | Custom HTTP request tester exists (`testCustomHttpRequest`); no per-node test API or inline AI field helper | Implement `POST /api/v1/nodes/:id/test` and `POST /api/v1/ai/assist-field` with structured non-destructive suggestions |
| **AI Model Gateway** | **Partially Implemented** | Gemini works via `Firebase.ai` on Android; OpenAI/Anthropic/Groq/Ollama return "runs via backend worker" error (`AutomationRepository.kt:1043`) | Implement backend AI Gateway adapters (OpenAI, Gemini, Anthropic, Groq, Ollama, Custom OpenAI-compatible) with fallback, streaming/structured JSON, usage & cost tracking |
| **AI Workflow Generator & Prompt Enhancer** | **Partially Implemented** | `AiWorkflowGenerator.kt` exists on client for local drafts | Implement backend `/ai/enhance-prompt` and `/ai/generate-workflow` against verified Node Registry + connected workspace accounts |
| **AI Agents (Tools, Memory, Knowledge)** | **Partially Implemented** | `AiAgentConfig` stores single `allowedTools` list and `requireApproval` flag | Build typed server `AgentConfiguration`, `AgentToolConnection`, `AgentMemoryReference`, knowledge ingestion & tool permission/approval gates |
| **Integration Hub & Catalog** | **Partially Implemented** | `IntegrationCatalog.kt` defines 30 categories & `ApiAvailabilityTier` statically on Android | Serve dynamic `IntegrationProvider`, `IntegrationDefinition`, `ProviderCapability` via `/api/v1/integrations/providers` |
| **OAuth 2.0 & Server Credential Vault** | **Missing (Backend)** | Device-only `AndroidKeystoreVault` stores raw tokens locally; no backend OAuth code exchange | Build AES-256-GCM envelope Credential Vault, PKCE OAuth state/callback/refresh/revocation, secret masking, zero secret logging |
| **Social Media Integration & Publishing** | **Missing (Backend)** | Catalog metadata entries only (`meta_graph`, `youtube`, `linkedin`, `x_platform`, `tiktok`) | Build modular adapters (`Instagram`, `Facebook`, `YouTube`, `TikTok`, `X`, `LinkedIn`, `Pinterest`, `Reddit`, `Threads`) + capability matrix + publishing queue with idempotency |
| **Approval System (Human/Auto/Conditional)** | **Missing** | Only boolean flags (`requiresApproval` on MCP/Agents, confirmation dialog in Chrome relay) | Build `ApprovalPolicy`, `ApprovalRule`, `ApprovalRequest`, `ApprovalDecision`, `ApprovalHistory` with Human, Auto & Conditional routing + pause/resume |
| **Durable Execution Engine (Temporal) & Workers** | **Missing** | Sequential preview loop in Android (`runWorkflowTestPreview`) | Build Temporal workflow & activity orchestration definitions + isolated background worker modules + local runnable state machine for offline/non-Temporal dev verification |
| **Triggers, Scheduler & Webhooks** | **Missing (Backend)** | `TRIGGER_SCHEDULE` & `TRIGGER_WEBHOOK` modeled in enum only | Build timezone-aware Scheduler (`cron`, one-time, misfire, deduplication) and HMAC-signed/replay-protected Webhook endpoints |
| **Browser Automation (Playwright)** | **Partially Implemented** (Client WebView) | In-app Android `WebView` handles interactive browser & JS inspect (`ChromeAutomationScreen.kt`) | Build server Playwright controller & worker with strict SSRF IP/DNS blocking, session isolation, download/screenshot capture & action approvals |
| **MCP & Custom Integrations** | **Partially Implemented** | Android does real HTTPS JSON-RPC 2.0 MCP discovery (`initialize`, `tools/list`, `resources/list`, `prompts/list`) | Add server-side MCP registry, SSRF-guarded JSON-RPC client, tool execution audit logging, Custom REST/GraphQL/Node definitions & sandboxed code runner |
| **Files & Media (S3-compatible)** | **Missing** | Android uses system Photo Picker / File Picker URIs locally | Build S3-compatible presigned upload/download/metadata/validation service (magic-byte + MIME + size enforcement) |
| **Notifications & Analytics / OpenTelemetry** | **Partially Implemented** | Room local alerts & simple KPI counts (`WorkflowEngine.computeMetrics`) | Build multi-channel Notification service (deduplicated) + OpenTelemetry metrics/tracing + `/api/v1/analytics` endpoints |
| **Error Management & Recovery** | **Partially Implemented** | Android shows `AiErrorDiagnosis` dialog in `ExecutionDetailScreen` | Build centralized error classifier, **Fix Automatically with AI** & **Fix Manually** API workflows, retry circuit-breaker & audit trail |

---

## 2. Frontend Compatibility Guarantees
To keep the existing Android app intact during backend rollout:
- Android's `WorkflowStatus`, `WorkflowNodeType`, `ConnectionStatus`, `McpTransport`, `McpAuthMode`, `ExecutionStatus`, and `ExecutionMode` wire values (`snake_case` / lowercase strings) are preserved or explicitly mapped in backend schemas/adapters.
- No breaking edits will be made to Android Gradle or Kotlin files while constructing `lwflow-backend/`.
