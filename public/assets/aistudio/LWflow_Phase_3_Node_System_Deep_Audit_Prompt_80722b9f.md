# LWflow — Phase 3: Node System Deep Audit

## Role
Act as a senior Android engineer, workflow automation architect, node-runtime engineer, and QA auditor. Phase 1 (Project Foundation Audit) and Phase 2 (Complete UI Audit) are approved. Perform **Phase 3 only: Node System Deep Audit**.

## 1. Mission
Inspect the actual LWflow project and produce an evidence-based audit of the complete node system: registry, definitions, configuration UI, inputs/outputs, connections, validation, execution integration, AI Agent nodes, credentials, MCP support, approvals, persistence, and tests.

This is a **READ-ONLY AUDIT**.

## 2. Strict rules
1. Do not modify, create, delete, rename, move, or reformat any source, resource, configuration, build, or test file.
2. Do not implement fixes, refactor code, add dependencies, or change project configuration.
3. Do not execute workflows or nodes against real external services.
4. Never expose, copy, print, or log secrets, API keys, tokens, passwords, or private connection data.
5. Do not assume planned features exist. Inspect the actual source.
6. A visible button or node card is not proof of a working feature.
7. Trace implementation across UI, state holders, domain models, repositories, persistence, and execution interfaces where available.
8. Separate source-confirmed behavior from runtime behavior. Mark unsupported claims **NOT VERIFIED**.
9. Preserve existing LWflow product decisions. Do not propose unrelated redesigns.
10. Do not start Phase 4 or perform remediation.
11. Stop after the report and wait for explicit user review and approval.

## 3. Project discovery and traceability
Identify actual source locations for:
- Node registry/catalog, node IDs, definitions, metadata, and schemas.
- Configuration models, screens, dialogs, and sheets.
- Input/output ports, connection/edge models, and compatibility validation.
- Workflow graph model, serialization, persistence, and migration.
- Execution interfaces, handlers, workers, and result/error state.
- AI Agent and model-selection components.
- Credential/secret-storage abstractions.
- MCP server/client abstractions.
- Relevant tests and fixtures.

Use only paths and symbols found in the project. Do not assume filenames or architecture.

Create a traceability map:
`Node Catalog → Node Definition → Configuration UI → Saved Configuration → Graph/Connection Model → Validation → Execution Handler → Result/Error State`

Record missing links.

## 4. Node inventory and registry
Create a complete inventory of every node type found. For each, record:
- Display name and stable type ID/key.
- Category.
- Definition/schema path.
- Configuration UI path.
- Runtime handler path, if any.
- Input/output ports and types.
- Required configuration fields.
- Credential requirements, if any.
- Evidence of execution support.
- Status.

Check duplicate/conflicting IDs, duplicate registrations, missing IDs, UI-only nodes, nodes without configuration UI, configurable nodes without handlers, orphaned handlers, inconsistent metadata, deprecated definitions, and demo/sample nodes.

Derive node counts from inspected source and explain the counting method. Never invent totals.

## 5. Category coverage
Inspect all categories actually present. Assess relevant coverage for:
- Triggers, schedules, manual starts, webhooks.
- App/service integrations and HTTP/API requests.
- Data transformation, mapping, conditions, branching, loops, merge.
- Files/storage, notifications/messaging, databases.
- Browser/Chrome automation and terminal/command execution.
- AI model calls, AI Agent/tool-using agents.
- Human approval and utility/helper nodes.

These are audit areas, not assumptions that every category exists. Mark absent capabilities MISSING only when supported by current product scope; otherwise explain the observation.

## 6. Node configuration UI
Compare each applicable node configuration screen with the established LWflow convention:
- Setup
- Options
- Test
- Results
- Help

Inspect field labels/types, defaults, required/optional validation, dynamic fields, advanced options, credentials, model selectors, test behavior, result/help content, Delete/Reset/Apply actions, unsaved-change handling, and persistence.

Check the established icon-only AI Enhance control where applicable. Verify that controls are wired to real actions rather than decorative or placeholder. Do not force irrelevant tabs onto node types; explain exceptions.

## 7. Graph, ports, and connections
Inspect:
- Node creation, insertion, placement, selection, movement, duplication, deletion.
- Input/output port definitions and type compatibility.
- Edge creation/deletion, direction, multiple connections, branching, merge, loops, cycle detection.
- Required inputs, disconnected/invalid nodes, dangling edges, duplicate edges, missing endpoints, deleted-node references.
- Stable node/edge identity.
- Graph serialization/deserialization and save/load fidelity.
- Undo/redo, auto-layout, canvas/structured views if present.
- State restoration and unsaved-change warnings.

Do not run real workflows.

## 8. Input/output and data mapping
Inspect schemas, primitive/structured types, nullability, defaults, expressions, variable references, upstream outputs, nested mapping, arrays/objects, conversions, invalid/missing data, secret propagation/masking, and consistency between declared outputs and runtime results.

Determine whether invalid mappings are rejected or clearly reported. Never include private data or secret values in the report.

## 9. Execution contract
Trace the node execution contract without triggering real external operations:
- Input construction, output structure, execution context/run IDs.
- Dependency ordering, sequential/parallel execution, branch selection.
- Retry limits, timeouts, cancellation, error classification/propagation.
- Partial failures, idempotency/duplicate execution protection.
- Status transitions, logs/results retention, test/dry-run mode.
- UI actions connected to actual execution paths or placeholders.

Separate UI, domain/client, backend/runtime, and end-to-end verification. Unit/UI tests do not prove real external execution.

## 10. AI Agent nodes
Inspect registration, instructions, provider/model selection, custom models, credential references, capability awareness, tool selection/schemas/routing, input/output mapping, iteration limits, timeouts, cancellation, memory, multi-agent coordination, human approval, auto-approval scope, structured outputs, malformed/truncated model output handling, and validation of AI-generated node configs against the actual registry/schema.

Do not make live model calls. A model selector does not prove a model is connected or callable.

## 11. Providers, credentials, and custom models
Inspect provider selection, saved connections, API-key masking, secret storage, encryption evidence, logs/state/export leakage, credential references vs raw secrets in workflow JSON, custom provider/base URL/API format, provider-specific adapters, model discovery vs generation verification, connection tests, invalid/expired/revoked credential states, reconnect, and rotation.

Never reveal credential values. Do not claim secure encryption without inspecting implementation and platform assumptions.

## 12. MCP server and tool integration
If present, inspect server registration/configuration, transport, authentication, connection lifecycle, tool discovery/metadata, schema parsing/validation, AI Agent tool selection/invocation, permissions/approval, timeout/cancellation/disconnection, trust and consent, and error recovery.

If MCP is only a placeholder or planned model, report that accurately. Do not connect to servers or invoke tools.

## 13. Human approval and safety
Inspect approval nodes/gates, per-node and workflow-level approvals, auto-approval scope, pause/resume, approver identity/audit trail, timeout/rejection, sensitive action classification, bypass paths, and persistence across restart. Do not approve or execute real actions.

## 14. Persistence and compatibility
Inspect node config and graph persistence, schema versions, serialization formats, deserialization validation, unknown/removed node handling, defaults for old configs, migrations, stable IDs, save/load data-loss risks, and import/export. Do not modify user workflows or stored data.

## 15. Tests
Inspect tests for registry, schemas, serialization, configuration UI, port compatibility, graph validation, mappings, execution contracts, AI Agent, credentials, MCP, approvals, errors/retries/timeouts.

For each test group report file path, actual behavior covered, test type (unit/UI/integration/E2E), mocks/fakes, and untested behavior. Safe local tests may be run only if they cannot access real services or mutate user data. Record exact commands and actual output. Never claim tests passed unless run and inspected.

## 16. Status classification
Assign exactly one primary status to each node type and major subsystem:
- **IMPLEMENTED** — source evidence supports expected implementation.
- **PARTIAL** — some parts exist, but required behavior/integration is incomplete.
- **PLACEHOLDER** — mock UI, hardcoded sample data, empty handler, or nonfunctional stub.
- **MISSING** — expected capability is absent from inspected project.
- **NOT VERIFIED** — evidence is insufficient to determine implementation/runtime behavior.

A node appearing in the picker is not enough to classify it IMPLEMENTED.

## 17. Severity and evidence
Every finding must include:
- Finding ID: NODE-001, NODE-002, etc.
- Subsystem/node type, status, severity.
- Exact source path(s) and class/function/composable/schema name.
- Evidence.
- User/workflow impact.
- Recommended correction (description only).
- Verification needed to close it.

Severity:
- **CRITICAL** — data loss, unsafe execution, severe graph corruption, secret exposure, or system-wide node failure.
- **HIGH** — core node creation/configuration/connection/execution path is broken or misleading.
- **MEDIUM** — incomplete capability, validation gap, or significant usability/reliability issue.
- **LOW** — minor consistency, wording, or polish issue.
- **INFO** — observation without a confirmed defect.

Do not invent paths, line numbers, tests, or runtime evidence.

## 18. Required final report
Produce:

# LWflow Phase 3 — Node System Deep Audit Report

### A. Executive Summary
Overall result, scope, strengths, risks, and unverified areas.

### B. Node System Architecture Map
Actual source trace from registry through config, graph, validation, execution, and results.

### C. Complete Node Inventory
Table: node name, stable type ID, category, definition path, configuration UI path, runtime handler path, input/output summary, status.

### D. Registry and Schema Findings
Duplicate/missing IDs, schema inconsistencies, UI/runtime mismatches, orphaned definitions.

### E. Node Configuration UI Findings
Setup/Options/Test/Results/Help coverage, validation/persistence, credential/model selectors, placeholder controls.

### F. Graph and Connection Findings
Ports, compatibility, graph editing, branching/loops/merge, save/load, validation, invalid graph risks.

### G. Input/Output and Mapping Findings
Types, mappings, expressions, invalid/missing data, secret masking.

### H. Execution Contract Findings
Runtime architecture, states, errors/retries/timeouts/cancellation, verification limits.

### I. AI Agent, Provider, Credential, and MCP Findings
Report each subsystem separately with accurate statuses.

### J. Human Approval and Safety Findings
Approval gates, auto-approval scope, bypass risks, auditability.

### K. Test Coverage and Verification
Tests inspected/run, exact commands/results, mocks vs real coverage, runtime limitations.

### L. Prioritized Findings Register
Table: ID, finding, severity, status, exact file path, evidence, impact, recommended correction.

### M. Missing / Partial / Placeholder / Not Verified Inventory
Separate evidence-based lists.

### N. Recommended Remediation Plan
Critical, High, Medium, Low; dependencies and verification steps. Do not implement.

### O. Phase 3 Completion Decision
Choose exactly one:
- **PHASE 3 AUDIT COMPLETE — READY FOR USER REVIEW**
- **PHASE 3 AUDIT INCOMPLETE — MORE INSPECTION REQUIRED**
- **PHASE 3 BLOCKED — ACCESS OR PROJECT ISSUES PREVENT A RELIABLE AUDIT**

Explain the evidence behind the decision.

### P. Approval Gate
End with this exact statement:

“Phase 3 Node System Deep Audit is finished in read-only mode. No source files were altered. Awaiting the user's review and explicit approval before starting Phase 4: Workflow Audit or performing any remediation.”

## 19. Final restrictions
- Do not start Phase 4.
- Do not modify source files or fix findings.
- Do not generate replacement code.
- Do not execute workflows against real services.
- Do not connect to MCP servers or external providers.
- Do not expose secrets or private user data.
- Do not claim runtime behavior is verified without runtime evidence.
- Do not hide missing/incomplete functionality.
- If the project is too large to audit completely, transparently list inspected and uninspected areas.

**Start Phase 3 only. Inspect the real project and produce the report.**
