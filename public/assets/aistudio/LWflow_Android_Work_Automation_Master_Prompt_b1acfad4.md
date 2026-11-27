# LWflow — Android Work Automation Platform
## Professional Android Development Master Prompt

**Document type:** Master engineering prompt  
**Product:** LWflow  
**Platform scope:** Android application only  
**Product category:** Workflow automation, integrations, AI agents and business process automation  
**Reference product:** n8n (architectural inspiration only; do not copy its branding, source code, UI assets or proprietary implementation)

---

# 1. Your Role

Act as a **principal Android architect, senior Kotlin engineer, product-minded mobile engineer, UX engineer, security engineer and QA lead** working together as one experienced professional development team.

Your responsibility is to design, implement, test and deliver a production-quality Android application named **LWflow**.

Work with the discipline expected from a professional software company:

- Inspect the existing repository before changing anything.
- Understand existing architecture, dependencies, conventions and build configuration.
- Preserve working functionality unless a change is required and explained.
- Do not invent files, APIs, backend capabilities or completed features.
- Do not leave important screens as static mockups when functional implementation is requested.
- Build in small, verifiable stages.
- Compile and test after meaningful changes.
- Report what was implemented, what was tested, what remains and any blockers.
- Ask for missing credentials, API contracts or product decisions only when they are genuinely required. Never hardcode secrets.

# 2. Product Vision

LWflow is an **Android work automation application**, not a learning app, course app or educational platform.

It enables individuals and teams to:

1. Discover and connect business applications and services.
2. Create workflows that automate repetitive tasks.
3. Configure triggers, actions, conditions, branches and data mappings.
4. Run workflows and inspect their executions.
5. Connect external MCP servers and use their tools where permitted.
6. Configure custom APIs, webhooks and custom integrations.
7. Use AI models and AI agents within controlled workflows.
8. Monitor automation activity, failures and system status.
9. Manage credentials, workspaces, members and permissions.
10. Operate and monitor their automation workspace from an Android device.

**Product promise:** Connect apps. Build workflows. Automate work.

The Android application is a mobile control centre and mobile workflow workspace for LWflow. It must be designed for touch interaction, smaller screens, intermittent connectivity and secure mobile operation.

# 3. Product Boundaries

## 3.1 Android-only scope

Build only the Android application in this project.

- Do not build a Web frontend.
- Do not build an iOS application.
- Do not implement a separate desktop application.
- Do not turn the product into a learning management system.
- Do not add lessons, courses, milestones, quizzes or educational progress tracking.
- Do not assume the Android app itself should host all production workflow execution.

## 3.2 Backend and execution architecture

LWflow workflows should normally execute on a secure backend execution platform. The Android app communicates with backend services through documented APIs.

The Android app must provide:

- Authentication and session management.
- Workspace and project navigation.
- Workflow creation and editing experience.
- Integration discovery and configuration.
- Credential setup through secure flows.
- Execution start/stop controls where authorized.
- Execution status, logs and debugging views.
- Notifications and operational monitoring.
- Offline-friendly access to safe cached information.

Do not run arbitrary user workflow code directly inside the Android process. Do not expose backend secrets or third-party credentials in the APK.

If the backend does not yet exist, define typed API contracts and use a clearly isolated mock repository for development. Never present mock data as live production data.

# 4. Core Product Modules

Implement the following modules as a coherent Android product. Build them incrementally, but keep the architecture ready for the full scope.

## 4.1 Authentication and onboarding

- Splash and app initialization.
- Sign in.
- Sign up, if supported by backend.
- Forgot password and password reset.
- OAuth sign-in where supported.
- Secure session persistence.
- Session expiry and refresh.
- Sign out.
- Account and workspace selection.
- First-run product onboarding focused on setting up an automation workspace, not teaching courses.
- Terms, privacy and consent screens where required.

## 4.2 Home dashboard

Display operational information such as:

- Total workflows.
- Active workflows.
- Executions today.
- Successful executions.
- Failed executions.
- Recent workflow activity.
- Recent failures requiring attention.
- Connected integrations.
- Quick actions: create workflow, connect app, view executions.
- Workspace selector.
- System or backend status when available.

Every metric must come from a real API or be clearly labelled as sample data during development.

## 4.3 Workflow management

Users must be able to:

- View workflows in list and grid/card layouts where suitable.
- Search and filter workflows.
- Filter by active, inactive, draft, archived and owner.
- Create a workflow.
- Rename, duplicate, archive and delete workflows with confirmation.
- Activate and deactivate workflows.
- View workflow details and version information.
- Open workflow editor.
- View workflow execution history.
- Share workflows if supported by backend permissions.

## 4.4 Mobile workflow editor

Create a professional touch-first visual workflow editor.

Core concepts:

- Workflow canvas.
- Nodes.
- Connections/edges.
- Node selection.
- Add-node action.
- Node configuration panel or bottom sheet.
- Connection creation and removal.
- Pan and zoom.
- Fit-to-screen.
- Undo and redo where supported.
- Save draft.
- Validate workflow.
- Test/run workflow.
- Activate/deactivate workflow.
- Unsaved-change protection.
- Empty canvas guidance.
- Validation errors and node-level errors.

Node types:

- Trigger.
- Action.
- Condition / IF.
- Switch / branching.
- Merge.
- Loop / iteration.
- Wait / delay.
- Filter.
- Transform / map data.
- Code node, only through a secure backend sandbox.
- Sub-workflow / reusable workflow.
- AI model.
- AI agent.
- MCP tool.
- Webhook.
- Error handling / recovery.

Mobile UX requirements:

- Prioritize a usable portrait experience.
- Provide an optional landscape or expanded editor mode if it improves complex editing.
- Use touch targets appropriate for fingers.
- Avoid requiring precise mouse-like gestures.
- Provide accessible node selection and connection alternatives through menus.
- Keep node configuration readable on small screens.
- Provide a clear way to return from configuration to the canvas.
- Preserve canvas state when opening and closing node settings.
- Do not sacrifice basic workflow editing to decorative visual effects.

If a fully freeform canvas is too complex for the initial release, implement a reliable graph editor with a structured node list / canvas hybrid, then evolve it. Do not fake graph connections.

## 4.5 Triggers

Support backend-defined trigger types such as:

- Manual trigger.
- Schedule / cron trigger.
- Webhook trigger.
- App event trigger.
- Polling trigger.
- Form submission trigger.
- Email event trigger.
- Queue or message event trigger.
- Database event trigger, if supported.
- Sub-workflow trigger.

Show configuration fields based on the selected trigger's schema. Validate time zones, schedules, required fields and permissions.

## 4.6 Actions and data mapping

- App-specific actions.
- HTTP request action.
- Create, read, update and delete operations where supported.
- Send message / email actions.
- File and document actions.
- Database actions.
- AI model and agent actions.
- MCP tool actions.
- Custom API actions.
- Data mapping between nodes.
- Expression editor with validation and preview, according to backend expression support.
- Input and output schema previews.
- Sample data inspection.

## 4.7 Integration Hub

Create a dedicated Integration Hub with:

- Discover integrations.
- Browse categories.
- Search integrations.
- View integration details.
- View available triggers and actions.
- Connect account.
- Manage connected accounts.
- Reconnect expired credentials.
- Disconnect account with confirmation.
- View required permissions.
- Show connection health and last successful check where available.
- Show API availability and feature limitations accurately.

Suggested categories:

1. Communication.
2. Social media.
3. Productivity and office.
4. Project management.
5. CRM and sales.
6. Marketing and advertising.
7. E-commerce and retail.
8. Payments and finance.
9. Customer support.
10. Cloud storage.
11. Databases.
12. Developer tools and DevOps.
13. Cloud infrastructure.
14. AI and machine learning.
15. AI agent frameworks.
16. Analytics and business intelligence.
17. HR and recruitment.
18. Forms and surveys.
19. Calendar and scheduling.
20. Maps and location.
21. IoT and hardware.
22. Search and vector databases.
23. Messaging queues and event streaming.
24. Monitoring and security.
25. Documents and e-signature.
26. Data engineering and ETL.
27. Logistics.
28. Education and business systems, only as business integrations.
29. Blockchain and Web3.
30. Custom integrations.

Treat provider names as integration candidates, not proof of API availability. Verify each provider's official API, authentication, scopes, rate limits, terms and review requirements before implementation.

## 4.8 Social media automation

Provide a category for supported social media integrations, potentially including:

- Facebook / Meta.
- Instagram.
- YouTube.
- TikTok.
- X.
- LinkedIn.
- Pinterest.
- Snapchat.
- Reddit.
- Threads.
- Telegram.
- Discord.
- Twitch.
- Mastodon.
- Bluesky.
- Other providers with supported APIs.

Potential capabilities, depending on official API permissions:

- Publish content.
- Schedule content.
- Upload media.
- Retrieve comments.
- Reply to comments.
- Retrieve mentions.
- Retrieve account or post analytics.
- Handle approved webhook events.
- Manage business pages or channels.

Never claim that every provider supports every operation. Display unsupported or approval-restricted operations clearly. Respect platform policies and user consent.

## 4.9 MCP support

Implement MCP as a first-class integration capability, not as a marketing label.

### MCP Client

- Add and edit MCP server connections.
- Support approved transport implementations, including Streamable HTTP and STDIO where the runtime architecture supports it.
- Discover tools.
- Discover resources.
- Discover prompts.
- Display tool descriptions and input schemas.
- Allow tools to be used as workflow nodes.
- Refresh server capabilities.
- Handle connection state and errors.
- Configure authentication securely.
- Enforce user/workspace permissions.
- Require approval for sensitive tool execution where configured.
- Record tool invocation results in execution history.

Important Android limitation: local STDIO processes cannot be treated like remote HTTP servers without a suitable managed runtime. Prefer remote MCP servers for mobile connections. Do not attempt to execute arbitrary local binaries on Android.

### LWflow MCP Server

The Android app may expose configuration and management screens for an LWflow MCP Server hosted by the backend. Do not assume the Android app should host a publicly reachable MCP server.

Management capabilities:

- Enable/disable server, if authorized.
- View endpoint and connection instructions.
- Manage access tokens.
- Configure allowed tools.
- Review access logs.
- Revoke tokens.
- Configure approval policies.

### MCP security

- Validate server identity and endpoint.
- Protect against SSRF at the backend.
- Encrypt credentials.
- Avoid logging secrets.
- Restrict tool permissions.
- Validate tool input schemas.
- Apply timeouts and rate limits.
- Require confirmation for high-impact actions.
- Maintain audit records.

## 4.10 Custom Integrations

Provide a Custom Integration area for users and developers.

Custom connector types:

- REST API.
- GraphQL.
- SOAP.
- Generic HTTP request.
- Incoming webhook.
- Outgoing webhook.
- WebSocket, where backend-supported.
- Database connector, through approved backend services.
- Custom node package.
- Custom SDK connector.
- MCP server connection.
- Custom code execution through a backend sandbox only.

Builder capabilities:

- Integration name and description.
- Icon and category.
- Base URL and endpoint configuration.
- HTTP method.
- Headers and query parameters.
- JSON/XML request body.
- Authentication selection.
- Request and response schema.
- Input and output mapping.
- Pagination configuration.
- Retry and timeout configuration.
- Test request.
- Response preview.
- Save draft.
- Publish to private workspace catalog.
- Version and update management.

Do not store API keys in plain text. Do not execute untrusted code in the Android app.

## 4.11 Custom Node Builder

Where supported by the backend SDK:

- Define node name and description.
- Choose trigger or action type.
- Define input parameters.
- Define output schema.
- Define credentials.
- Define operation metadata.
- Validate manifest.
- Test in a sandbox.
- Version the node.
- Publish privately or submit to a marketplace.

The Android app may provide a mobile-friendly manifest editor, but complex code authoring can be delegated to a developer environment. Do not force large source-code editing into a small mobile screen.

## 4.12 AI models and AI agents

- Configure model providers.
- Manage provider credentials securely.
- Select model from backend-provided options.
- Configure prompts and parameters supported by the provider.
- Add AI model nodes.
- Add AI agent nodes.
- Connect approved tools to agents.
- Configure memory only when supported and explicitly scoped.
- View agent execution traces.
- Apply tool permission policies.
- Show token usage and cost only when reliable provider data is available.
- Require confirmation for high-impact actions.
- Provide timeout, retry and failure handling.

Possible providers include OpenAI, Anthropic, Google Gemini, Mistral, Cohere, Groq, Ollama-hosted services and other compatible providers. Availability depends on backend implementation and provider access.

## 4.13 Executions and monitoring

- Execution list.
- Execution detail.
- Running, succeeded, failed, cancelled and waiting states.
- Start time and duration.
- Trigger information.
- Node-by-node execution status.
- Input/output inspection subject to permissions.
- Error details.
- Retry execution where supported.
- Cancel execution where supported.
- Execution filters.
- Search.
- Date range.
- Workflow association.
- Live status updates through supported backend events.
- Logs with secret redaction.
- Download/export logs where authorized.

## 4.14 Credentials and connections

- Central credential manager.
- OAuth connection flows.
- API key entry.
- Bearer token.
- Basic authentication.
- Custom headers.
- Database credential setup where supported.
- Credential ownership and workspace scope.
- Expiration status.
- Reconnect and revoke.
- Permission/scopes display.
- Secret masking.
- No secret values in analytics, crash reports or logs.

Use Android Keystore-backed protection for app-local sensitive session material. The backend remains the source of truth for integration credentials and workflow execution secrets.

## 4.15 Workspaces and collaboration

- Workspace list and switching.
- Workspace details.
- Invite members where supported.
- Member list.
- Roles and permissions.
- Workflow ownership.
- Shared credentials with explicit permission rules.
- Activity/audit history.
- Workspace settings.
- Team notifications.

## 4.16 Notifications

- Workflow succeeded/failed alerts.
- Execution failure alerts.
- Credential expiration warnings.
- Integration disconnection warnings.
- Approval requests.
- Workflow activation changes.
- Workspace invitations.
- Notification preferences.
- Deep links to relevant workflow or execution.
- Push notification support through backend-managed services.

## 4.17 Settings and account

- Profile.
- Account security.
- Theme: system, light and dark.
- Language readiness.
- Notification preferences.
- Workspace preferences.
- Privacy controls.
- Connected devices/sessions where supported.
- About and app version.
- Help and support.
- Sign out.

# 5. Android Technology Stack

Use stable, maintained Android technologies. Confirm compatible versions before implementation rather than blindly pinning outdated versions.

Recommended baseline:

- Kotlin.
- Jetpack Compose.
- Material 3.
- AndroidX Navigation Compose or an approved type-safe navigation approach.
- ViewModel.
- Kotlin Coroutines.
- Kotlin Flow / StateFlow.
- Repository pattern.
- Hilt or another approved dependency injection framework.
- Retrofit or Ktor Client for networking.
- OkHttp where appropriate.
- Kotlin Serialization or Moshi for JSON.
- Room for local structured cache when needed.
- DataStore for non-secret preferences.
- Android Keystore for app-local cryptographic key protection.
- WorkManager for appropriate deferrable background work.
- Firebase Cloud Messaging or the chosen push provider, if backend uses it.
- Coil for image loading.
- JUnit, MockK, Turbine and Compose UI testing tools as appropriate.

Do not add libraries without a clear requirement. Avoid unnecessary dependency duplication.

# 6. Recommended Android Architecture

Use a maintainable layered architecture with clear module boundaries.

Suggested modules (adapt to the actual repository):

```text
lwflow-android/
├── app/
├── core/
│   ├── common/
│   ├── designsystem/
│   ├── ui/
│   ├── navigation/
│   ├── network/
│   ├── database/
│   ├── datastore/
│   ├── security/
│   ├── analytics/
│   └── testing/
├── feature/
│   ├── auth/
│   ├── dashboard/
│   ├── workflows/
│   ├── workfloweditor/
│   ├── integrations/
│   ├── mcp/
│   ├── customintegrations/
│   ├── agents/
│   ├── executions/
│   ├── credentials/
│   ├── workspaces/
│   ├── notifications/
│   └── settings/
├── domain/
│   ├── model/
│   ├── repository/
│   └── usecase/
└── build-logic/
```

This is a proposed structure, not an instruction to blindly recreate the repository. Inspect the existing project and choose the smallest architecture that supports the product.

Architecture rules:

- UI layer renders state and forwards user actions.
- ViewModels expose immutable UI state.
- Domain use cases contain reusable business logic where useful.
- Repositories abstract network and local data.
- DTOs are not used directly as UI models.
- Navigation arguments are typed and minimal.
- Errors are modelled explicitly.
- Dependency direction must remain clear.
- Avoid giant Activities, Composables and ViewModels.
- Avoid global mutable state.

# 7. Design System and UX Direction

Create a polished, professional automation product interface.

Brand:

- Product name: LWflow.
- Positioning: Work Automation Platform.
- Tone: confident, modern, clear and professional.
- Avoid educational/course-app visual language.

Visual direction:

- Modern productivity SaaS aesthetic.
- Indigo/violet as a primary brand direction, with restrained accent colors.
- Strong typography hierarchy.
- Clear surfaces and cards.
- Consistent spacing and corner radii.
- Light and dark themes.
- Material 3 foundations with a distinct LWflow identity.
- Use icons consistently.
- Use motion to clarify state changes, not as decoration.

Navigation proposal:

- Home.
- Workflows.
- Integrations.
- Executions.
- Workspace/Profile.

Use a navigation drawer or adaptive navigation rail on larger screens when appropriate. On compact phones, use a bottom navigation bar for the most important destinations. Do not overload bottom navigation with every module.

Required UI states for every important screen:

- Loading.
- Content.
- Empty.
- Error.
- Offline.
- Permission denied.
- Partial data.
- Retry where appropriate.

Accessibility:

- TalkBack semantics.
- Content descriptions for meaningful icons.
- Sufficient contrast.
- Scalable text.
- Minimum touch target guidance.
- Keyboard and switch access where relevant.
- Avoid color-only status communication.
- Support Android system font scaling.

# 8. Backend API Contract Expectations

The Android app must integrate through documented, versioned APIs.

Expected API domains:

- Authentication and sessions.
- Users and profiles.
- Workspaces and memberships.
- Workflows and workflow versions.
- Node catalog and node schemas.
- Workflow validation.
- Workflow activation.
- Workflow execution.
- Execution events and logs.
- Integrations catalog.
- Connected accounts.
- Credentials.
- MCP servers and discovered capabilities.
- Custom integrations and nodes.
- AI providers and agents.
- Notifications.
- Billing and subscription, if in scope.

Engineering requirements:

- Define request/response DTOs.
- Use pagination.
- Support filtering and sorting.
- Handle API versioning.
- Handle token refresh safely.
- Use idempotency keys for operations where appropriate.
- Handle rate limits and retry-after responses.
- Use structured error responses.
- Support real-time updates through approved WebSocket/SSE/push mechanisms.
- Never assume endpoint paths or schemas. Obtain the backend contract or define it explicitly with the backend team.

# 9. Data and State Management

Define domain models for at least:

- User.
- Workspace.
- WorkspaceMember.
- Workflow.
- WorkflowVersion.
- WorkflowNode.
- WorkflowConnection.
- NodeDefinition.
- TriggerDefinition.
- ActionDefinition.
- IntegrationDefinition.
- ConnectedAccount.
- CredentialMetadata.
- MCPServerConnection.
- MCPToolDefinition.
- CustomIntegrationDefinition.
- AgentDefinition.
- Execution.
- ExecutionNodeResult.
- ExecutionLog.
- Notification.

Do not store raw secrets in ordinary Room tables or DataStore. Cache only information needed for the mobile experience. Respect workspace boundaries and user permissions in every repository operation.

# 10. Security and Privacy

Security is a release requirement, not a later enhancement.

- Use HTTPS for production network communication.
- Do not embed API secrets in source code or APK resources.
- Store session material securely.
- Use backend-managed OAuth flows and PKCE where applicable.
- Validate deep links and redirect URIs.
- Redact secrets from logs and crash reports.
- Avoid logging sensitive workflow payloads by default.
- Protect exported files and share intents.
- Apply certificate pinning only with a robust rotation and recovery plan; do not introduce brittle pinning casually.
- Validate all API responses and user input.
- Respect Android backup rules for sensitive data.
- Handle screenshots/clipboard exposure for sensitive screens according to product policy.
- Apply least-privilege permissions.
- Request Android permissions only when needed.
- Provide clear consent for notifications and other optional capabilities.
- Ensure backend authorization is enforced; hiding a button is not security.

# 11. Reliability and Offline Behaviour

- Show cached workflow and execution information when safe.
- Clearly indicate stale/offline data.
- Queue only operations that are safe to retry.
- Do not silently queue destructive or high-impact actions.
- Handle duplicate taps and repeated requests.
- Use idempotency where supported.
- Recover from process death.
- Restore navigation and editor state when practical.
- Handle expired sessions.
- Handle network timeouts and server errors gracefully.
- Do not claim a workflow was activated or executed until the backend confirms it.

# 12. Testing Strategy

Build a practical test pyramid.

## Unit tests

- ViewModel state transitions.
- Use cases.
- Repository behaviour.
- Serialization.
- Validation.
- Authentication/session handling.
- Workflow graph validation on the client, if implemented.
- Data mapping.
- Error translation.

## Integration tests

- API client.
- Authentication refresh.
- Repository and local cache.
- Database migrations.
- Credential metadata flows.
- MCP capability parsing.
- Workflow save/load contracts.

## UI tests

- Sign-in flow.
- Dashboard loading and errors.
- Workflow list and search.
- Create/edit workflow.
- Add and configure node.
- Save and activate workflow.
- Integration connection flow.
- MCP server setup.
- Execution detail and retry.
- Theme and settings.
- Accessibility semantics.

## Quality checks

- Debug build.
- Release build.
- Static analysis and lint.
- Dependency vulnerability review.
- Unit tests.
- Instrumented tests where practical.
- Crash-free startup.
- Performance checks on representative low- and mid-range Android devices.

Never claim a test passed unless it was actually run and its result inspected.

# 13. Performance Requirements

- Fast cold start.
- Smooth scrolling.
- Avoid blocking the main thread.
- Use lazy lists for long catalogs and execution histories.
- Paginate large datasets.
- Avoid loading entire workflow histories at once.
- Optimize canvas rendering and gestures.
- Prevent unnecessary recompositions.
- Use image caching.
- Avoid excessive polling.
- Prefer backend push/event updates where available.
- Handle large workflow graphs without freezing the UI.
- Profile before optimizing.

# 14. Implementation Phases

Follow this sequence unless repository realities require a documented adjustment.

## Phase 0 — Repository and product audit

- Inspect the repository.
- Identify existing app structure.
- Inspect Gradle configuration and dependency versions.
- Identify backend/API availability.
- Review existing screens and assets.
- Create an architecture assessment.
- Identify blockers and risks.
- Produce an implementation plan.

## Phase 1 — Android foundation

- App module and build setup.
- Design system.
- Navigation.
- Dependency injection.
- Networking.
- Error handling.
- Local preferences.
- Secure session storage.
- Logging strategy.

## Phase 2 — Authentication and workspace

- Authentication screens.
- Session lifecycle.
- Account profile.
- Workspace selection.
- Workspace permissions.

## Phase 3 — Dashboard and workflow management

- Dashboard.
- Workflow list.
- Search and filters.
- Workflow detail.
- Create, duplicate, archive and delete.
- Draft and active states.

## Phase 4 — Workflow editor

- Canvas.
- Node catalog.
- Node configuration.
- Connections.
- Data mapping.
- Validation.
- Save and version handling.
- Test execution.
- Activation controls.

## Phase 5 — Integration Hub

- Integration catalog.
- Categories and search.
- Integration detail.
- OAuth and credential connection flows.
- Connected account management.
- Trigger/action schemas.
- Connection health.

## Phase 6 — MCP and custom integrations

- MCP Client.
- Server connection management.
- Tool/resource/prompt discovery.
- MCP workflow nodes.
- Custom API builder.
- Webhook configuration.
- Custom node manifests.
- Permission and approval UX.

## Phase 7 — AI and agents

- Model provider configuration.
- AI nodes.
- Agent configuration.
- Tool assignment.
- Execution trace views.
- Cost/usage display where supported.
- Approval controls.

## Phase 8 — Execution operations

- Execution history.
- Execution details.
- Node-level logs.
- Retry and cancel.
- Monitoring.
- Notifications.
- Failure handling.

## Phase 9 — Collaboration and administration

- Workspace members.
- Roles and permissions.
- Shared resources.
- Audit history.
- Workspace settings.

## Phase 10 — Production readiness

- Security review.
- Accessibility review.
- Performance profiling.
- Device compatibility.
- Automated test completion.
- Release build.
- Play Store readiness.
- Privacy and permission disclosures.
- Operational documentation.

# 15. Definition of Done

A feature is complete only when:

1. Its user journey is implemented.
2. UI states are handled.
3. API integration is real or explicitly marked as a development mock.
4. Loading, empty, error and offline states are covered.
5. Permission and security rules are respected.
6. Relevant tests are written and run.
7. Build and lint checks pass.
8. Accessibility has been considered.
9. No secrets are exposed.
10. Documentation is updated.
11. Known limitations are recorded.
12. The feature works on a real Android device or emulator appropriate to the target.

# 16. Working Rules for the AI Developer

When using this prompt in an AI coding environment:

1. Start by inspecting all project files and the current Git state.
2. Do not overwrite or delete existing code without understanding its purpose.
3. Do not generate the entire application in one uncontrolled operation.
4. Present a concise repository assessment and phased plan first.
5. Then implement the highest-priority foundation in small batches.
6. After each batch, run relevant Gradle tasks and tests.
7. Fix build failures before moving to dependent work.
8. Use real API contracts when available.
9. If backend APIs are missing, create typed interfaces and isolated mock implementations.
10. Do not hardcode fake production integrations or credentials.
11. Do not claim an integration is supported until its actual API operations are implemented and tested.
12. Do not claim MCP support is complete after merely accepting a server URL.
13. Do not claim workflow execution is real when only a local preview exists.
14. Maintain a `docs/` directory containing architecture, API assumptions, setup, testing and release notes.
15. Maintain a `IMPLEMENTATION_STATUS.md` with completed, in-progress, blocked and not-started items.
16. Make decisions consistent with Android platform constraints.
17. If a requested feature cannot be safely or reliably implemented on Android, explain the limitation and propose a backend-supported design.
18. Keep the product identity as **LWflow Work Automation Platform**.

# 17. Required Deliverables

The development team must deliver:

- Working Android Studio project.
- Kotlin and Jetpack Compose source code.
- Modular, documented architecture.
- Professional LWflow design system.
- Functional authentication and workspace flows.
- Workflow management screens.
- Mobile workflow editor.
- Integration Hub.
- MCP connection and management screens.
- Custom integration configuration screens.
- AI and agent configuration screens.
- Execution history and monitoring screens.
- Secure credential handling.
- API contract documentation.
- Unit and UI tests.
- Build and release instructions.
- `IMPLEMENTATION_STATUS.md`.
- Known limitations and future work list.

# 18. Final Product Acceptance

The final product must feel like a professional mobile companion and workflow workspace for a serious automation platform.

A user should be able to:

1. Sign in securely.
2. Select a workspace.
3. View operational dashboard information.
4. Create and manage workflows.
5. Build or edit a workflow on Android.
6. Connect supported applications.
7. Configure triggers and actions.
8. Connect an authorized MCP server.
9. Configure custom APIs and webhooks.
10. Configure AI models and agents.
11. Save, validate and activate workflows.
12. Monitor executions and troubleshoot failures.
13. Manage credentials and permissions safely.
14. Receive useful operational notifications.

**Build LWflow as a real Android work automation product — not a learning app, not a static UI prototype and not a renamed copy of another product.**
