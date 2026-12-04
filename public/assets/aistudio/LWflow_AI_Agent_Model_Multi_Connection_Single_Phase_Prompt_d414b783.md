# LWflow — AI Agent & AI Model Universal Multi-Connection System
## Single-Phase Implementation Prompt for Google AI Studio

You are a **senior Android, backend, workflow-engine, and AI-integration engineering team** working on the existing LWflow project.

Implement the complete AI Agent Node and AI Model Node multi-connection system in **one unified implementation phase**. Do not split the work into Phase 1, Phase 2, or future phases. Inspect the existing codebase first, then implement the complete feature across the existing architecture.

---

## 1. Primary Objective

Upgrade LWflow so its **AI Agent Node** and **AI Model Node** support flexible, n8n-style, many-to-many connections.

The system must support:

- One AI Agent connected to multiple compatible AI Model nodes.
- One AI Model connected to multiple compatible AI Agent nodes.
- Multiple model connections attached to the same Agent, with no arbitrary hardcoded connection count.
- Multiple compatible Agent connections attached to the same Model, with no arbitrary hardcoded connection count.
- Agent connections to multiple tools, MCP tools, memory providers, and other supported AI capabilities.
- Connection-specific configuration, validation, execution, error handling, and observability.

“Unlimited” means **no arbitrary application-level fixed count**. It does not mean bypassing provider quotas, device/server capacity, execution limits, rate limits, security policies, or resource constraints. Enforce configurable operational limits where necessary and report them clearly.

## 2. Mandatory Repository Audit Before Editing

Inspect the complete existing project structure and identify:

- Android app architecture, navigation, workflow editor, node canvas, node inspector, state management, persistence, and tests.
- Backend API modules, node registry/SDK, workflow execution engine, job queue, database models, AI provider adapters, MCP support, and tests.
- Existing AI Agent and AI Model node implementations, schemas, ports, connection rules, and execution behavior.
- Existing node configuration framework and common inspector layout.
- Existing workflow serialization format and legacy workflow compatibility.

Create a concise implementation checklist in the project documentation, but **do not stop after the audit**. Continue with the implementation in this same task.

Do not replace the project architecture unnecessarily. Reuse existing components and conventions. Do not introduce duplicate node types, duplicate model registries, or parallel connection systems.

## 3. Node Connection Architecture

Implement a typed, graph-based connection architecture.

### 3.1 Connection types

Support clearly typed connection ports, including where applicable:

- `AI_MODEL`
- `AI_AGENT`
- `AI_TOOL`
- `MCP_TOOL`
- `MEMORY`
- `INPUT`
- `OUTPUT`
- `MAIN`
- `TRIGGER`

Use the project's established naming conventions if equivalent types already exist. Maintain explicit compatibility rules between source and target ports.

### 3.2 Many-to-many behavior

The workflow graph must support:

- Multiple model connections from one Agent.
- Multiple Agent connections to one Model.
- Multiple tools connected to one Agent.
- Reusable model nodes where safe and supported.
- Independent configuration for each edge/connection.
- Adding, removing, reconnecting, and reordering compatible connections.
- Saving and restoring every connection accurately.
- Stable connection IDs so editing one connection does not accidentally alter another.

Do not implement connections as a single `modelId` field on the Agent. Use a collection of typed connection records.

### 3.3 Connection data model

Create or adapt a normalized connection model. It should contain equivalent fields to:

- `id`
- `workflowId`
- `sourceNodeId`
- `sourcePortId`
- `targetNodeId`
- `targetPortId`
- `connectionType`
- `displayOrder`
- `enabled`
- `settings`
- `createdAt`
- `updatedAt`

Use the existing database and serialization conventions. Add migrations or backward-compatible schema updates where required.

Validate that:
- Both endpoint nodes exist in the same workflow.
- The source and target ports exist.
- Port types are compatible.
- A connection does not create an invalid graph state.
- Duplicate edges are handled according to the project's rules.
- Cycles are rejected where unsupported, or handled safely where the workflow engine explicitly supports cycles.
- Deleting a node handles its attached connections safely.

## 4. AI Agent Node — Required Features

Upgrade the AI Agent Node with the following capabilities.

### 4.1 Model connections

- Connect multiple AI Model nodes to one Agent.
- Allow the user to choose which connected model is used for a given execution.
- Support a primary model and ordered fallback models.
- Allow automatic model selection only when the user explicitly enables and configures it.
- Allow model switching without deleting and recreating connections.
- Show provider, model name, connection status, and role for each connected model.
- Support per-model connection settings.
- Validate that a selected model supports the requested capabilities.

### 4.2 Agent tools

Allow an Agent to connect to multiple compatible tools, including:

- Built-in LWflow tools.
- App integration tools.
- MCP tools discovered from connected MCP servers.
- Workflow tools or sub-workflow tools where supported.
- Custom tools registered through the existing extension mechanism.

Each tool connection must have:
- Enable/disable control.
- Tool description and input schema.
- Permission scope.
- Execution timeout.
- Optional approval requirement.
- Clear connection and availability status.

The Agent must only invoke tools that are connected, enabled, permitted, and available to the current execution.

### 4.3 Memory connections

Where memory nodes/providers exist, allow multiple compatible memory connections and explicit configuration of:
- Read/write permissions.
- Memory namespace or scope.
- Retrieval limits.
- Context injection behavior.
- Retention policy where supported.

Do not silently share memory between users or workflows. Enforce tenant and user isolation.

### 4.4 Agent behavior settings

Provide configurable settings for:
- Agent instructions/system prompt.
- Maximum iterations or tool-call rounds.
- Execution timeout.
- Tool selection behavior.
- Primary/fallback model policy.
- Retry policy.
- Human approval requirements.
- Structured output mode, if supported.
- Error behavior and stop conditions.

Use safe defaults. Prevent infinite agent loops through explicit iteration, time, and resource budgets.

## 5. AI Model Node — Required Features

Upgrade the AI Model Node so it can be reused by multiple compatible AI Agents and workflow components.

### 5.1 Model configuration

Support the existing provider system and custom model connections, including:
- Provider selection.
- Model selection.
- Custom/compatible API endpoint where supported.
- API key or credential reference.
- Model capability metadata.
- Connection test.
- Enable/disable.
- Secure credential selection.

Never expose raw API keys in workflow JSON, logs, UI summaries, test output, or connection metadata. Store secrets using the project's secure credential system and pass references to runtime services.

### 5.2 Model parameters

Expose only parameters supported by the selected provider/model, such as:
- Temperature.
- Maximum output tokens.
- Top-P.
- Top-K, when supported.
- Frequency penalty, when supported.
- Presence penalty, when supported.
- Stop sequences, when supported.
- Seed, when supported.
- Streaming.
- Response format / JSON mode, when supported.
- Provider-specific safe options.

Do not show unsupported settings as if they work. Preserve provider-specific settings without corrupting generic settings.

### 5.3 Model roles and capabilities

Allow a model connection to be assigned a role where supported, such as:
- Primary chat model.
- Fallback model.
- Reasoning model.
- Fast/low-latency model.
- Vision-capable model.
- Embedding model.
- Structured-output model.

These roles are metadata and routing hints, not guarantees. Verify actual provider/model capabilities before execution.

### 5.4 Shared model behavior

When one Model node is connected to multiple Agents:
- Each Agent may select its own compatible connection role/settings.
- Do not allow one Agent's runtime parameter overrides to mutate another Agent's configuration.
- Resolve shared configuration and per-connection overrides deterministically.
- Keep credentials protected and scoped.
- Avoid unsafe concurrent mutation of shared node state.

## 6. Visual Workflow Editor UX

Implement the connection experience in the existing LWflow workflow editor.

### 6.1 Canvas behavior

- Support multiple connection handles/ports on AI Agent and AI Model nodes.
- Make port types visually distinguishable and understandable.
- Allow users to create multiple valid connections by dragging between compatible ports.
- Show clear feedback for invalid connections.
- Support reconnecting and deleting a single edge.
- Keep the canvas responsive with many edges.
- Prevent overlapping labels and make dense graphs navigable.
- Preserve the existing LWflow premium dark glassmorphism design.

Do not add top-level app tabs or change the existing main navigation.

### 6.2 Node inspector

Keep the established inspector structure:

- Setup
- Options
- Test
- Results
- Help

Use the same inspector framework and common controls across node types. Add node-specific fields only where relevant.

For the AI Agent inspector, include sections equivalent to:
- Agent Instructions
- Connected Models
- Model Routing
- Connected Tools
- MCP Tools
- Memory
- Execution Limits
- Permissions & Approvals
- Advanced Options

For the AI Model inspector, include sections equivalent to:
- Provider
- Credentials
- Model
- Capabilities
- Model Parameters
- Connected Agents/Consumers
- Connection Overrides
- Test Connection
- Advanced Options

Use simple labels and helpful descriptions suitable for beginners. Avoid overwhelming users with advanced settings by default; place them under an Advanced section.

### 6.3 Connection management

From the inspector, users must be able to:
- View all connected models/tools/memory providers.
- Add an existing compatible node connection.
- Create a new compatible node if the project already supports node creation from an inspector.
- Change connection role/order.
- Configure per-connection settings.
- Enable/disable a connection.
- Disconnect a selected connection without deleting the connected node.
- Open the connected node's inspector.

All controls must be functional and persist their changes.

## 7. Execution Engine and Routing

Implement real execution behavior, not UI-only placeholders.

### 7.1 Agent model resolution

At runtime:
1. Load the Agent and its enabled connections.
2. Resolve the requested model role or selection.
3. Validate provider/model availability and capability compatibility.
4. Apply connection-level overrides without mutating shared node configuration.
5. Invoke the selected model through the existing provider adapter.
6. On eligible failures, apply the configured fallback policy.
7. Record the selected model and fallback decisions in execution metadata without exposing secrets.

### 7.2 Fallback rules

Support configurable fallback behavior:
- Ordered fallback list.
- Retryable vs non-retryable error classification.
- Maximum fallback attempts.
- Per-model timeout.
- Overall Agent execution budget.

Do not endlessly retry. Do not silently switch models when the user has disabled fallback. Explain failure reasons in Results.

### 7.3 Tool execution

The Agent may call only tools that:
- Are connected to the Agent.
- Are enabled.
- Have valid schemas.
- Are authorized for the current user/workflow.
- Pass required approval checks.

Validate tool inputs against their schemas before invocation. Validate and normalize tool outputs before returning them to the Agent.

### 7.4 Approvals and permissions

Support:
- Per-tool approval requirement.
- Workflow-level approval policy where available.
- Human approval before sensitive actions.
- Explicit denial and cancellation behavior.
- Audit records for tool calls and approval decisions.

Never bypass an approval gate because an AI model requested the action.

### 7.5 Execution safety

Enforce:
- Maximum Agent iterations.
- Maximum tool calls.
- Per-tool timeout.
- Overall execution timeout.
- Cancellation propagation.
- Rate limits and concurrency controls.
- Safe error handling.
- Tenant/user isolation.
- Secret redaction in logs and results.

## 8. Testing, Results, and Debugging

Implement test support for both node types.

### AI Agent tests
- No model connected.
- One model connected.
- Multiple models connected.
- Primary model selection.
- Fallback model selection.
- Tool enabled/disabled.
- MCP tool permission denied.
- Approval required/approved/denied.
- Iteration limit reached.
- Timeout and provider failure.
- Invalid tool input.
- Shared model used by multiple Agents.

### AI Model tests
- Valid credentials.
- Invalid credentials.
- Unsupported model parameters.
- Capability mismatch.
- Provider timeout.
- Rate limit.
- Streaming response where supported.
- Shared model used by multiple Agents with different overrides.

Show useful field-level validation and execution errors. Results must include safe diagnostic metadata such as node ID, connection ID, selected model/provider, duration, retry/fallback outcome, and redacted error details.

Do not display secrets.

## 9. Persistence, API, and Backward Compatibility

- Persist all graph connections and per-edge settings.
- Update Android data models, serialization, repository/API contracts, backend DTOs, database schema, and execution services consistently.
- Ensure saved workflows reopen with all connections intact.
- Ensure import/export preserves connection IDs, types, ports, ordering, and settings.
- Add schema versioning or migrations if required.
- Maintain compatibility with existing workflows that store a single model reference or legacy Agent configuration.
- Provide a safe migration path from legacy single-model configuration to the new connection collection.
- Do not silently discard unknown configuration fields.
- Avoid storing credentials directly in workflow exports.

## 10. Provider and MCP Integration

Reuse LWflow's existing AI provider and MCP client architecture.

- AI Model nodes must use the central provider adapter/registry.
- Do not hardcode a small fixed list of providers into the node UI.
- Support provider/model discovery only where the provider offers it.
- Allow custom compatible model endpoints only through a secure, validated configuration path.
- MCP tools must be discovered through the configured MCP client and server permissions.
- Do not invent MCP tools or report a tool as connected unless discovery and validation succeeded.
- Do not run arbitrary local processes from Android.
- Keep remote MCP execution behind the project's secure backend/service architecture where applicable.

## 11. Required Tests and Quality Gates

Add or update automated tests for:

- Connection compatibility matrix.
- Many-to-many graph persistence.
- Multiple model connections on one Agent.
- One Model connected to multiple Agents.
- Independent per-edge settings.
- Primary/fallback routing.
- Capability validation.
- Tool permission enforcement.
- Approval enforcement.
- Retry/timeout/iteration limits.
- Legacy workflow migration.
- Import/export round trip.
- Secret redaction.
- Concurrent execution safety.

Run the checks supported by the repository:
- Android compilation and relevant unit tests.
- Backend type-check/build.
- Backend unit/integration tests.
- Schema/migration validation.
- Lint/static checks where configured.

Do not claim a check passed unless it was actually run and its result was observed. If a check is blocked by missing dependencies, network, credentials, or unavailable emulator infrastructure, report it as **BLOCKED / NOT VERIFIED**, with the exact reason.

## 12. Implementation Constraints

- This is one unified implementation phase. Do not stop after writing a plan or producing mock UI.
- Inspect before editing; then implement end-to-end across the existing project.
- Do not rewrite unrelated screens or change the app's established navigation.
- Do not remove existing node features.
- Do not create fake provider integrations or placeholder execution paths that appear successful.
- Do not hardcode an arbitrary maximum number of model/Agent connections.
- Do not assume every model supports every capability.
- Do not expose credentials.
- Do not introduce unbounded Agent loops or uncontrolled parallel execution.
- Keep code modular, typed, documented, and consistent with the repository.
- Add migrations and tests for every changed contract.
- If a requested behavior conflicts with the current architecture, implement the safest compatible design and document the limitation rather than silently omitting it.

## 13. Definition of Done

The implementation is complete only when all applicable items below are satisfied:

1. An AI Agent can connect to multiple compatible AI Model nodes.
2. An AI Model can connect to multiple compatible AI Agent nodes.
3. No arbitrary hardcoded application-level connection count exists.
4. Multiple tools/MCP tools and supported memory connections can be attached to an Agent.
5. Connection types and port compatibility are enforced.
6. Connection-specific settings are independent and persistent.
7. Primary and fallback model routing execute correctly.
8. Capability checks prevent incompatible model usage.
9. Tool permissions and human approval gates cannot be bypassed.
10. The workflow editor supports adding, editing, reconnecting, and removing individual connections.
11. Inspector Setup / Options / Test / Results / Help sections work.
12. Execution results and errors are visible and secrets are redacted.
13. Existing workflows remain compatible or are migrated safely.
14. Automated tests cover the new behavior.
15. Build/test status is reported honestly.

## 14. Final Deliverables

When finished, provide:

- Updated LWflow source project.
- Database/schema migrations, if required.
- Updated Android and backend APIs/contracts.
- Updated AI Agent and AI Model node schemas and execution logic.
- Automated tests.
- A detailed Markdown implementation report at:

  `docs/execution/AI_AGENT_MODEL_MULTI_CONNECTION_IMPLEMENTATION_REPORT.md`

The report must include:
- Summary of implementation.
- Exact files created/modified.
- Connection architecture and data model.
- UI changes.
- Runtime behavior.
- Security and approval behavior.
- Migration/backward compatibility details.
- Tests actually executed and their results.
- Blocked/not-verified checks and reasons.
- Known limitations that remain.

If the environment supports creating a downloadable project archive, package the updated project. Do not claim the project is fully verified or production-ready unless all required checks have actually passed.

**Now inspect the existing LWflow repository and implement this complete specification as one unified implementation phase.**
