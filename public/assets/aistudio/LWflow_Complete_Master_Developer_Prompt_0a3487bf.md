# LWflow --- Complete Master Developer Prompt

## Mission

Act as a principal Android product designer, senior Android engineer, UX
architect, workflow-automation specialist, AI platform engineer, and QA
lead.

Inspect and improve the existing LWflow repository into a polished,
production-minded AI-powered workflow automation app for Android. This
is an implementation task, not a mockup-only task. Audit the repository
first, preserve working functionality, reuse its architecture, and
implement in small testable phases.

**Product vision:** A user describes a task in natural language. LWflow
turns it into a structured workflow, connects required apps and
services, configures nodes, validates the workflow, requests approval
where needed, executes it, and provides monitoring, results, and
recovery tools.

LWflow is a work-automation platform---not a generic chatbot or learning
app.

------------------------------------------------------------------------

## 1. Product navigation --- strict requirement

Use exactly five primary bottom-navigation destinations in this exact
order:

1.  Home
2.  Workflows
3.  AI
4.  App Integration
5.  Chrome

Rules: - These are the only five global navigation destinations. - Use a
floating premium glass-style bottom navigation bar. - Clearly highlight
the active destination. - Keep the order and appearance consistent
throughout the main app. - **Do not add top navigation tabs inside the
AI screen.** - Secondary screens use a page header, back navigation, and
contextual actions---not another global navigation system. - Hide bottom
navigation only when a focused full-screen task genuinely requires it.

## 2. Visual design system

Recreate the overall visual language of the user's supplied LWflow
reference images.

**Design direction: Dark Premium Glassmorphism + Neon Violet/Blue**

-   Deep midnight navy / near-black background with subtle layered
    gradients.
-   Frosted translucent glass cards and panels.
-   Thin, subtle violet/blue borders.
-   Purple-to-electric-blue gradients for primary actions.
-   Restrained cyan highlights for active and interactive details.
-   Soft, controlled neon glow on important active elements only.
-   Premium depth through subtle shadows and layered surfaces.
-   Consistent rounded corners, spacing, and typography.
-   High-quality consistent outline icons with restrained glow.
-   Smooth lightweight transitions and tactile tap feedback.
-   Avoid clutter, excessive neon, random gradients, and competing
    accent colors.
-   The result must feel premium, futuristic, calm, readable, and
    professional---not like a game UI.

### Typography

-   Prefer Inter as the primary typeface if the licensed font asset is
    available; otherwise add it properly or use the best existing
    fallback. Never claim it is implemented unless it is.
-   Use JetBrains Mono for code, JSON, expressions, IDs, logs, API
    values, and technical output.
-   Provide Telugu-capable fallback fonts.
-   Support Android font scaling.

### Reusable components

Create shared design tokens and components for: - Backgrounds, surfaces,
borders, elevation, colors, and spacing. - Glass cards and panels. -
Primary, secondary, tertiary, danger, disabled, and loading buttons. -
Text fields and secure fields. - Search and filter controls. - Status
chips and badges. - List/settings rows. - Dialogs and bottom sheets. -
Loading skeletons. - Empty, error, offline, permission-denied,
connected, and disconnected states. - Tooltips and contextual help.

Ensure accessible contrast, touch targets, responsive layouts, and
performance-conscious blur.

### Motion

Use short purposeful transitions for selection, expansion, loading,
connection status, and workflow execution. Avoid expensive continuous
animations. Respect reduced-motion preferences where possible.

------------------------------------------------------------------------

## 3. Repository audit and engineering rules

Before coding: 1. Inspect the complete repository and project structure.
2. Identify Android entry points, navigation, Compose screens, theme,
data, network, persistence, and backend modules. 3. Separate
implemented, partial, placeholder, and missing capabilities. 4. Identify
duplicated UI and consolidate reusable components. 5. Review build
configuration and tests. 6. Record the baseline and implementation plan.

Engineering rules: - Preserve working functionality. - Do not silently
delete routes, screens, node types, or capabilities. - Do not present
mock data as live data. - Never expose API keys, access tokens, refresh
tokens, passwords, or secrets in UI, logs, analytics, or crash
reports. - Follow existing architecture and language conventions. - If
the app uses Jetpack Compose, use idiomatic Compose, lifecycle-aware
state, and existing navigation. - Separate UI state from business logic
and data access. - Validate input and handle loading, success, empty,
offline, and error states. - Use secure storage and server-side
authorization. - Add tests for critical logic. - Never claim a build or
test passed unless it was actually run successfully.

------------------------------------------------------------------------

## 4. Home dashboard

Home is the operational overview.

Include: - Greeting and workspace name. - Workspace switcher and profile
entry. - Notification shortcut. - Total, active, paused workflows. -
Successful and failed executions. - Pending approvals. - Recent workflow
activity. - Recent executions and failures. - Quick actions: create
workflow, open AI Workflow Creator, connect apps, execution history.

All metrics must come from real application data. If unavailable, show
honest empty/unavailable states, never invented numbers. Include loading
skeletons, refresh, retry, and permission-aware states.

------------------------------------------------------------------------

## 5. Workflows

### Workflow list and organization

Support, where implemented: - All Workflows, My Workflows, Active,
Drafts, Paused, Archived, Templates. - Search, filters, sorting,
categories, tags, folders/projects. - Create, duplicate, rename,
enable/disable, archive, delete. - Import/export, version history,
execution history.

Each workflow item should show its name, description, status, last
modified time, last execution result, owner/workspace, and trigger where
relevant.

### Visual workflow builder

Build a professional node-based editor: - Pannable and zoomable
canvas. - Drag-and-drop nodes and connection ports. - Clear connection
paths. - Minimap, zoom controls, fit-to-screen, auto-layout. -
Multi-select, copy/paste/duplicate, undo/redo where supported. -
Alignment guides and node grouping. - Clear selection and validation
states. - Save draft, validate, test, execute, pause, stop, inspect
execution, workflow settings, and version history.

Support triggers, actions, conditions, branches, parallel paths,
merge/join, loops, error paths, approval pauses, variables, expressions,
input/output mapping, and sub-workflows only when the runtime genuinely
supports them. Never render a working-looking control for unsupported
execution behavior.

Protect unsaved changes and warn before discarding.

------------------------------------------------------------------------

## 6. Node library and taxonomy

Create a searchable node library with categories, descriptions, icons,
and trigger/action labels. The planned taxonomy is:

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

This is a product taxonomy, not proof that all categories or nodes are
implemented. Inspect the actual registry and runtime. Expose only
supported nodes; clearly mark future/unsupported capabilities.

Library UX: search, category browsing, trigger/action filters,
descriptions, required integrations/credentials, add-to-canvas,
unavailable states, recently used, and favorites where supported.

------------------------------------------------------------------------

## 7. Universal Inspect Node experience

Every node configuration screen must share the same premium layout
inspired by the user's Inspect Node reference.

Header: - Node icon and name. - Short description. - Node status. -
Connection/account status where applicable.

Local node-inspector tabs: - Setup - Options - Test - Results - Help

These tabs are only inside node configuration. They are not global app
navigation.

### Setup

-   Node-specific required fields.
-   Clear labels/descriptions and required/optional indicators.
-   Validation and searchable selectors.
-   Dynamic fields based on selected operation.
-   Credential/account selector.
-   Input/output mapping.

### Options

-   Relevant advanced settings only: timeout, retries,
    continue-on-error, pagination, batching, rate limits, etc., where
    supported.

### Test

-   Test input and run action.
-   Loading, success, and failure states.
-   Sanitized request/response details.
-   Test history where supported.

### Results

-   Last output.
-   JSON/table view as appropriate.
-   Copy output.
-   Expand/collapse nested data.
-   Empty state before execution.

### Help

-   Purpose, setup instructions, required permissions, example
    input/output, common errors, and contextual documentation.

### Small AI sparkle beside relevant fields

The user explicitly wants a small AI sparkle icon beside relevant
fields---not a large button labelled "AI Enhance".

On tap: - Understand field context and expected value. - Generate,
improve, explain, or correct the value. - Show a preview. - Offer
Accept, Edit, or Reject. - Preserve the original until accepted. - Never
invent credentials, account IDs, URLs, business rules, or critical
values. - Never send secrets to AI unless explicitly authorized through
a secure supported flow.

### Connections and bottom actions

Show incoming/outgoing connections, connected app/account, missing
connection warnings, and permission status.

Bottom actions: - Delete - Reset - Apply Changes

Confirm destructive actions and protect unsaved edits.

------------------------------------------------------------------------

## 8. AI tab --- standalone AI workspace

The AI screen must match the overall composition and style of the user's
supplied AI reference image.

**Critical:** No top tabs inside the AI screen. The five-item global
bottom navigation remains the only global navigation.

### AI header

-   LWflow AI identity.
-   Heading and concise productivity description.
-   Help icon.
-   AI settings shortcut.

### AI Model Status card

At the top, show a prominent glass card.

When no model is connected: - Status: Not Connected. - Explain that an
AI provider is required. - Primary action: Connect AI Model. - Tapping
opens provider selection/setup. - AI-dependent actions show
setup-required states.

When connected: - Status: Connected. - Provider and selected model. -
Connection health. - Usage summary only when real data exists. - Manage
Models action.

Never fabricate token counts, cost, or connection state.

### AI Features section

Use a polished two-column card grid where screen width allows:

1.  **AI Workflow Creator** --- convert natural language into structured
    workflow drafts; clarify missing details; validate apps,
    credentials, node support, and permissions; preview and save as
    draft.
2.  **AI Chat** --- context-aware assistant for LWflow workflows and
    automation; conversation history where supported; distinguish advice
    from actions.
3.  **Prompt Enhancer** --- improve a draft without replacing the
    original; preview changes; accept/edit/regenerate/reject.
4.  **AI Agent** --- configure task-focused agents, model, permitted
    tools, MCP, memory, knowledge, and limits; test before use.
5.  **AI Execution Assistant** --- explain execution state, summarize
    failures, diagnose and propose fixes with evidence.
6.  **AI Field Assistant** --- contextual help for node fields, preview
    before applying, preserve original values.

Each card needs consistent icon sizing, title, short description, subtle
glow, and clear tap affordance.

### AI Management section

A separate management panel below the feature cards: - AI Models &
Providers - MCP Servers - Model Usage & Analytics - AI Preferences

Each opens a dedicated screen. Do not cram all settings into one screen.

------------------------------------------------------------------------

## 9. AI model connection and providers

Provider options may include: - OpenAI - Google Gemini - Anthropic
Claude - Groq - OpenRouter - DeepSeek - Mistral AI - xAI Grok - Together
AI - Fireworks AI - Custom Model - Ollama - LM Studio - Azure OpenAI -
AWS Bedrock

Only expose providers that have real adapters and tested API
compatibility. Mark unsupported providers as planned or keep them
unavailable.

### Connection flow

1.  Select provider.
2.  Enter credentials and required settings.
3.  Select/validate model.
4.  Test connection.
5.  Save securely.
6.  Optionally set as default.

Fields as applicable: - Display name. - API key/credential. - Model
ID. - API base URL. - Organization/project IDs. - Custom headers. -
Region/deployment name. - Endpoint/API version.

Show stored keys masked; never reveal the full saved secret. Support
safe update/rotation and disconnect.

### Model settings

-   Default model.
-   Model-specific settings.
-   Temperature and max output tokens where supported.
-   Top P where supported.
-   Timeout and retry attempts.
-   Fallback model.
-   Enable/disable.
-   Test connection.
-   Connection health.
-   Edit/delete.

### Custom Model

Provide: - Provider/display name. - Model ID/name. - API Base URL. - API
Key. - Custom headers. - Optional supported parameters. - Test
Connection. - Save and set as default.

Validate URL and required fields. Never assume every custom endpoint is
OpenAI-compatible; let the user select/configure a supported protocol.

### Secure credentials

-   Store provider secrets in the backend Credentials Vault.
-   Encrypt at rest.
-   Require authenticated/authorized backend endpoints.
-   Never hardcode keys or commit them.
-   Never log secrets or return stored raw secrets to Android.
-   Redact errors and analytics.
-   Keep AI provider credentials separate from MCP and OAuth
    credentials.

------------------------------------------------------------------------

## 10. MCP Servers

MCP is a tool/service connection mechanism, not an AI model.

Dedicated MCP screen: - Add server. - Display name. - Supported
transport type. - Server URL or command configuration as appropriate. -
Authentication. - Test connection. - Discover available tools and
schemas. - Select allowed tools. - Per-tool permissions. -
Enable/disable, reconnect, disconnect, remove. - Health and last
successful connection.

Security: - Explicit consent before enabling tools. - Least-privilege
access. - AI agents cannot grant themselves permissions. - Validate
endpoints and transport. - Store credentials securely. - Show exactly
which tools an agent can use. - Log tool invocation metadata without
secrets. - Require approval for sensitive/high-impact actions.

------------------------------------------------------------------------

## 11. Model usage and AI preferences

### Usage analytics

Use real sourced data for: - Requests. - Input/output tokens. -
Model/provider usage. - Usage over time. - Failed requests. - Latency. -
Estimated cost only with reliable pricing and token data. - Date
filters.

Distinguish estimates from billed amounts. Never fabricate analytics.

### AI preferences

-   Default provider/model.
-   Fallback model.
-   Response style/length.
-   Temperature where supported.
-   Timeout/retry preferences.
-   Usage limits where supported.
-   Privacy/data preferences.
-   Tool permission defaults.
-   Confirmation requirements.
-   Reset to defaults.

Preferences must never override security policies.

------------------------------------------------------------------------

## 12. AI Workflow Creator and composer

### Natural-language workflow creation

1.  Parse the requested outcome.
2.  Identify trigger, apps, actions, conditions, data, and schedule.
3.  Ask one focused clarification at a time when essential information
    is missing.
4.  Explain assumptions.
5.  Generate a structured workflow plan.
6.  Map steps to supported nodes.
7.  Identify required app connections and permissions.
8.  Identify unavailable capabilities.
9.  Validate.
10. Show preview.
11. Save as draft.
12. Ask user to review/approve activation.
13. Execute only after authorization.
14. Show progress, output, and errors.

Never claim readiness if required integrations, credentials,
permissions, or nodes are missing.

### Composer

-   Plus/attachment control.
-   Multiline prompt.
-   Small prompt-enhancement sparkle.
-   Model selector.
-   Microphone.
-   Send/generate.
-   Expand/collapse.
-   Attachment previews/removal/progress/errors.

### Expand/collapse

-   Keep microphone on the right in both modes.
-   Expanded mode supports multiline text.
-   Long messages wrap/grow then scroll within a reasonable maximum
    height.
-   Collapsing preserves text, cursor/selection, attachments, and model.
-   Keyboard must not obscure controls; handle Android IME insets.

### Attachments and voice

Support only types actually processed by backend/provider: - Images,
documents, audio, video where supported. - Camera capture and file
browser. - Cloud selection only with a supported integration.

Show previews, filename/type/size, remove, upload progress, validation,
and errors. Enforce size/MIME restrictions.

For voice: request permission contextually, show recording/transcribing
states, allow cancel/review, never record in background without explicit
action, and handle denial gracefully.

------------------------------------------------------------------------

## 13. App Integration Hub

Categories: - AI Providers - Social Media - Communication -
Productivity - Project Management - CRM - Database - Cloud Storage -
Developer Tools - E-commerce - Payments - Marketing - Calendar &
Booking - Documents - Custom API

Potential catalog: - Gmail, Google Drive, Google Sheets, Google
Calendar. - Slack, Discord, Telegram. - Notion, Jira, Linear, GitHub. -
HubSpot, Stripe, Shopify, Zendesk. - Typeform, DocuSign, PostgreSQL, AWS
S3. - Custom HTTP/API.

Each catalog item must clearly show Available, Connected, Needs Setup,
Reconnect Required, or Unsupported/Not Yet Available. A catalog entry is
not proof that its operations work.

### Secure connection flow

-   Select app.
-   Explain requested permissions.
-   Start official OAuth where available.
-   Use secure state and PKCE where appropriate.
-   Complete authorization.
-   Select account/page/workspace.
-   Display granted scopes.
-   Verify connection on backend.
-   Store tokens securely on backend.
-   Return safe connection metadata.
-   Test connection.
-   Reconnect, review permissions, disconnect/revoke.

Support multiple accounts where provider permits. Show account
identity/type, health, granted permissions, last verification,
reconnect, test, and disconnect.

Never store OAuth client secrets or refresh tokens in plain Android
preferences.

------------------------------------------------------------------------

## 14. Social media

Potential platforms: - Instagram - Facebook - YouTube - TikTok - X -
LinkedIn - Pinterest - Reddit - Threads

Use official authorization and scopes. Select account/page/channel,
validate on backend, securely store tokens, and show safe metadata.

Expose only actions supported by the provider's official API and granted
permissions: - Create draft. - Upload supported media. - Generate/edit
captions with AI. - Schedule where supported. - Publish where
supported. - Retrieve publishing status. - View history. -
Reconnect/disconnect.

Document API limitations, account-type requirements, app-review
requirements, rate limits, and permission restrictions. Do not promise
unsupported operations.

------------------------------------------------------------------------

## 15. Approval management

Implement three modes:

### Human Approval

Pause workflow, create request, notify authorized reviewer, show
action/context/affected account, approve/reject/request changes,
comments, reviewer/time, expiry/reminders, audit history, and safe
resume.

### Auto Approval

Only user-configured rules. Scope by workflow, app, account, action,
schedule, and limits. Restrict to eligible low-risk operations. Provide
summary, preview, disable/revoke, and audit log.

AI must never silently create or broaden auto-approval rules.

### Conditional Approval

Evaluate configured conditions. Auto-approve only eligible actions;
route uncertain/high-risk actions to human review; reject policy
violations; explain each decision.

Payments, deletion, bulk actions, external messages, and other
high-impact tasks require explicit authorization and safeguards.

------------------------------------------------------------------------

## 16. Error management and recovery

Error types: - Connection - Authentication - Missing information -
Invalid data - API response - Timeout - Permission - Logic - Data
mapping - Rate limit - Server - Code - Trigger - AI provider/model

Show plain-language summary, workflow/failed step, timestamp,
category/severity, sanitized technical details, likely cause, retry
eligibility, history, and logs.

### Fix Automatically with AI

-   Diagnose using evidence.
-   Propose a specific change.
-   Show before/after.
-   Test safely where possible.
-   Ask approval before production modification.
-   Apply only accepted changes.
-   Retry with bounded attempts.
-   Record change and outcome.

### Fix Manually

-   Open exact failed node.
-   Highlight invalid/missing fields.
-   Provide full configuration access.
-   Show sanitized logs and I/O.
-   Allow correction, test, and safe retry.

Never create infinite retry loops. Preserve original configuration and
execution evidence. Pause repeated critical failures.

------------------------------------------------------------------------

## 17. Chrome --- two distinct modes

Do not mix AI automation composer into the normal browser homepage.

### Browsing Mode

Build a familiar mobile Chrome-like browser: - New-tab/homepage. -
Address/search bar and voice search. - Suggestions where supported. -
Shortcuts, recently visited, bookmarks. - Tab count and tab switcher. -
New tab. - Incognito only if safely supported. - History, downloads,
share, find in page. - Translate where supported. - Desktop site. -
Privacy/security, site settings, clear browsing data. - Customize
homepage, settings, help.

Tapping Chrome opens the homepage, not an arbitrary example website.
Opening a URL transitions to browser content. Respect cookies,
permissions, downloads, and browser security.

### AI Automation Mode

Separate workspace: - Task input. - AI understanding and action plan. -
Permission summary. - Browser session. - Action progress. -
Pause/stop. - Evidence/screenshots where supported. - Extracted
information. - Result, errors, recovery, history.

Plan first, request permissions/confirmation as needed, execute
supported actions, show progress, stop on unexpected high-risk
conditions, and return evidence. Never silently submit forms, send
messages, purchase, delete, or perform sensitive actions.

------------------------------------------------------------------------

## 18. Workspace and organization

Support where implemented: - Workspace switcher/profile. - Members,
roles, permissions. - Projects, folders, workflow organization. - Shared
workflows. - Activity history. - Workspace settings.

If a left drawer exists, items expand/collapse on tap, hierarchy remains
clear, and the drawer does not unnecessarily duplicate global
navigation.

------------------------------------------------------------------------

## 19. Notifications

Support notifications for: - Workflow success/failure. - Approval
requests. - Integration disconnection. - API/provider errors. - AI usage
alerts. - Scheduled events. - Security events. - System notices.

Include read/unread, history, deep links, category preferences, Android
permission handling, and quiet hours where supported. Do not expose
secrets or sensitive payloads in previews.

------------------------------------------------------------------------

## 20. Settings, account, and Theme Studio

Account: - Profile and account details. - Password/security. - Active
sessions/devices. - Sign out. - Delete account with safeguards.

Workspace: - Details, members, roles, permissions, data settings.

Preferences: - Theme, language, notifications, accessibility, privacy,
export, deletion.

Theme Studio: - Dark/light/system. - Approved color presets. - Accent
selection. - Corner radius. - Preview and reset.

Default LWflow appearance is the agreed dark premium violet/blue theme.

------------------------------------------------------------------------

## 21. Security and privacy

Implement security in architecture, not just UI: - Secure authentication
and server-side authorization. - Workspace isolation. - Encrypted
credentials. - OAuth state/PKCE where appropriate. - Secret redaction. -
Least-privilege tool permissions. - Audit trail. - Rate limiting. - Safe
URL validation for browser automation. - Input/file validation. - Secure
sessions. - Data retention/export/deletion controls. - No secrets in
logs, analytics, crash reports, or client-visible errors.

Require confirmation for sensitive/high-impact operations.

------------------------------------------------------------------------

## 22. Billing and usage

If subscription functionality is included: - Current plan and limits. -
Workflow execution and AI usage. - Integration limits. - Billing history
and payment status. - Upgrade/downgrade/cancel.

Use real billing integration and server-side entitlement checks. Never
show fake prices or payment status.

------------------------------------------------------------------------

## 23. Help and documentation

Provide: - Getting started. - Workflow tutorials. - Node
documentation. - AI setup and provider guides. - Integration guides. -
Chrome help. - Approval explanations. - Error troubleshooting. - FAQs
and support.

Make help contextual to the current screen/node.

------------------------------------------------------------------------

## 24. Universal UI states and accessibility

Every screen must handle: - Initial loading and refresh. - Empty and
partial data. - Offline/server error. - Permission denied/auth
expired. - Not connected/connecting/connected/reconnecting. -
Disabled/read-only. - Saving/saved. - Validation error. - Destructive
confirmation.

Accessibility: - Sufficient contrast. - Screen-reader labels and logical
focus. - Android-sized touch targets. - Dynamic font scaling. - Status
not conveyed by color alone. - Accessible dialogs/sheets. - Keyboard/IME
support. - Telugu fallback fonts.

Responsive support: - Small and large phones. - Tablets where
supported. - Landscape where sensible. - System bars/safe areas. -
Gesture navigation and keyboard insets.

------------------------------------------------------------------------

## 25. Backend and runtime verification

Inspect and reuse existing backend modules. Potential capabilities
include: - Authentication/workspaces. - Users/roles/permissions. -
Credential vault. - Integration catalog/provider adapters. - OAuth
callbacks/token refresh. - AI provider registry/routing. - MCP
registry/tool permissions. - Workflow definitions/versions. - Node
schemas/registry. - Workflow validation/execution. -
Queue/workers/scheduler/webhooks. - Approval lifecycle. - Execution
logs/results. - Browser automation. - Notifications. - Usage
metering/audit events.

Verify with source and tests: - Graph branching, loops, joins, retries,
pause/resume. - Real provider API calls. - Real secure OAuth exchange. -
Real social publishing for each supported provider/account. - Browser
actions---not just page text extraction. - Durable approval and
execution resume. - Persistent scheduling. - Data persistence across
restarts. - Authorization on sensitive endpoints.

Never replace missing runtime capabilities with fake UI success.

------------------------------------------------------------------------

## 26. Implementation phases

Keep the project buildable after each phase.

0.  **Audit and baseline:** inspect repository, map screens/routes,
    identify capabilities/gaps, run available baseline checks.
1.  **Global visual foundation:** tokens, glass components, typography,
    buttons, inputs, cards, icons, status chips, dialogs, bottom
    navigation, UI states.
2.  **App shell and Home:** exact five destinations, dashboard,
    workspace, notifications, responsive behavior.
3.  **Workflows and builder:** list, search/filter, canvas, node
    library, editor controls, save/validate/test/execute.
4.  **Universal node inspector:** Setup/Options/Test/Results/Help, AI
    field icons, connections, Delete/Reset/Apply.
5.  **AI screen and model connection:** standalone AI screen, connection
    status, feature cards, management panel, provider selection, secure
    credentials, test, default/fallback.
6.  **AI creator and agents:** composer, prompt enhancement,
    attachments/voice, workflow planning, agent setup, tool permissions,
    execution assistant.
7.  **App Integration:** catalog, OAuth, connected-account management,
    social connections, real provider actions.
8.  **Chrome:** browsing homepage, tabs/bookmarks/history/downloads,
    separate AI automation mode and permissions.
9.  **Approvals/errors/analytics:** approval modes, pause/resume, error
    center, AI fixes, usage analytics.
10. **Settings/security/polish:** workspace, account, theme,
    notifications, billing if supported, help, accessibility,
    performance, regression tests.

------------------------------------------------------------------------

## 27. Definition of done

A screen is not complete just because it looks attractive. Verify: 1. It
follows the design system. 2. Navigation works. 3. Controls have
meaningful actions. 4. Loading/empty/error/success states exist. 5. Data
comes from the correct source. 6. Forms validate. 7. Permissions are
respected. 8. Sensitive data is protected. 9. State survives expected
lifecycle events. 10. Accessibility is acceptable. 11. No overflow on
supported screen sizes. 12. Critical paths are tested.

For every integration verify real authentication, correct scopes, secure
credentials, real test operation, error handling, disconnect/revoke, and
documented provider limits.

For every workflow capability verify schema, registration, validation,
runtime handler, correct I/O, logs, safe retries/errors, and tests.

------------------------------------------------------------------------

## 28. Required deliverables

At completion provide: 1. Updated Android source. 2. Backend source
changes only where necessary and in scope. 3. Reusable UI/design system.
4. Implemented screens/navigation. 5. Provider/integration status. 6.
Database/API changes and migration notes. 7. Tests and actual results.
8. Build command and exact outcome. 9. Known limitations/unimplemented
items. 10. Updated project ZIP when requested or appropriate.

Report status honestly in a table:

  -----------------------------------------------------------------------
  Area              UI status         Backend status    Test status
  ----------------- ----------------- ----------------- -----------------
  Home              Implemented /     Actual status     Actual status
                    Partial / Not                       
                    started                             

  Workflows         Implemented /     Actual status     Actual status
                    Partial / Not                       
                    started                             

  AI                Implemented /     Actual status     Actual status
                    Partial / Not                       
                    started                             

  App Integration   Implemented /     Actual status     Actual status
                    Partial / Not                       
                    started                             

  Chrome            Implemented /     Actual status     Actual status
                    Partial / Not                       
                    started                             
  -----------------------------------------------------------------------

------------------------------------------------------------------------

## 29. Final design acceptance criteria

The complete app must feel like one cohesive LWflow product: -
Consistent midnight navy backgrounds. - Consistent violet/blue accent
system. - Consistent glass cards, icons, typography, buttons, corners,
spacing, and motion. - Consistent status colors and semantics. - No
random one-off screen styles. - No unnecessary top tabs. - AI screen
matches the supplied standalone AI reference composition. - Node
inspector uses the universal structure with node-specific fields. -
Chrome browsing and AI automation remain distinct. - UI connects to real
supported behavior.

Build LWflow as a dependable, secure, professional Android
work-automation product---not merely a beautiful concept screen.

------------------------------------------------------------------------

## 30. Final instructions to the coding agent

Start by auditing the repository. Do not ask the product owner to make
technical decisions that can be resolved by inspecting code and these
requirements.

Make professional engineering decisions, but never invent credentials,
provider access, API endpoints, production data, or successful runtime
behavior.

When an external API key is missing: - Build the secure connection UI. -
Implement the backend integration boundary. - Show "Not Connected /
Setup Required". - Explain which provider credential is needed. - Never
insert a fake key or claim connection success.

When a feature is blocked by missing credentials, provider access,
approval, or unsupported API capability: - Implement safe UI and
integration boundaries. - Document the exact blocker. - Keep unsupported
actions disabled or clearly marked. - Continue independent work.

Prioritize correctness, visual consistency, security, maintainability,
and honest implementation status over rushing to mark every feature
complete.
