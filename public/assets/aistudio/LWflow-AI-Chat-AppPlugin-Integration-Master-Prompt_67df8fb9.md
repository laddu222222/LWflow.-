# LWflow AI Chat + App Plugin Integration --- Master Prompt

**Target:** Antigravity\
**Project:** Existing LWflow Android application and connected backend\
**Goal:** Let users request automation in AI Chat and have LWflow
discover, prepare, approve, and execute real App Plugin actions through
the existing Workflow Engine.

## 1. Mission

Act as a senior Android/Kotlin engineer, AI orchestration architect,
backend engineer, workflow automation engineer, security engineer, and
QA engineer.

Implement real end-to-end integration between **AI Chat**, **App
Plugin**, and **Workflow Engine** in the existing LWflow project. This
is not a mockup or documentation-only task.

A user should be able to describe a task in natural language. LWflow
should identify the required plugins/actions, check their readiness,
help the user install or connect plugins, generate an editable workflow,
request approval when necessary, execute through the real Workflow
Engine, and show truthful progress/results in AI Chat.

## 2. Audit the existing project first

Inspect and map the actual: - AI Chat screen, composer, message models,
chat history, and navigation. - AI model/provider connection
architecture. - App Plugin registry, stable plugin/provider IDs,
installation and connection states. - OAuth, API-key, custom
endpoint/model, credential storage. - Plugin action/trigger definitions,
schemas, and execution handlers. - Workflow graph, node registry,
validator, execution engine, approval gates. - Backend APIs,
authentication, database, workers/queues, logs, and API contracts. -
Existing tests and persistence.

Reuse the existing source of truth. Do not create duplicate plugin
registries, action catalogs, chat histories, or workflow engines.
Produce a concise audit summary, then continue implementation; do not
stop at the audit unless a real blocker exists.

## 3. Correct architecture and responsibilities

**AI Chat = AI Orchestrator** - Understand the user's intent and
constraints. - Identify required plugin capabilities. - Discover valid
registered actions. - Ask focused clarification questions only when
essential inputs are missing. - Propose a workflow in understandable
language. - Request approval where required. - Start execution through
the workflow service. - Present progress, results, and errors.

**App Plugin** - Own plugin catalog and stable identities. - Own
installation and account-connection state. - Expose supported actions,
triggers, input/output schemas, and permission requirements. - Provide
trusted execution adapters. - Report real operation outcomes.

**Workflow Engine** - Validate and store editable workflow graphs. -
Execute registered actions. - Manage run state, retries, timeouts,
cancellation, approvals, and logs.

**Backend** - Authenticate and authorize users. - Validate plugin/action
references and arguments. - Protect credentials. - Coordinate execution
and persist state/results.

The AI model must never call arbitrary plugin endpoints directly. Model
output is only a proposal. The backend must validate every plugin ID,
action ID, input, permission, and workflow edge against trusted registry
definitions before execution.

## 4. Expected user journey

Example request:

> "Find invoice emails in Gmail and save their attachments to Google
> Drive."

Expected behavior:

1.  Receive the request in the existing AI Chat.
2.  Understand the intended outcome and required steps.
3.  Discover real Gmail and Google Drive capabilities from the plugin
    registry.
4.  Check installation, connection, permissions, and action availability
    for the current user.
5.  If a plugin is missing, show an in-chat plugin card with
    **Install**.
6.  If installed but not connected, show **Connect Account** and launch
    the real provider flow.
7.  If permissions are insufficient, explain the exact permission and
    request only what is needed.
8.  Resume the pending task after setup and re-check readiness.
9.  Generate a workflow using real registered action IDs and schemas.
10. Validate the graph and required inputs.
11. Show the workflow proposal and its effects.
12. Obtain approval for sensitive/external side effects.
13. Save the real editable workflow in Workflows.
14. Execute through the existing Workflow Engine.
15. Show actual progress, outputs, and failures in AI Chat.

This is an example only. Do not hardcode Gmail/Drive. The same system
must work with every supported plugin in the registry.

## 5. Plugin readiness states

Handle these states accurately:

-   **Not installed:** explain why needed; offer Install; use the real
    install flow.
-   **Installed, not connected:** offer Connect Account; use the real
    OAuth/API/custom connection method supported by that plugin.
-   **Connected, missing permission:** explain and request only the
    required additional permission.
-   **Connected and ready:** expose supported actions to the workflow
    planner.
-   **Expired/revoked:** pause the task, offer Reconnect, then re-check.
-   **Unsupported capability:** say it is not supported; never invent an
    action.
-   **Provider unavailable:** show a real temporary error and retry
    option.

Keep pending task state so the user can finish installation/connection
and return to the original task without starting over. Prevent endless
setup loops.

## 6. AI Chat UI

Preserve the existing LWflow AI Chat visual design and composer
decisions. Do not redesign unrelated screens.

Show compact in-chat cards when relevant:

### Plugin required

-   Real plugin icon and name.
-   Short reason it is needed.
-   Install action.

### Account connection required

-   Plugin name and actual status.
-   Connect Account action.

### Permission required

-   Exact permission and plain-language reason.
-   Allow / Cancel.

### Workflow proposal

-   Workflow name and goal.
-   Ordered steps with plugin/action names.
-   Required inputs and important side effects.
-   Approve / Edit Workflow / Cancel, as supported.

### Execution progress

-   Current step and real run status.
-   Completed/running/waiting/failed steps.
-   View Workflow and Cancel where supported.

### Execution result

-   Accurate success, partial-success, or failure state.
-   Actual outputs returned by the action handlers.
-   Retry or open workflow options where safe.

Do not fabricate logos, account names, results, or progress. Keep all
messages and task events in the existing AI Chat history. Persist and
restore chat and workflow run state after app restart. Link the
originating chat task, workflow ID, and run ID using the existing data
model or a safe extension.

## 7. Workflow generation and validation

Generate workflows only from trusted registered actions.

Planning sequence: 1. Parse the user's goal. 2. Discover required
capabilities. 3. Resolve compatible plugin actions and schemas. 4. Map
typed outputs to later inputs. 5. Detect missing required inputs and ask
the user. 6. Build the workflow graph. 7. Validate node types, schemas,
edges, permissions, and execution constraints. 8. Show a readable
proposal. 9. Save an editable workflow. 10. Execute only after required
approvals.

Rules: - Preserve plugin IDs, action IDs, schemas, and workflow
references. - Validate all graph edges and data types. - Detect missing
credentials/permissions before execution. - Do not invent nodes or
unsupported actions. - Do not silently overwrite existing workflows. -
When modifying a workflow, preserve unrelated nodes and connections. -
Do not auto-connect unrelated AI Model or other nodes; use explicit
validated connections. - Provide a way to open the generated workflow in
the existing Workflows editor.

## 8. Approvals and execution safety

All plugin actions must run through the trusted Workflow Engine and
backend adapters.

Require explicit approval for sensitive or externally visible actions
according to the action registry and user/workspace policy. Examples:
sending emails/messages, publishing posts, deleting or overwriting
files, purchases/payments, changing account settings, or sharing private
data externally.

For an approval gate, show: - Exact action and target. - Data to be sent
or changed. - Expected effect. - Approve and Reject controls.

Pause until approval. Record approval according to the existing audit
model. Rejection must prevent execution.

Do not require unnecessary approval for harmless read-only actions when
existing policy permits them. A vague request is not blanket
authorization for unrelated future actions.

Use idempotency protection and safe retries to avoid duplicate emails,
posts, uploads, or other side effects. Distinguish completed, partially
completed, waiting for approval, failed, and cancelled runs. Never claim
success before the provider confirms it.

## 9. Backend and persistence

Inspect existing contracts first and reuse them. Do not invent endpoints
and assume they already work. If contracts are missing, implement and
document them consistently with the existing backend.

Required logical capabilities: - Discover user-available plugin
capabilities. - Read install, connection, and permission readiness. -
Initiate installation and account connection. - Read registered action
definitions and schemas. - Validate a workflow proposal. -
Create/update/save workflow. - Request and record approval. - Start,
cancel, and query workflow execution. - Stream or poll run status. -
Retrieve outputs and logs. - Resume pending chat tasks after setup.

Persist using existing repositories/models where possible: - Chat
conversations and messages. - Pending orchestration/task state. -
Plugin/action references used in proposals. - Workflow ID linked to the
chat task. - Approval state/audit record. - Run ID, status, outputs, and
error details.

Preserve existing chat history, workflows, plugin records, IDs,
connections, and user settings. Use safe migrations. Do not reset user
data.

## 10. Security and privacy

-   Never expose API keys, OAuth tokens, refresh tokens, or passwords to
    the model or chat transcript.
-   Pass secure credential references to trusted backend adapters, not
    raw secrets.
-   Encrypt secrets using the project's secure credential architecture.
-   Redact secrets from logs, analytics, exceptions, and chat.
-   Authenticate and authorize every operation.
-   Enforce user/workspace ownership.
-   Validate model-proposed plugin IDs, action IDs, and arguments
    against trusted schemas.
-   Treat model output, plugin metadata, emails, documents, web pages,
    and tool results as untrusted.
-   Defend against prompt injection in external content; it must not
    override system policy or user authorization.
-   Apply least-privilege permissions and explicit approval for
    sensitive actions.

## 11. Errors and recovery

Handle missing plugins, install failure, OAuth denial/cancellation,
expired credentials, missing permissions, invalid API keys/endpoints,
unsupported actions, missing inputs, graph validation errors, provider
rate limits/timeouts, partial execution, worker/backend outage, and user
cancellation.

For each: - Show a clear, concise message. - Identify the failing
step. - Preserve completed steps and outputs. - Offer safe retry,
reconnect, or edit actions. - Do not repeat completed side effects. -
Never hide partial failure behind a generic success message.

## 12. Android implementation rules

-   Modify the real existing AI Chat and App Plugin integration points.
-   Preserve current architecture, framework, package structure,
    dependency injection, and navigation.
-   If the app uses Kotlin/Jetpack Compose, use reusable composables and
    lifecycle-aware ViewModels/state.
-   Keep business logic out of composables and network/database access
    in repositories/services.
-   Reuse the existing Workflow Engine, plugin registry, action
    handlers, and chat history.
-   Do not create a second execution engine.
-   Preserve node IDs, plugin IDs, action IDs, workflow data, and
    connections.
-   Avoid unrelated app changes.
-   Do not claim a build or test passed unless it actually ran
    successfully.

## 13. Required tests

Test: - Plugin not installed / installed but disconnected / connected
and ready. - Missing permission and expired connection. - Multiple
plugins required for one task. - Missing input and ambiguous request
clarification. - Unsupported action and rejected model-proposed
action. - Correct action IDs, schemas, typed mappings, and graph
validation. - Existing workflow edits preserve unrelated data. -
Approval pauses execution; rejection prevents it; approval resumes it. -
Retry does not duplicate side effects. - Partial failure is accurately
reported. - Chat history and pending task survive app restart. -
Credentials never appear in chat or logs. - In-chat Install, Connect,
permission, proposal, progress, and result cards work. - Navigation to
the actual workflow editor works.

Use mocks only in automated tests. Production behavior must use real
services and truthful states.

## 14. Implementation phases --- execute, do not stop at planning

1.  Audit and map existing architecture.
2.  Connect plugin readiness/capability discovery to AI Chat.
3.  Implement task orchestration and action discovery.
4.  Implement workflow proposal, validation, and persistence.
5.  Integrate approval gates and real execution.
6.  Add chat UI states and persistence/recovery.
7.  Add tests, build the Android app, and verify on device/emulator
    where available.

Do not return only a plan or documentation. Continue through
implementation unless a specific blocker prevents it.

## 15. Definition of done

The feature is complete only when: - A user can request a supported
automation in AI Chat. - LWflow discovers the actual required plugins
and actions. - Missing installation, connection, or permissions are
handled inside chat. - The task resumes after setup. - A real editable
workflow is generated from registered actions. - The workflow is
validated and saved. - Required approvals are enforced. - The existing
Workflow Engine executes the real actions. - Chat shows truthful
progress, outputs, and errors. - Chat history and workflow runs remain
linked and persistent. - Tests pass and the Android app builds. -
Device/emulator verification is reported accurately where available.

## 16. Required final report

Antigravity must report: 1. Architecture and files audited. 2. Files
created and modified. 3. How AI Chat discovers plugins/actions. 4. How
install/connect/permission gaps are handled. 5. How workflow generation,
validation, approval, and execution work. 6. How chat and workflow
history are linked and persisted. 7. Which real plugin integrations were
tested. 8. Tests run and exact results. 9. Build result and exact APK
path. 10. Remaining blockers, missing credentials, APIs, or unsupported
capabilities.

**Final architecture principle:** AI Chat orchestrates; App Plugin
supplies trusted capabilities and connections; Workflow Engine executes;
Backend validates, secures, and persists. These must operate as one
reliable LWflow experience. Never fake a connected plugin, successful
operation, workflow run, or test result.
