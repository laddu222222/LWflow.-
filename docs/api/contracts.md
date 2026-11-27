# LWflow API & Integration Contracts

## 1. Custom HTTP / Webhook Execution (`AutomationHttpClient.executeHttpRequest`)
- **Permitted Schemes**: `https://` (plus `http://localhost`, `http://127.0.0.1`, `http://10.0.2.2` for local development bridges).
- **Methods**: `GET`, `POST`, `PUT`, `PATCH`, `DELETE`.
- **Auth Injection**: Reads optional encrypted secret from `AndroidKeystoreVault` and injects `Authorization: Bearer <token>` or `X-API-Key: <token>`.
- **Output Redaction**: Headers, response bodies, and error strings pass through `AndroidKeystoreVault.redactSecrets` before display or persistence.

## 2. MCP JSON-RPC 2.0 Discovery (`AutomationHttpClient.discoverMcpCapabilities`)
- **Transport**: Streamable HTTP / SSE (`Accept: application/json, text/event-stream`).
- **Handshake**:
  1. `initialize` (`protocolVersion: "2025-03-26"`, `clientInfo: { name: "LWflow-Android", version: "2.0.0" }`)
  2. `tools/list` -> parses up to 50 `McpToolSummary` descriptors
  3. `resources/list` -> counts available resources
  4. `prompts/list` -> counts available prompts

## 3. Firebase AI Logic (`AiAgentExecutor.runPrompt`)
- **Models**: `gemini-3.8-flash` (default), `gemini-3.5-flash-lite`, `gemini-4-argon`.
- **Timeout**: `60_000ms` via `withTimeout`.
- **Authentication**: Protected by Firebase App Check; requires zero hardcoded API keys.
