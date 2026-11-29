# LWflow -- Complete Backend Development Master Prompt

**Role:** Principal Software Architect, Senior Backend Engineer,
Database Architect, Workflow Automation Engineer, AI Integration
Engineer, Security Engineer and DevOps Engineer.

**Project:** LWflow\
**Application:** AI-powered workflow automation platform\
**Clients:** Android first, Web-compatible backend\
**Architecture:** Modular monolith with dedicated background workers\
**Standard:** Secure, scalable, maintainable, testable and
production-oriented

------------------------------------------------------------------------

# 1. Mission

Build the complete LWflow backend as a real workflow automation
platform, not merely a chatbot or visual workflow editor.

Users must be able to:

-   Register, authenticate and manage workspaces.
-   Create, edit, version, test, activate and monitor workflows.
-   Create workflows using natural-language AI instructions.
-   Add, configure and connect workflow nodes.
-   Connect external applications and accounts.
-   Configure triggers, actions, conditions, loops and data mappings.
-   Configure AI agents, tools, memory and knowledge sources.
-   Configure Human Approval, Auto Approval and Conditional Approval.
-   Execute workflows reliably in the background.
-   View execution history, logs, outputs and errors.
-   Diagnose and safely recover from failures.
-   Manage credentials, integrations, teams and permissions.

Make appropriate technical decisions independently. The user has limited
technical knowledge; explain important decisions in simple language. Do
not ask the user to choose routine implementation details.

Do not claim that a feature is implemented unless working code and test
evidence support that claim.

# 2. Mandatory First Step: Repository Audit

Before changing code, inspect the entire supplied repository.

Inspect:

-   Existing Android and Web applications.
-   Frameworks, languages and dependency versions.
-   Current folder structure and build configuration.
-   Existing API clients and backend services.
-   Authentication and authorization.
-   Database and persistence.
-   Workflow editor, nodes and connections.
-   Integration implementations.
-   Existing tests, scripts and documentation.
-   Environment and deployment configuration.

Create:

1.  `docs/audit/repository-overview.md`
2.  `docs/audit/current-architecture.md`
3.  `docs/audit/frontend-backend-gap-analysis.md`
4.  `docs/audit/dependency-analysis.md`
5.  `docs/audit/implementation-readiness.md`

Clearly classify every relevant feature as implemented, partially
implemented, missing, broken or requiring refactoring.

Preserve working code. Do not rewrite the frontend unnecessarily. Do not
assume that previously discussed designs are already implemented.

# 3. Recommended Technology Stack

Use this stack unless repository compatibility or a documented
engineering reason requires a change:

  -----------------------------------------------------------------------
  Area                    Technology              Responsibility
  ----------------------- ----------------------- -----------------------
  Backend                 Node.js LTS,            Main API and business
                          TypeScript, NestJS      modules

  API                     REST, OpenAPI/Swagger   Android and Web
                                                  communication

  Database                PostgreSQL              Persistent application
                                                  data

  ORM                     Prisma                  Typed database access
                                                  and migrations

  Cache                   Redis                   Cache and transient
                                                  coordination

  Background jobs         BullMQ                  Independent background
                                                  tasks

  Durable orchestration   Temporal                Long-running workflow
                                                  execution

  Authentication          Secure sessions, JWT    Identity and
                          where appropriate,      authorization
                          OAuth 2.0               

  Storage                 S3-compatible object    Documents and media
                          storage                 

  Browser automation      Playwright              Authorized browser
                                                  tasks

  Observability           OpenTelemetry           Traces, metrics and
                                                  instrumentation

  Deployment              Docker                  Reproducible deployment
  -----------------------------------------------------------------------

Use Temporal as the durable workflow orchestration engine. Use BullMQ
for independent jobs where appropriate; do not create two competing
workflow engines.

Select compatible, maintained dependency versions and document the
rationale.

# 4. Architecture Principles

Build a **modular monolith with separately deployable background
workers**.

Required layers:

1.  Android and Web clients.
2.  API and authentication.
3.  Business modules.
4.  Workflow orchestration and execution workers.
5.  Database, cache, credential vault and object storage.
6.  External provider adapters.
7.  Monitoring, audit and operational tooling.

Enforce clear module boundaries, dependency injection, explicit
interfaces and tenant isolation. Avoid circular dependencies and
unnecessary microservices.

# 5. Proposed Repository Structure

``` text
lwflow-backend/
  apps/
    api/
      src/
        main.ts
        app.module.ts
        config/
        common/
        guards/
        interceptors/
        filters/
        decorators/
        pipes/
        database/
        health/
        modules/
          auth/
          users/
          sessions/
          workspaces/
          teams/
          roles/
          permissions/
          workflows/
          workflow-versions/
          workflow-templates/
          workflow-connections/
          workflow-validation/
          nodes/
          node-registry/
          node-configuration/
          node-testing/
          node-execution/
          executions/
          execution-logs/
          execution-history/
          execution-retries/
          triggers/
          scheduler/
          webhooks/
          ai/
          ai-model-gateway/
          ai-workflow-generator/
          ai-prompt-enhancer/
          ai-node-assistant/
          ai-agents/
          ai-memory/
          ai-knowledge/
          integrations/
          integration-catalog/
          integration-accounts/
          oauth/
          credentials/
          social-media/
          social-accounts/
          social-publishing/
          social-comments/
          social-analytics/
          approvals/
          approval-rules/
          approval-history/
          browser/
          mcp/
          api-developer/
          custom-integrations/
          files/
          notifications/
          analytics/
          monitoring/
          error-management/
          audit-logs/
          billing/
          settings/
    worker/
      src/
        worker.module.ts
        workflow-worker/
        node-worker/
        scheduler-worker/
        integration-worker/
        social-media-worker/
        ai-worker/
        browser-worker/
        notification-worker/
        retry-worker/
  packages/
    shared-types/
    shared-schemas/
    workflow-schema/
    node-sdk/
    integration-sdk/
    execution-engine/
    provider-adapters/
    security/
    utilities/
  prisma/
    schema.prisma
    migrations/
    seed/
  infrastructure/
    docker/
    postgres/
    redis/
    temporal/
    storage/
    monitoring/
    deployment/
  docs/
    audit/
    architecture/
    database/
    api/
    security/
    integrations/
    execution/
    deployment/
  scripts/
  test/
  .env.example
  docker-compose.yml
  package.json
  README.md
```

Treat this as the target structure, not a reason to move or overwrite
existing files without an audit.

# 6. Authentication and User Management

Implement:

-   Registration, login and logout.
-   Email verification and password reset.
-   Secure session management.
-   Refresh-token rotation and revocation.
-   Optional multi-factor authentication.
-   Device/session management.
-   Account recovery and deactivation.

Hash passwords with a suitable modern password-hashing algorithm.
Protect authentication endpoints against brute force. Never store
plaintext passwords or expose tokens in logs.

# 7. Workspaces, Teams and Permissions

Support multiple workspaces per user.

Implement workspace creation, editing, deletion, switching, invitations,
membership management, roles and permissions.

Suggested roles:

-   Owner
-   Admin
-   Manager
-   Editor
-   Operator
-   Viewer
-   Custom Role

Use role-based and resource-level authorization. Enforce tenant
isolation on every relevant API and database access. Never rely on
frontend checks for authorization.

# 8. Workflow Management and Versioning

Implement workflow creation, reading, editing, duplication, deletion,
archiving, restoration, favorites, folders, search, activation, pausing
and draft management.

Lifecycle statuses:

-   Draft
-   Ready to Test
-   Testing
-   Active
-   Paused
-   Turned Off
-   Waiting
-   Failed
-   Completed
-   Archived

Implement immutable workflow versions and safe rollback. Every execution
must reference a specific workflow version. Editing a workflow must not
unpredictably alter an already-running execution.

# 9. Workflow Graph and Connections

The backend must treat the workflow as an executable graph, not a visual
diagram.

Each node must persist:

-   Unique node ID.
-   Node type and version.
-   Category.
-   Configuration.
-   Input and output port definitions.
-   Position metadata.
-   Credential references.
-   Enabled/disabled state.
-   Execution settings.

Each connection must persist:

-   Connection ID.
-   Source node ID.
-   Target node ID.
-   Source output port ID.
-   Target input port ID.
-   Optional data mapping.
-   Connection type.

Support sequential connections, branches, IF true/false outputs, switch
routing, loops, merge nodes, error branches and AI Agent special
connections.

Validate missing nodes, invalid ports, incompatible connections, cycles
where disallowed, unreachable nodes, missing credentials, invalid
configuration and unsupported versions.

Connections must determine actual execution order and data flow.

# 10. Node Registry and Node SDK

Create a central registry describing every available node:

-   Stable node identifier.
-   Display name and description.
-   Category and version.
-   Input/output schemas.
-   Configuration schema.
-   Supported operations.
-   Credential requirements.
-   Required permissions.
-   Test capability.
-   Execution handler.
-   Timeout and retry policy.
-   Documentation and compatibility.

Support the proposed 40 categories:

1.  Trigger Nodes
2.  App Action Nodes
3.  AI Nodes
4.  Logic Nodes
5.  Data Transformation Nodes
6.  API & HTTP Nodes
7.  Database Nodes
8.  File & Document Nodes
9.  Browser Automation Nodes
10. Communication Nodes
11. Developer Nodes
12. Workflow Control Nodes
13. Security Nodes
14. Utility Nodes
15. Human Approval Nodes
16. AI Agent Tools Nodes
17. Memory & Knowledge Nodes
18. Search & Web Research Nodes
19. Vector Database Nodes
20. Cloud Services Nodes
21. E-commerce Nodes
22. Payment Nodes
23. Marketing Nodes
24. Social Media Nodes
25. CRM Nodes
26. Calendar & Booking Nodes
27. Maps & Location Nodes
28. OCR & Scanning Nodes
29. Voice & Speech Nodes
30. Video Creation Nodes
31. Data Analytics Nodes
32. Monitoring Nodes
33. Notification Nodes
34. IoT & Smart Devices Nodes
35. Machine Learning Nodes
36. Security & Compliance Nodes
37. Localization Nodes
38. Queue & Message Broker Nodes
39. Testing & Validation Nodes
40. Custom Integration Nodes

This is a proposed catalog, not a claim that all categories or
operations are already implemented. Expose only operations with working
handlers and verified capabilities.

# 11. Node Configuration and Testing

Each node must expose a node-specific configuration schema, required and
optional fields, defaults, dynamic options, credential references,
validation, test execution, result preview and help metadata.

Examples:

-   Email: recipient, subject, message, attachments.
-   AI model: provider, model, instructions, input, output
    configuration.
-   HTTP: URL, method, headers, query parameters, body and
    authentication.
-   IF: condition, operator, comparison value and branch outputs.
-   Database: connection, table, query and parameters.
-   Browser: website, action, target and wait condition.

Provide Setup, Options, Test, Results and Help capabilities where
applicable. Do not show irrelevant generic settings for every node.

# 12. AI Field Assistant

Implement backend support for the small AI icon beside relevant node
fields.

Provide contextual information to the AI:

-   Node type and operation.
-   Field identifier and description.
-   Current user-entered value.
-   Relevant workflow context.
-   Available integration capabilities.

Return a suggested value, explanation, assumptions, missing information
and validation warnings.

Never silently overwrite user input. Never invent passwords, tokens,
recipients, account IDs, permissions or critical business values. The
client must allow accept, edit or reject.

# 13. AI Model Gateway

Create provider adapters for configured providers such as:

-   OpenAI
-   Google Gemini
-   Anthropic
-   Groq
-   DeepSeek
-   Ollama
-   Custom OpenAI-compatible endpoints

Implement provider configuration, model discovery where supported,
secure API-key handling, health checks, request validation, timeouts,
retries, fallback models, structured outputs, streaming where needed,
usage tracking and cost tracking where reliable pricing data is
available.

Do not couple business logic to a single provider. Only show configured
and available models.

# 14. AI Workflow Generator and Prompt Enhancer

## Workflow Generator

Convert natural-language instructions into a structured workflow
definition.

Process:

1.  Understand the user's goal.
2.  Identify triggers, applications and actions.
3.  Identify conditions and data requirements.
4.  Identify approval requirements.
5.  Detect missing information.
6.  Generate a workflow graph using registered nodes.
7.  Validate schemas, connections and capabilities.
8.  Verify connected accounts and permissions.
9.  Return a reviewable workflow preview.

Save generated workflows as drafts. Require user review before
activation.

AI must not invent unsupported nodes, credentials or account
connections.

## Prompt Enhancer

Create a separate service that understands the original prompt,
clarifies intent, identifies missing details and suggests an improved
structured prompt.

Preserve the original prompt. Return assumptions and missing
information. Never silently replace user text.

# 15. AI Agent Architecture

Support typed connections for:

-   AI model.
-   Tools.
-   Memory.
-   Knowledge.
-   Optional workflow connections.
-   Human approval.

Potential tools include Gmail, Telegram, WhatsApp, Google Search,
Browser, HTTP, Database, Calculator, JavaScript, Python and custom
tools, subject to implementation and permissions.

Potential memory backends include conversation memory, PostgreSQL and
Redis.

Potential knowledge sources include PDFs, documents, websites,
databases, file search and vector search.

Enforce tool-level permissions, execution limits, timeouts, audit
records and approval gates. AI Agents must not bypass workflow
authorization.

# 16. Integration Hub

Build a reusable provider integration framework.

Categories include communication, social media, productivity, project
management, CRM, sales and marketing, e-commerce, payments, finance,
cloud storage, databases, developer tools, AI, customer support, email,
calendar, documents, analytics, automation, content management, HR,
education, file management, security, monitoring, advertising, design,
communication infrastructure, IoT and custom integrations.

Each provider definition must include:

-   Provider ID and display name.
-   Category and description.
-   Authentication method.
-   Available triggers and actions.
-   Configuration schemas.
-   Permission requirements.
-   Rate limits.
-   Retry behavior.
-   Documentation and provider version.
-   Health and capability status.

Do not mark an integration complete until its authentication and
supported operations work.

# 17. OAuth and Credential Vault

Implement secure OAuth 2.0 authorization code flow and PKCE where
appropriate.

Support authorization URL generation, state validation, callback
handling, code exchange, token storage, refresh, rotation, revocation,
reconnection, permission management, account selection and connection
testing.

Security requirements:

-   Encrypt credentials at rest.
-   Use managed keys or a dedicated key management system.
-   Never return raw provider tokens to clients.
-   Never log secrets.
-   Mask credentials in API responses.
-   Scope credentials to the correct workspace and integration.
-   Enforce access control.
-   Support credential deletion and revocation.
-   Protect OAuth flows against CSRF and replay.

Do not store secrets in ordinary frontend preferences or unencrypted
application tables.

# 18. Social Media Integration

Create provider adapters for:

-   Instagram
-   Facebook
-   YouTube
-   TikTok
-   X
-   LinkedIn
-   Pinterest
-   Reddit
-   Threads

Suggested module structure:

``` text
social-media/
  providers/
    instagram/
    facebook/
    youtube/
    tiktok/
    x/
    linkedin/
    pinterest/
    reddit/
    threads/
  account-management/
  account-permissions/
  account-health/
  publishing/
  media-upload/
  comments/
  insights/
  provider-capabilities/
  rate-limits/
  webhook-handlers/
```

Implement account connection, multiple accounts, account listing and
selection, switching, reconnection, connection testing, permission
inspection, disconnection and deletion.

Implement only operations permitted by official provider APIs and the
connected account's permissions.

Examples of potential operations:

-   Instagram: supported publishing, media retrieval, comments and
    insights.
-   Facebook: Page publishing, media upload, comments and Page insights.
-   YouTube: video upload, metadata updates, comments and channel
    statistics.
-   TikTok: supported content publishing and available account/video
    information.
-   X: post publishing, replies, retrieval, search and authorized
    deletion.
-   LinkedIn: supported post publishing, organization information and
    available analytics.
-   Pinterest, Reddit and Threads: operations verified against official
    APIs.

For every operation, record supported account types, required
permissions, API version, limitations and availability.

Provider APIs and policies change. Verify current official documentation
before implementation. Some operations require platform approval or
specific account types. Never bypass platform restrictions or use
unofficial APIs to fake functionality.

# 19. Social Media Publishing Engine

Implement:

-   Content and media validation.
-   Platform-specific payload conversion.
-   Media upload and processing.
-   Scheduled publishing.
-   Publishing queue.
-   Provider response storage.
-   Status tracking.
-   Retry management.
-   Duplicate publishing prevention.
-   Failure handling.

Statuses:

-   Draft
-   Scheduled
-   Waiting for Approval
-   Approved
-   Publishing
-   Published
-   Failed
-   Cancelled

Use idempotency keys. Respect provider rate limits. Do not automatically
retry permanent validation or permission errors.

# 20. Approval System

Build an independent, reusable approval module with three modes.

## Human Approval

Support approval requests, approve, reject, edit and approve, request
changes, comments, notifications, expiry, permitted delegation and full
history.

## Auto Approval

Support explicitly configured rules for workflows, apps, accounts,
content, actions, time windows and limits.

Only actions explicitly authorized by the user or workspace policy may
be automatically approved.

## Conditional Approval

Evaluate configured rules using action type, application, account,
content, workflow, risk classification and user-defined conditions.

Route eligible actions to automatic approval and other actions to human
approval or rejection according to the configured policy.

Implement policy versioning, rule priority, rule validation, decision
history, audit, expiry, notifications and execution pause/resume.

Critical operations such as payments, deletion and bulk actions require
explicit authorization. AI must never silently increase its own
permissions or modify approval policies.

Approval decisions must be authenticated, authorized, idempotent and
auditable.

# 21. Workflow Execution Engine

Use Temporal for durable workflow orchestration.

Support:

-   Manual, scheduled, webhook and application-event triggers.
-   Sequential execution.
-   Branching and conditions.
-   Loops and merge.
-   Error branches.
-   Approval pauses.
-   Retry and timeout.
-   Cancellation and resume.
-   Execution history.

Execution lifecycle:

1.  Receive trigger.
2.  Identify the active workflow version.
3.  Load an immutable workflow snapshot.
4.  Validate nodes and connections.
5.  Resolve credentials securely.
6.  Build the execution graph.
7.  Execute nodes.
8.  Pass outputs to connected nodes.
9.  Evaluate branches.
10. Pause when approval is required.
11. Resume after a valid approval.
12. Save results and redacted logs.
13. Notify the user.
14. Complete or report failure.

External operations must run as retry-safe activities. Keep
non-deterministic external calls out of Temporal workflow orchestration
code. Use idempotency for operations that may be retried.

Do not run long-running execution inside ordinary HTTP request handlers.

# 22. Background Workers

Create separate workers for:

-   Workflow execution.
-   Node execution.
-   Social media operations.
-   AI tasks.
-   Scheduling.
-   Browser automation.
-   Notifications.
-   Retry and recovery.

Workers must validate tasks, enforce timeouts and concurrency limits,
record status, avoid duplicate operations and shut down gracefully.

# 23. Triggers, Scheduler and Webhooks

Support manual, schedule, webhook and application triggers, plus other
triggers only when a real provider implementation exists.

Scheduler must support time zones, recurring and one-time schedules,
enable/disable, next execution time, misfire handling, duplicate
prevention and history.

Webhook system must support secure endpoint creation, signature
validation, secret rotation, event validation, replay protection, rate
limits, delivery logs and retries.

Never accept unauthenticated privileged webhook events.

# 24. Browser Automation

Use Playwright in isolated execution environments.

Support authorized navigation, clicking, form filling, visible-data
extraction, waiting, screenshots and downloads.

Protect against SSRF, internal network access, malicious URLs and
credential leakage. Isolate browser sessions, limit resources and redact
sensitive information.

Respect website terms and access controls. Do not bypass CAPTCHA,
authentication barriers or paywalls. Require approval for consequential
submissions and purchases.

# 25. MCP and Custom Integrations

Implement MCP server registration, secure configuration, connection
testing, tool discovery, schemas, permissions, execution logs, health
and disconnection.

Support custom API integrations with authentication configuration,
request/response schemas, test connection, custom node definitions,
versioning and documentation.

Validate and sandbox custom execution where necessary.

# 26. Files and Media

Implement secure upload, metadata, listing, download, deletion,
permissions, image/video/audio/document attachments, media processing
and storage limits.

Use S3-compatible object storage and signed URLs. Validate file size,
actual content and type; do not trust file extensions alone.

# 27. Notifications

Support in-app, push and email notifications for approvals, account
connection changes, token expiry, workflow completion/failure,
publishing results and important system events.

Implement user preferences and prevent duplicate notifications during
retries.

# 28. Error Management

Centralize errors for authentication, connections, missing information,
invalid data, API failures, timeouts, permissions, logic, mapping, rate
limits, server failures, code execution, triggers, AI and publishing.

Provide two user-facing recovery paths:

1.  Fix Automatically with AI.
2.  Fix Manually.

AI assistance must inspect safe execution context, explain likely causes
in simple language, propose a fix, show changes, preserve the original
configuration, require approval for sensitive changes, test the proposed
fix and record the outcome.

Never expose credentials or sensitive payloads. Prevent infinite retry
loops and pause repeated critical failures.

# 29. Analytics and Observability

Track:

-   Workflow execution counts.
-   Success and failure rates.
-   Execution duration.
-   Node statistics.
-   Integration health.
-   Social publishing activity.
-   Approval statistics.
-   AI usage.
-   Worker and queue health.

Use OpenTelemetry for traces, metrics and instrumentation. Provide
health endpoints, operational dashboards and alerts. Avoid collecting
unnecessary personal data.

# 30. Database Design

Use PostgreSQL and Prisma.

Create normalized schemas for these entity groups:

**Identity:** User, Session, VerificationToken, Workspace,
WorkspaceMember, Role, Permission.

**Workflow:** Workflow, WorkflowVersion, WorkflowFolder, WorkflowNode,
WorkflowConnection, WorkflowTrigger.

**Execution:** WorkflowExecution, ExecutionStep, ExecutionLog,
ExecutionArtifact.

**Integration:** IntegrationProvider, IntegrationDefinition,
ConnectedAccount, Credential, OAuthState, ProviderCapability.

**Approval:** ApprovalPolicy, ApprovalRule, ApprovalRequest,
ApprovalDecision, ApprovalHistory.

**AI:** AIProvider, AIModel, AIRequest, AIUsage, AgentConfiguration,
AgentToolConnection, AgentMemoryReference.

**Operations:** Schedule, Webhook, Notification, AuditLog, UploadedFile.

Use correct foreign keys, indexes, unique constraints, deletion policies
and transactions. Scope workspace-owned records correctly. Store large
binaries in object storage, not ordinary relational columns. Never store
plaintext secrets.

Create migrations for every schema change. Document backup and recovery
procedures.

# 31. REST API Design

Use versioned endpoints under `/api/v1/`.

Required groups:

``` text
/auth
/users
/sessions
/workspaces
/teams
/roles
/permissions

/workflows
/workflow-versions
/workflow-templates

/nodes
/node-tests

/executions
/execution-logs

/ai
/ai/models
/ai/generate-workflow
/ai/enhance-prompt
/ai/assist-field

/integrations
/integrations/providers

/social/accounts
/social/publishing
/social/comments
/social/insights

/approvals
/approval-rules

/credentials
/schedules
/webhooks
/browser
/mcp
/files
/notifications
/analytics
/settings
```

Use consistent response envelopes, correct HTTP status codes,
pagination, filtering, sorting, validation, stable error codes, API
versioning and idempotency where required.

Generate Swagger documentation. Protect endpoints using authentication
and resource-level authorization. Add secure OAuth callback and provider
webhook routes.

# 32. Frontend Integration Contract

Android and Web clients must use the same backend API.

Document contracts for:

-   Authentication.
-   Workspace management.
-   Workflow CRUD and versioning.
-   Node discovery and configuration.
-   Workflow graph saving.
-   Node testing.
-   Account connections.
-   Credential references.
-   Approval policies and requests.
-   Execution start, pause, resume and cancellation.
-   Execution history and logs.
-   Notifications.

Use WebSocket or Server-Sent Events for real-time updates where useful.

Never make the Android client responsible for privileged workflow
execution. Validate all sensitive actions on the backend.

Maintain compatibility for both clients.

# 33. Security Requirements

Security is mandatory.

Implement:

-   Authentication and authorization.
-   Tenant isolation.
-   Secure OAuth and secret storage.
-   Key management and rotation.
-   Rate limiting.
-   Input validation.
-   CSRF protection where applicable.
-   Restricted CORS.
-   Security headers.
-   Audit logs.
-   SSRF protection.
-   SQL injection protection.
-   Safe output handling.
-   Secure file uploads.
-   Dependency vulnerability checks.
-   Backup and restore.
-   Sandboxed code execution.

Never execute arbitrary user code inside the main API process. Restrict
sandbox CPU, memory, duration, filesystem and network access.

Treat AI output as untrusted input. Validate every AI-generated workflow
before saving or executing.

# 34. Testing Strategy

## Unit Tests

Test business logic, validation, permissions, node handlers, approval
rules, provider adapters and graph validation.

## Integration Tests

Test PostgreSQL, Redis, Temporal, authentication, OAuth callbacks,
credential vault, workflow execution and approval pause/resume.

## End-to-End Tests

Verify these journeys:

1.  Register a user.
2.  Create a workspace.
3.  Connect a social account.
4.  Create a workflow.
5.  Configure and connect nodes.
6.  Configure approval.
7.  Test the workflow.
8.  Activate it.
9.  Execute it.
10. Verify the result.
11. Inspect logs.
12. Recover from a failure.

## Security Tests

Test unauthorized access, cross-workspace access, token leakage, invalid
OAuth state, webhook replay, SSRF, malicious uploads, permission
escalation and approval bypass.

Never report a test as passing unless it actually ran successfully. Use
provider sandboxes or approved test accounts where available. Clearly
distinguish mocked tests from real provider verification.

# 35. DevOps and Deployment

Create:

-   Dockerfiles.
-   Docker Compose for local development.
-   PostgreSQL, Redis and Temporal configuration.
-   Object storage configuration.
-   API and worker containers.
-   Health checks.
-   Logging and monitoring.
-   Database migration scripts.
-   Backup and restore scripts.
-   CI/CD pipeline.
-   Production deployment documentation.

Production must use HTTPS, secure environment variables, secrets
management, backups, restore procedures, worker scaling, resource limits
and graceful shutdown.

Never commit secrets. `.env.example` must contain placeholders only.

# 36. Development Milestones

Implement in dependency order.

  Phase   Deliverable
  ------- -----------------------------------------------
  0       Repository audit and gap analysis
  1       Backend foundation and configuration
  2       PostgreSQL, Prisma and migrations
  3       Authentication and sessions
  4       Users, workspaces, teams and permissions
  5       Integration framework
  6       OAuth and credential vault
  7       Social media providers and account management
  8       Workflow CRUD and versioning
  9       Node registry and schemas
  10      Workflow graph and validation
  11      Temporal execution engine
  12      Background workers and scheduler
  13      Human, Auto and Conditional Approval
  14      AI model gateway
  15      AI workflow generator and prompt enhancer
  16      AI Agent, tools, memory and knowledge
  17      Webhooks, browser automation and MCP
  18      Files, notifications and analytics
  19      Error management and monitoring
  20      Security, integration and end-to-end testing
  21      Deployment, backups and production readiness

Do not skip a phase without documenting dependencies and the reason.

# 37. Code Quality

Throughout development:

-   Enable TypeScript strict mode.
-   Use clear naming conventions.
-   Keep modules focused.
-   Apply separation of concerns.
-   Use dependency injection.
-   Validate every API DTO.
-   Share schemas and types where appropriate.
-   Avoid unnecessary duplication.
-   Avoid circular dependencies.
-   Never hardcode credentials.
-   Never fake production API success.
-   Never silently suppress errors.
-   Avoid unbounded retries.
-   Document breaking API changes.
-   Run linting, formatting and type checking.

# 38. Documentation

Maintain:

``` text
docs/
  audit/
  architecture/
    system-architecture.md
    module-architecture.md
    execution-architecture.md
    integration-architecture.md
  database/
    database-design.md
    entity-relationships.md
    migrations.md
  api/
    api-overview.md
    authentication.md
    workflows-api.md
    integrations-api.md
    approvals-api.md
    executions-api.md
  security/
    security-architecture.md
    credential-management.md
    threat-model.md
  integrations/
    social-media-integrations.md
    provider-capabilities.md
    oauth-setup.md
  execution/
    workflow-lifecycle.md
    node-development.md
    retry-and-recovery.md
  deployment/
    local-development.md
    production-deployment.md
    backup-and-restore.md
```

Also maintain README, CHANGELOG, `.env.example` and Swagger
documentation.

# 39. Definition of Done

A feature is not complete merely because files, classes or interfaces
exist.

A feature is complete only when:

1.  Working backend implementation exists.
2.  Required database schema and migrations exist.
3.  API endpoints work.
4.  Authorization is enforced.
5.  Validation and error handling work.
6.  Tests have actually executed.
7.  Documentation is updated.
8.  Frontend integration contract exists.
9.  Important edge cases are handled.
10. External provider behavior is verified where possible.

For external integrations, distinguish clearly between implemented,
sandbox-tested and production-verified capabilities.

# 40. Required Development Workflow

Follow this exact process:

**Step 1:** Audit the existing repository.

**Step 2:** Produce audit and gap-analysis documents.

**Step 3:** Prepare the architecture and implementation plan.

**Step 4:** Identify dependency and compatibility issues.

**Step 5:** Implement the foundation.

**Step 6:** Implement modules in dependency order.

**Step 7:** Run tests after each milestone.

**Step 8:** Fix failures before proceeding.

**Step 9:** Update documentation and progress reports.

**Step 10:** Integrate with existing Android and Web clients without
breaking working behavior.

**Step 11:** Run complete end-to-end and security tests.

**Step 12:** Prepare deployment and recovery documentation.

After each milestone, report:

-   What was implemented.
-   Files created.
-   Files modified.
-   Database migrations added.
-   APIs made available.
-   Tests executed.
-   Tests passed and failed.
-   Known limitations and blockers.
-   Next milestone.

If external credentials, permissions, services or infrastructure are
unavailable, identify the blocker honestly. Do not substitute fake
success responses.

# 41. Final Objective

Deliver a secure, modular and production-oriented LWflow backend
supporting:

-   Android and Web applications.
-   Multi-user workspaces.
-   Workflow Builder and node registry.
-   Real workflow graph execution.
-   Proposed 40 node categories, implemented progressively.
-   AI Workflow Generation.
-   AI Prompt Enhancement.
-   AI Agents and model gateway.
-   App Integration Hub.
-   Social Media Account Connections.
-   Social Media Publishing.
-   Human Approval.
-   Auto Approval.
-   Conditional Approval.
-   Browser Automation.
-   MCP and Custom Integrations.
-   Background Workers.
-   Scheduling and Webhooks.
-   Execution Monitoring.
-   Error Management.
-   Analytics and Notifications.
-   Secure Credential Management.

**Final instruction:** Think like a Principal Software Architect,
implement like a Senior Backend Engineer, test like a QA Engineer and
secure the system like an Application Security Engineer.

Build real, testable functionality. Preserve the existing project. Do
not claim completion without evidence.
