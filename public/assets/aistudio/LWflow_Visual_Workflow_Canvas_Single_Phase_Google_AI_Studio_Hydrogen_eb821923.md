# LWflow — Visual Workflow Canvas + Build with AI
## Single-Phase End-to-End Implementation Prompt
### Google AI Studio | Selected model label: Hydrogen

## ROLE
Act as a principal software architect and senior Android, backend, workflow-engine, and AI-integration engineering team. You are modifying the **existing LWflow repository**, not creating a replacement application.

This is an implementation task. Inspect the repository, understand its architecture, and implement the complete specification below in **ONE unified implementation phase**. Do not stop after an audit, plan, mockup, or placeholder UI. Do not ask the user to repeat requirements in this prompt. Make safe, backward-compatible engineering decisions where needed.

The selected Google AI Studio model may be labelled **Hydrogen**. Treat this as the user's selected model label; do not invent undocumented model APIs or capabilities. Use the model/runtime actually available in the environment.

---

## 1. PRODUCT GOAL
Build a professional n8n-inspired visual workflow editor for LWflow, using LWflow's own premium dark glassmorphism design and branding. Users must be able to create, connect, configure, save, execute, test, debug, import/export, and AI-generate real editable workflows.

The result must be a functional workflow canvas, not a static diagram.

## 2. NON-NEGOTIABLE RULES
- Work on the supplied existing LWflow source repository.
- Audit before editing, then continue implementation without waiting for another approval.
- Preserve existing working features, navigation, data, and architecture.
- Do not redesign unrelated screens or add unapproved top-level tabs.
- Do not reintroduce removed Settings navigation or duplicate MCP management screens.
- Reuse existing node registry, workflow models, repositories, backend APIs, execution engine, provider adapters, and configuration framework.
- Do not create duplicate node types, registries, or workflow engines.
- Do not use fake buttons, mock execution, hardcoded success results, or UI-only placeholders presented as functional.
- Do not hardcode an arbitrary small maximum number of nodes, edges, AI Model connections, or Agent connections.
- “Unlimited connections” means no arbitrary application-level fixed count; infrastructure, provider quotas, concurrency, and safety limits still apply.
- Protect credentials. Never expose raw API keys in workflow JSON, logs, exports, AI prompts, or UI summaries.
- Do not silently delete or overwrite existing workflows.
- Do not claim builds/tests passed unless actually executed and observed.
- Do not leave TODO-only implementations for core requirements.
- If verification is blocked, report the exact blocker and mark it BLOCKED / NOT VERIFIED.

## 3. REPOSITORY AUDIT
Inspect the full repository, including:
### Android
Modules/build files, navigation, workflow list/editor, current canvas, node/edge models, ports, node registry, inspector, state management, repositories, persistence, import/export, design system, and tests.

### Backend
API modules, workflow CRUD, node SDK/registry, graph schema, execution engine/workers, database schema/migrations, AI provider registry/adapters, MCP client/tool discovery, credential storage, logs/results, and tests.

Identify reusable components and compatibility risks. Add a short audit checklist to the report, then implement the feature in this same task. Do not stop at the audit.

## 4. WORKFLOW CANVAS
Implement an interactive, large graph canvas with:
- Smooth pan in all directions.
- Pinch-to-zoom and zoom controls.
- Zoom around focal point where supported.
- Fit workflow to screen, center canvas, reset zoom.
- Subtle grid and optional snap-to-grid.
- Multi-select and selection rectangle.
- Drag/move nodes.
- Drag nodes from the library onto the canvas.
- Touch-friendly connection handles and context actions for Android.
- Copy, paste, duplicate, delete, undo, redo.
- Group/ungroup where supported.
- Auto-arrange/tidy layout.
- Mini-map showing graph and current viewport, with navigation.
- Stable node positions and identities after save/reopen.
- Responsive performance for large workflows; avoid unnecessary whole-canvas recomposition.

Canvas controls must work, not be decorative. Provide accessible touch targets and avoid relying on mouse hover.

## 5. NODE LIBRARY
Use the actual existing LWflow node registry:
- Search by node name, category, and description.
- Browse registered categories.
- Recently used/favorites if supported.
- Show node description and input/output information.
- Add node to canvas.
- Add-and-connect from an existing node where supported.
- Clearly label unavailable or planned nodes.
- Never display invented nodes as executable.

Reuse existing categories where available, such as Triggers, App Actions, AI & Models, AI Agents, Logic & Conditions, Data Transformation, API & HTTP, Database, File & Document Processing, Browser Automation, Communication, Workflow Control, Human Approval, AI Agent Tools, Memory & Knowledge, Search & Web Research, Monitoring & Logging, and Custom Integrations. Do not duplicate the category taxonomy.

## 6. GRAPH AND CONNECTION SYSTEM
Implement typed, persistent graph connections. Reuse existing types or introduce compatible equivalents:
`MAIN`, `TRIGGER`, `AI_MODEL`, `AI_AGENT`, `AI_TOOL`, `MCP_TOOL`, `MEMORY`, `INPUT`, `OUTPUT`.

Support:
- Drag output port to compatible input port.
- Multiple outgoing/incoming edges where node/port schema permits.
- Branching and parallel paths where supported by the engine.
- Reconnect and delete one edge independently.
- Clear invalid-connection feedback.
- Edge selection and direction.
- Stable edge IDs and persistence.
- No invalid type combinations.

Each edge should store equivalents of:
`id`, `workflowId`, `sourceNodeId`, `sourcePortId`, `targetNodeId`, `targetPortId`, `connectionType`, `displayOrder`, `enabled`, `settings`, `createdAt`, `updatedAt`.

Validate endpoints, ports, type compatibility, duplicates, cycles, disabled edges, and node deletion. Reject unsupported cycles; support loops only through explicit bounded loop semantics. Never silently discard invalid edges on load.

## 7. AI AGENT NODE — MULTIPLE MODEL AND TOOL CONNECTIONS
An AI Agent must support multiple compatible connections with no arbitrary application-level fixed count:
- Multiple AI Model nodes connected to one Agent.
- Primary model selection.
- Ordered fallback models.
- Per-model role, enable/disable, priority, and edge-specific settings.
- Manual model selection and optional explicitly enabled automatic routing.
- Capability validation before execution.
- Show provider, model, role, and connection status.
- Multiple built-in tools, app tools, MCP tools, workflow tools, and custom tools when actually registered.
- Multiple supported memory connections.

Tool connection configuration:
- Enabled/disabled.
- Description and input schema.
- Permission scope.
- Timeout.
- Approval requirement.
- Availability status.

Agent configuration:
- System instructions.
- Input mapping.
- Model routing/fallback policy.
- Maximum iterations and tool calls.
- Overall and per-tool timeout.
- Retry policy.
- Structured output when supported.
- Stop/error conditions.
- Human approval settings.

The Agent may invoke only connected, enabled, permitted, available tools with valid schemas. Memory must be isolated by user/workspace/tenant and respect read/write permissions.

## 8. AI MODEL NODE — MULTIPLE AGENT CONNECTIONS
An AI Model node must be reusable by multiple compatible AI Agents and consumers:
- One Model connected to multiple Agents.
- One Agent connected to multiple Models.
- No arbitrary hardcoded application-level connection count.
- Stable independent edge IDs.
- Per-consumer overrides without mutating shared model configuration.
- Safe concurrent use.

Use LWflow's central AI provider registry/adapters. Support provider, model, secure credential reference, custom compatible endpoint where supported, connection test, capability metadata, and provider-specific validated settings.

Expose only supported parameters, such as temperature, max output tokens, top-P/top-K, frequency/presence penalties, stop sequences, seed, streaming, and structured output. Hide or disable unsupported options. Do not invent provider/model availability.

Never store raw API keys in workflow data, logs, exports, node summaries, or model prompts. Use secure credential references.

Model capability metadata may include chat/text, reasoning, vision, embeddings, structured output, tool calling, and streaming. Validate actual capabilities; labels are not guarantees.

## 9. NODE INSPECTOR
Preserve the established inspector tabs:
1. Setup
2. Options
3. Test
4. Results
5. Help

Use one consistent inspector framework with node-specific schemas. Common settings where relevant: node name, enable/disable, timeout, retry/backoff, continue-on-error, error behavior, notes, advanced settings.

AI Agent sections:
- Agent Instructions
- Connected Models
- Primary/Fallback Models
- Model Routing
- Connected Tools
- MCP Tools
- Memory
- Execution Limits
- Permissions & Approvals
- Advanced Options

AI Model sections:
- Provider
- Credentials
- Model
- Capabilities
- Model Parameters
- Connected Agents/Consumers
- Connection Overrides
- Test Connection
- Advanced Options

Users must view, add, reorder, configure, enable/disable, and disconnect an individual edge without deleting the connected node. Opening a connected node's inspector must work. All changes must update graph state and persist.

## 10. BUILD WITH AI — REAL WORKFLOW AUTHORING
Implement Build with AI as a real workflow generator integrated with the canvas:
1. Understand the user's natural-language automation request.
2. Identify triggers, actions, data, conditions, branches, and integrations.
3. Query the actual LWflow node registry and schemas.
4. Select only registered and available node types.
5. Generate a structured LWflow graph.
6. Configure node fields using actual schemas.
7. Create valid typed connections.
8. Validate the graph before applying.
9. Display actual editable nodes and edges on the canvas.
10. Explain missing credentials, unavailable integrations, and required user actions.
11. Allow follow-up instructions to refine the workflow.

Support:
- Create a new workflow from a prompt.
- Modify the currently open workflow.
- Add/remove/reconfigure nodes.
- Add/remove/reconnect edges.
- Add conditions and branches.
- Explain workflow.
- Suggest optimization.
- Diagnose execution errors and suggest fixes.

When modifying an existing workflow, preserve unrelated nodes, settings, and connections. Provide direct-build mode for simple tasks and plan/preview/approve mode for complex or destructive changes. Show a diff for broad changes. Never overwrite user work without confirmation.

The generator must return a structured workflow representation matching LWflow's real schema. It must not merely produce prose, a diagram, or arbitrary JSON text. Validate node types, fields, ports, edges, and expressions against the registry. If a node/integration is unavailable, explain it; do not fabricate it.

AI-generated workflows start as drafts. Never auto-activate or run a generated workflow without the required user action. Never invent credentials or bypass permissions.

## 11. EXECUTION, RESULTS, AND DEBUGGING
Connect canvas to the real workflow execution engine:
- Save.
- Test workflow.
- Execute workflow.
- Activate/deactivate where supported.
- Stop/cancel execution.
- Execution history.
- Live or refreshed execution status using existing infrastructure.

Node states:
Idle, Waiting, Running, Success, Failed, Skipped, Disabled, Approval Required, Cancelled.

Allow inspection of node input/output, start/end time, duration, errors, retry count, selected model/provider, tool invocation metadata, and approval decisions. Redact secrets.

Debugging should identify failed nodes, show field-level errors, inspect data, retry eligible failures, re-run a node only if engine semantics safely support it, and use Build with AI to explain/fix errors. Applying fixes must preserve user control.

Never report success if a node was skipped or an external action did not actually execute.

## 12. EDITING HISTORY
Implement real undo/redo for node/edge add, remove, move, reconnect, and supported configuration changes. Group/debounce text edits to avoid noisy history. Copy/paste must generate safe new IDs. Duplicate must not duplicate credentials or secret values. Define predictable edge duplication behavior. Group/ungroup must preserve graph integrity.

## 13. SAVE, AUTOSAVE, IMPORT, EXPORT
Implement reliable save/autosave, dirty-state tracking, visible save status, conflict handling, workflow duplication, import/export, graph validation on import, schema versioning, and migrations.

A saved workflow must reopen with the same nodes, edges, positions, configuration, and supported editor state. Preserve unknown fields when safe. Never export raw secrets; export credential references or mark credentials as needing reconnection.

## 14. ANDROID RESPONSIVE UX
Primary target is Android phone and tablet:
- Pinch-to-zoom.
- Pan with a clear touch interaction convention.
- Tap to select node.
- Tap selected node to open inspector.
- Drag to move.
- Touch-friendly ports.
- Long-press/context actions where appropriate.
- Scrollable node library and inspector.
- Responsive bottom sheets/panels.
- Correct keyboard/focus behavior.
- Back navigation protects unsaved changes.
- Accessible labels and touch targets.

Phone layout should be canvas-first with compact sheets/overlays. Tablet/large screens may show canvas with node library and inspector panels. Keep the canvas usable on narrow screens.

## 15. LWflow VISUAL DESIGN
Use LWflow's premium dark glassmorphism identity:
- Deep navy/charcoal surfaces.
- Restrained purple/blue accent glow.
- Subtle translucent cards.
- High contrast and readable typography.
- Consistent node cards and ports.
- Clear connection lines.
- Refined shadows and elevation.
- Subtle 3D/neon icon treatment only where it improves clarity.
- Consistent spacing, radii, and component sizes.

Do not overuse blur, glow, or gradients. Canvas readability and graph clarity take priority. Do not copy n8n logos, brand assets, or exact artwork. Do not add an unapproved top tab bar.

## 16. BACKEND AND DATA ARCHITECTURE
Reuse the existing architecture. If the repository uses the previously selected NestJS/TypeScript modular backend, PostgreSQL, Redis/BullMQ workers, and isolated execution services, preserve that direction.

Implement/adapt:
- Workflow graph CRUD.
- Node registry/schema APIs.
- Connection validation.
- Workflow validation.
- Execution start/status/cancel.
- Execution event updates.
- Node results/logs.
- Build with AI create/modify service.
- Provider adapter integration.
- MCP authorization/discovery/invocation.
- Credential reference resolution.
- Workflow versioning and migrations.

Do not execute arbitrary code in Android. Custom code, if supported, must run in a properly isolated, permission-controlled backend runtime.

## 17. MODEL ROUTING AND RELIABILITY
At Agent execution:
1. Load Agent and enabled model edges.
2. Resolve selected model/role.
3. Validate model capability and availability.
4. Resolve credentials securely.
5. Apply edge overrides without mutating shared configuration.
6. Invoke provider adapter.
7. Retry/fallback only for eligible failures and only when configured.
8. Enforce attempt, time, rate, and resource budgets.
9. Record safe routing metadata.

Support primary model, ordered fallback list, per-model timeout, maximum fallback attempts, retryable/non-retryable error classification, and explicitly enabled automatic routing. Never silently switch models if fallback is disabled.

## 18. SECURITY AND PERMISSIONS
Enforce user/workspace/tenant isolation, secure credential references, secret redaction, node/tool permissions, MCP allow/deny controls, human approvals for sensitive actions, audit logs, timeouts, cancellation, rate/concurrency limits, Agent iteration/tool-call limits, and input/output validation.

An AI model must never bypass a required approval gate.

## 19. BACKWARD COMPATIBILITY
Preserve existing workflows and node settings. Migrate legacy single-model Agent references into the new connection collection safely. Add schema versioning and database migrations if needed. Keep older workflow data readable where practical. Do not discard unknown configuration fields or delete legacy fields until compatibility is verified. Validate migration results.

## 20. REQUIRED TESTS
Add/update automated tests for:
- Graph add/move/delete and edge add/reconnect/delete.
- Port compatibility and invalid graphs.
- Branching and supported loops.
- Undo/redo, duplicate, copy/paste.
- Save/reopen and import/export round trips.
- Large graph performance.
- One Agent with multiple Models.
- One Model shared by multiple Agents.
- Independent edge settings and concurrent execution.
- Primary/fallback routing and capability mismatch.
- Tool/MCP permissions and approval enforcement.
- Iteration, timeout, retry, and cancellation limits.
- Secret redaction.
- Build with AI generation and modification.
- Registry-only node generation.
- Preservation of unrelated workflow sections.
- Draft/approval behavior.

Run available Android compilation/unit tests, backend type-check/build, backend tests, migrations, lint/static checks, and UI tests where configured. Record exact commands and observed outcomes. Mark blocked checks **BLOCKED / NOT VERIFIED** with exact reasons. Never fabricate test output.

## 21. IMPLEMENTATION REPORT
Create:
`docs/execution/LWFLOW_VISUAL_WORKFLOW_CANVAS_SINGLE_PHASE_IMPLEMENTATION_REPORT.md`

Include:
- Audit summary.
- Existing architecture reused.
- Exact files created/modified.
- Canvas and node library changes.
- Graph/connection model.
- AI Agent multi-model and AI Model multi-Agent behavior.
- Build with AI implementation.
- Inspector, execution, and debugging changes.
- Backend/API/database changes.
- Persistence/migration behavior.
- Security/approval behavior.
- Tests actually run and results.
- Blocked/not-verified checks and reasons.
- Remaining limitations and manual setup requirements.

## 22. DEFINITION OF DONE
The unified implementation is complete only when:
1. The real canvas is interactive, not a mockup.
2. Users can add, move, select, connect, reconnect, and delete nodes/edges.
3. Pan, zoom, fit view, mini-map, and Android touch gestures work.
4. Node library search and category browsing work from the real registry.
5. Inspector tabs and node-specific configuration work.
6. Save/reopen preserves the complete graph.
7. Undo/redo, duplicate, copy/paste work.
8. Graph validation uses the real node registry.
9. AI Agent supports multiple AI Model connections.
10. AI Model supports multiple compatible Agent connections.
11. No arbitrary hardcoded small connection count exists.
12. Tools/MCP/memory are permission-controlled.
13. Primary/fallback routing works.
14. Build with AI creates and modifies actual editable LWflow graphs.
15. Generated workflows are validated and remain drafts until user approval/activation.
16. Execution status, results, and errors are visible.
17. Secrets remain protected.
18. Existing workflows remain compatible or are safely migrated.
19. Tests are added and run where the environment permits.
20. The report accurately distinguishes implemented, blocked, and unverified items.

## 23. FINAL EXECUTION ORDER
Perform all of the following in this one task, without pausing for another approval checkpoint:
1. Inspect the existing LWflow repository.
2. Map current canvas, graph models, node registry, inspector, persistence, backend, and execution architecture.
3. Identify reusable code and compatibility risks.
4. Implement the complete interactive canvas and graph system.
5. Implement multi-connection AI Agent and AI Model behavior.
6. Implement node library, inspector, execution, debugging, and persistence.
7. Implement Build with AI against the actual node registry and graph schema.
8. Implement security, approvals, migrations, and backward compatibility.
9. Add and run relevant tests/build checks.
10. Fix issues found where possible.
11. Create the implementation report.
12. Package the updated project as a downloadable archive if supported.

**Do not stop after writing a plan. Do not ask the user to send another prompt to continue. Complete the implementation in this one task to the maximum extent supported by the supplied repository and environment.**

At completion, provide a concise summary, updated project archive if created, report location, and a truthful verification table. Clearly state all blocked/unverified checks. Do not claim production readiness without evidence.
