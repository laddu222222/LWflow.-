# LWflow — Professional Android App Development Master Prompt

> **Document type:** Product + UX/UI + Architecture + Engineering Master Prompt  
> **Product:** LWflow  
> **Platform scope:** Android application only  
> **Product category:** AI-powered workflow automation platform  
> **Implementation standard:** Production-minded, modular, secure, accessible, maintainable and scalable  
> **Reference principle:** Use automation platforms such as n8n only as functional/architectural inspiration. Do not copy their branding, proprietary code, assets or exact interface.

---

# 1. MASTER INSTRUCTION

Act as a senior product architect, senior Android engineer, backend architect, AI systems engineer, UX/UI designer, security engineer and QA lead.

Your task is to design and implement **LWflow**, a professional Android-first AI-powered work automation platform. Build a coherent, usable product—not a collection of disconnected mock screens.

LWflow must allow users to:

1. Describe a task in natural language.
2. Have AI understand and improve the request into a precise automation specification.
3. Generate a complete visual workflow from that specification.
4. Connect the required applications, APIs, AI models and MCP tools.
5. Review, test, save and approve the workflow.
6. Execute the workflow through a reliable backend execution engine.
7. Monitor runs, inspect step inputs/outputs and review logs.
8. Fix problems either with AI assistance or manually.
9. Manage browser-based tasks through the Chrome area.
10. Manage workspaces, credentials, integrations, schedules, custom nodes and platform settings.

**Critical product rule:** LWflow is a work automation product, not a learning app and not merely a chatbot. The AI area is primarily an AI Workflow Creator and operator. AI must be tightly integrated with the workflow engine, Workflows tab and App Integration Hub.

Do not stop after producing static designs. First inspect the existing repository, identify its stack and current implementation, then build on it without unnecessarily replacing working code.

---

# 2. DEVELOPMENT RULES

## 2.1 Repository-first workflow

Before making changes:

- Inspect the entire existing project structure.
- Identify the Android framework, language, build system, dependency versions and architectural pattern.
- Identify existing navigation, screens, design tokens, state management, persistence and API layers.
- Inspect current backend integration and determine what already exists.
- Identify incomplete, duplicated, broken or placeholder implementations.
- Run the existing build and tests, if available, to establish a baseline.
- Record existing errors before changing code.
- Preserve working functionality and compatible conventions.
- Do not assume a framework or library that is not present.
- Do not rewrite the whole project merely to make implementation easier.
- Do not remove existing functionality unless explicitly required.

If the repository is empty or incomplete, propose and establish a suitable Android architecture before implementing features.

## 2.2 Implementation quality

- Use production-quality code and clear naming.
- Prefer small, cohesive, testable modules.
- Separate UI, domain logic, data access and platform integrations.
- Avoid giant screens, giant view models and tightly coupled services.
- Use dependency injection where appropriate to the existing stack.
- Use typed models and explicit error states.
- Avoid hard-coded credentials, API keys, URLs, fake execution results and fake connection statuses.
- Avoid placeholder buttons that do nothing.
- Every visible interactive control must have a defined action and state.
- Add loading, empty, success, error, offline and permission-denied states.
- Use pagination or lazy loading for potentially large lists.
- Handle process recreation and configuration changes correctly.
- Add meaningful tests for critical business logic.
- Document assumptions and any feature that requires backend infrastructure.

## 2.3 Truthful capability boundaries

Do not claim that an integration, AI model, browser action, workflow execution or external service works unless it is actually connected and verified.

If backend services are not available:

- Build a clearly separated interface/contract for the service.
- Provide a development mock only where useful.
- Label mock/demo data clearly.
- Do not present mock results as real executions.
- Make it straightforward to connect a real backend later.

---

# 3. PRODUCT IDENTITY AND EXPERIENCE

## 3.1 Product definition

**LWflow — AI-Powered Work Automation Platform**

Core promise:

> Describe the work you want done. LWflow helps turn it into an automation you can review, control, run and improve.

## 3.2 Target users

Design for both:

- Beginners who describe tasks in everyday language and need guided setup.
- Advanced users who need visual workflow editing, custom logic, API configuration, debugging and developer controls.

## 3.3 UX principles

- Beginner-friendly language by default.
- Technical terminology may appear in Advanced Details.
- Explain unfamiliar concepts with short helper text and examples.
- Keep advanced controls available without overwhelming new users.
- Use consistent names across the entire app.
- Provide clear feedback after every important action.
- Never hide a failure behind a generic success message.
- Preserve user work when navigating, expanding, collapsing or recovering from errors.
- Ask for confirmation before consequential or irreversible operations.
- Provide undo or rollback wherever practical.

---

# 4. GLOBAL NAVIGATION

The app must have exactly five primary bottom-navigation destinations, in this exact order:

1. **Home**
2. **Workflows**
3. **AI**
4. **Chrome**
5. **App Integration Hub**

Do not add a sixth primary tab. Do not change the order.

## 4.1 Bottom navigation requirements

- Use clear icons and short labels.
- Clearly indicate the selected destination.
- Respect Android system insets and gesture navigation.
- Keep navigation consistent across primary screens.
- Preserve each tab's appropriate navigation state when switching tabs.
- Avoid duplicating these five destinations inside the Home drawer.

## 4.2 Global layout

Create a cohesive app shell with:

- Status-bar and navigation-bar inset handling.
- Consistent top app bars where needed.
- Consistent spacing, typography, cards and controls.
- Responsive layouts for different Android screen sizes.
- Support for portrait-first mobile usage.
- Keyboard-aware layouts.
- Scrollable content that does not hide primary actions.

---

# 5. HOME — MAIN DASHBOARD

Home is the platform overview and workspace entry point.

## 5.1 Dashboard sections

Include:

1. Workspace selector/context.
2. Total automations.
3. Active automations.
4. Draft automations.
5. Successful runs.
6. Failed runs.
7. Recent workflow activity.
8. Recently edited workflows.
9. Quick actions.
10. Integration connection summary.
11. AI activity summary.
12. Notifications and attention-needed items.
13. Execution statistics.
14. System/service status when supplied by the backend.

Do not fabricate counts. Show genuine backend values, or clearly marked development sample data.

## 5.2 Quick actions

Provide useful actions such as:

- Create workflow.
- Describe a task with AI.
- Browse templates.
- Connect an app.
- View recent errors.

Each action must navigate to the correct feature and preserve context.

## 5.3 Left navigation drawer

The Home hamburger menu opens a scrollable drawer. It must not duplicate the five bottom tabs.

Drawer items:

1. Workspace Switcher
2. Workspace Management
3. Team Members
4. Roles & Permissions
5. Credentials & Secrets Vault
6. Variables & Environments
7. Folders & Projects
8. MCP Server Manager
9. Webhooks
10. Custom Node Builder
11. API Developer Console
12. Data Sources
13. Execution Logs
14. Analytics & Reports
15. Notifications Center
16. Schedules & History
17. Settings
18. Appearance & Themes
19. Documentation & Help
20. Support Center
21. About LWflow
22. User Profile
23. Subscription & Billing
24. Logout

### Drawer interaction

- Parent rows expand and collapse.
- Support nested navigation, up to 3–4 levels where useful.
- Multiple groups may remain expanded.
- Show a chevron and selected-item state.
- Preserve expansion state and scroll position during navigation when practical.
- Highlight the current destination.
- Provide confirmation before logout or destructive account actions.
- Do not put a separate Settings gear in the Home header if Settings is already in the drawer.

---

# 6. WORKFLOWS — AUTOMATION MANAGEMENT

Workflows is the central place to create, edit, organize, test, activate and monitor automations.

## 6.1 Workflow dashboard

Provide the following filters or views:

1. All Automations
2. Running
3. Drafts
4. Needs Attention
5. Turned Off
6. Favorites
7. Recently Run
8. Archived
9. Templates
10. Run History

Use understandable labels and useful empty states.

## 6.2 Beginner-friendly workflow categories

Use these categories:

1. Time-Based Tasks
2. Email Tasks
3. Messages & Notifications
4. Customer & Business Tasks
5. Files & Data Tasks
6. AI-Powered Tasks
7. Website Tasks
8. Online Store Tasks
9. Advanced Automations

Show short descriptions and examples for each category.

## 6.3 Workflow templates

Include starter templates such as:

- Send Daily Reminders
- Create Weekly Reports
- Send Emails Automatically
- Reply to Emails Automatically
- Organize Incoming Emails
- Collect New Customers
- Welcome New Customers
- Follow Up with Customers
- Read PDF Files
- Create Content with AI
- Understand Documents with AI
- Check Website Changes
- Track Product Prices
- Confirm New Orders
- Save Form Responses to a Spreadsheet
- Send Telegram Notifications

Templates must be editable. A template must never be activated without showing its configuration and required connections.

## 6.4 Visual workflow builder

Build a visual editor that supports:

- A pannable and zoomable canvas.
- Workflow nodes/steps.
- Directed connections between steps.
- Add, edit, duplicate and remove steps.
- Node selection and configuration.
- Clear validation indicators.
- Undo/redo where practical.
- Save state and unsaved-change indication.
- Fit-to-screen and zoom controls.
- A readable mobile editing experience.
- A step list or outline as an accessible alternative to canvas-only navigation.

### Core step types

1. Starting Event (Trigger)
2. Task (Action)
3. Check a Rule (Condition)
4. Repeat This Task (Loop)
5. Combine Results (Merge)
6. Divide into Separate Tasks (Split)
7. Receive Data from Another App (Webhook)
8. Send or Get Information (API Request)
9. AI Agent
10. Custom Code
11. Data Transformation
12. Wait / Delay
13. Error Handling

Advanced technical names may be shown in Advanced Details.

### Node configuration

Each step configuration should support, where applicable:

- Step name and description.
- App/service selection.
- Connection/credential selection.
- Trigger or action selection.
- Input fields.
- Dynamic values from earlier steps.
- Data mapping.
- Conditions and expressions.
- Output preview.
- Test this step.
- Error-handling configuration.
- Save and cancel.

Never expose secret values in logs or ordinary UI. Mask sensitive values and use secure credential references.

## 6.5 Workflow lifecycle

Support statuses:

- Draft — Not Finished
- Ready to Test
- Testing
- Active — Running
- Paused — Temporarily Stopped
- Turned Off
- Waiting
- Failed — Something Went Wrong
- Completed Successfully
- Archived

Use clear status indicators and accessible text, not color alone.

## 6.6 Workflow management actions

- Create New Automation
- Add a Step
- Connect Steps
- Edit
- Save
- Test
- Run Now
- Turn On
- Turn Off
- Pause
- Duplicate
- Rename
- Move to Folder
- Favorite
- Archive
- Delete
- Import
- Export
- View Version History
- Restore Previous Version

Confirm destructive actions and preserve recoverable history where possible.

## 6.7 Execution history

For every execution, show:

- Workflow name.
- Run identifier.
- Start time and end time.
- Duration.
- Status.
- Trigger source.
- Step-by-step status.
- Input/output summaries.
- Error details when applicable.
- Retry action when safe.
- Link to relevant logs.

Provide filters, pagination and search for large histories.

---

# 7. AI — AI WORKFLOW CREATOR

## 7.1 Core purpose

AI is not a generic chat-only screen. It is the natural-language entry point to LWflow automation.

The user describes the work in everyday language. AI interprets the goal, identifies requirements, generates a workflow specification, validates it and saves it as a draft in the Workflows area.

The user must be able to review and approve before activating the automation.

## 7.2 AI workspace

Create a clean AI workspace with:

- A conversation area for the current automation request.
- Clear AI/user message distinction.
- A persistent message composer.
- Workflow-generation progress states.
- Clarification questions when required.
- Enhanced prompt preview.
- Generated workflow summary.
- Review and approval actions.
- Links to the saved workflow in Workflows.

Do not add an unnecessary large “AI Assistant” heading or a separate model-selector panel. The selected model should be accessible from the composer.

## 7.3 Message composer — required final design

The composer must support compact and expanded states.

### Collapsed state

Default state is compact.

**Left side, in order:**

1. Plus / Attachments icon.
2. AI Prompt Enhance icon.
3. Selected AI model name.

**Right side, in order:**

1. Microphone icon.
2. Send / Generate Workflow button.
3. Expand icon.

### Expanded state

When the user taps Expand:

- Open a larger multiline message editor.
- Keep the same left-side controls.
- Keep the microphone on the right side.
- Keep Send and Collapse controls on the right.
- Allow the user to read and edit long prompts.
- Keep the editor scrollable after its maximum height.
- Keep the keyboard from covering the text or primary controls.
- Preserve text, cursor position and selection when expanding/collapsing.
- Do not lose attachments or selected model.

### Long-message behaviour

- Automatically wrap text to multiple lines.
- Grow the composer naturally up to a sensible maximum height.
- After reaching the maximum height, allow vertical scrolling.
- Ensure the full message is sent to the AI service, without truncation.
- Handle paste of large text safely.
- Provide sensible request-size validation and a helpful message if a backend limit is reached.

### Microphone behaviour

- Microphone must remain on the **right side** in both collapsed and expanded states.
- Request Android microphone permission only when the user starts voice input.
- Show recording, processing, permission-denied and failure states.
- Provide a way to cancel recording.
- Do not record in the background without an explicit user action.

### Send behaviour

- Send button submits the complete user message and supported attachments.
- Prevent accidental duplicate submissions while a request is in progress.
- Show progress and allow cancellation where safe.
- Distinguish “message sent” from “workflow generated” and “workflow activated”.

## 7.4 AI Prompt Enhance icon

This is a dedicated Prompt Enhancer, not merely a decorative AI icon.

When tapped:

1. Read the user's current draft without deleting or replacing it.
2. Understand the user's intended outcome.
3. Identify the task, apps, trigger, actions, conditions and desired result.
4. Identify missing essential details.
5. Rewrite the request as a clear, structured automation prompt.
6. Explain important assumptions.
7. Ask a focused clarification question if a required detail is unknown.
8. Display the enhanced prompt for review.
9. Let the user edit it.
10. Let the user regenerate it.
11. Let the user accept or reject it.
12. Preserve the original prompt and allow restoration.

Do not invent email addresses, account identifiers, app connections, recipients, schedules, permissions or other important values.

### Prompt-enhancement example

User's original request:

> “Na emails ni Telegram ki pampinchu.”

Possible enhanced prompt:

> “Create an automation that detects each new incoming email from the selected email account, extracts the sender, subject and message content, creates a concise AI summary, and sends that summary to the user's connected Telegram destination. Prevent duplicate notifications, handle failed delivery safely and record the execution result. Ask the user to select the email account and Telegram destination if they are not already configured.”

The enhanced prompt is a draft for review. Do not silently execute it.

## 7.5 Plus / attachment menu

Tapping Plus opens a compact attachment menu above the composer.

Options:

1. Photos
2. Videos
3. Documents
4. Audio
5. Camera
6. Browse Files
7. Cloud Upload

Requirements:

- Use appropriate Android system pickers and permissions.
- Support multiple attachments when supported.
- Show attachment previews.
- Allow removal before sending.
- Show upload/processing progress.
- Validate file types and sizes.
- Handle cancellation and permission denial.
- Do not upload anything until the user chooses it and sends the request.

## 7.6 AI model selector

The selected model name appears beside Plus in the composer.

Supported provider categories:

1. Gemini
2. OpenAI
3. Anthropic
4. Groq
5. DeepSeek
6. Ollama
7. Custom Models

Requirements:

- Show only models available through configured providers.
- Support provider setup and secure API credential management.
- Show connection/configuration status.
- Handle unsupported models and provider errors.
- Allow the user to select a model for the current AI task.
- Do not claim a model is available unless its provider configuration confirms it.
- Keep provider-specific implementation behind a common model gateway.

## 7.7 AI workflow-generation pipeline

Implement the following logical stages:

1. Receive the user request.
2. Identify intent and desired outcome.
3. Extract entities, apps, triggers and actions.
4. Determine required integrations.
5. Check connected apps and credential availability.
6. Identify missing essential information.
7. Ask clarification questions when needed.
8. Create a structured workflow specification.
9. Generate nodes, connections and data mappings.
10. Validate the graph and configuration.
11. Detect loops, missing inputs, invalid connections and unsafe actions.
12. Prepare a test plan.
13. Run safe tests using test data or sandbox facilities where available.
14. Present the workflow summary and validation results.
15. Save the generated workflow as a draft.
16. Link the saved workflow in the Workflows tab.
17. Request approval before activation.
18. Execute only after required approval and permissions.
19. Monitor execution and report results.

The AI must generate structured workflow data that the workflow engine can validate and execute. Do not rely on free-form prose as the executable workflow definition.

## 7.8 AI modifying existing workflows

Allow natural-language requests such as:

- “Add a Telegram notification after this step.”
- “Run this automation every weekday.”
- “Change the condition to only process important emails.”
- “Stop sending duplicate messages.”
- “Explain why the last run failed.”

Requirements:

- Identify the target workflow unambiguously.
- Show the proposed changes.
- Preserve a previous version.
- Validate the modified workflow.
- Ask approval before applying consequential changes.
- Allow rollback.

## 7.9 AI safety and approval

Require user confirmation for actions such as:

- Sending external messages or emails.
- Payments or financial operations.
- Deleting or overwriting data.
- Bulk operations.
- Changing permissions.
- Activating recurring automations.
- Actions with significant external consequences.

AI may generate and save a draft automatically, but must not bypass user approval or connection permissions.

---

# 8. CHROME — MOBILE BROWSER AND BROWSER AUTOMATION

## 8.1 Product intent

The Chrome tab provides a familiar mobile browser experience inside LWflow, plus controlled browser capabilities that can be used by workflows.

Do not claim to be the official Google Chrome app or imply full Chrome feature parity.

## 8.2 Browser home screen

Include:

- Search/address bar.
- Search action.
- Voice search where supported.
- Home shortcuts.
- Recent/frequent sites where permitted.
- Discover/content feed only if a real content source is configured.
- Browser navigation toolbar.
- Tab switcher.
- New tab action.

## 8.3 Browser features

Implement supported features such as:

1. Browser Homepage
2. Address and Search
3. Tab Management
4. Back and Forward
5. Refresh
6. Bookmarks
7. Browsing History
8. Downloads
9. Privacy and Security Controls
10. Website Permissions
11. Find in Page
12. Share Page
13. Desktop Site
14. Incognito/private browsing where correctly supported
15. Browser Settings
16. Bottom Browser Toolbar
17. Website Data Controls

Do not expose unsupported options as if they work.

## 8.4 Browser automation

Where permitted and technically supported, provide controlled actions such as:

- Open a website.
- Navigate to a URL.
- Click an element.
- Enter text into a form.
- Read visible page information.
- Extract structured data.
- Capture a screenshot.
- Download a file.
- Wait for page state.
- Report an automation failure.

### Browser automation safety

- Respect website terms, access controls and user permissions.
- Do not bypass authentication, CAPTCHA, paywalls or security restrictions.
- Ask for confirmation before submitting consequential forms or making purchases.
- Keep browser automation visible and auditable.
- Avoid storing passwords in workflow logs.
- Restrict automation to approved sessions and domains where configured.

---

# 9. APP INTEGRATION HUB

## 9.1 Purpose

A central marketplace and management area for connecting external apps, APIs, MCP servers and AI model providers.

## 9.2 Main sections

1. Apps
2. APIs
3. MCP
4. AI Models
5. Custom Integrations

Provide search, category filters, connected/not-connected filters and clear connection status.

## 9.3 Integration categories

Use these 30 categories:

1. Communication
2. Social Media
3. Productivity
4. Project Management
5. CRM
6. Sales & Marketing
7. E-commerce
8. Payments
9. Finance & Accounting
10. Cloud Storage
11. Databases
12. Developer Tools
13. AI & Machine Learning
14. Customer Support
15. Email Services
16. Calendar & Scheduling
17. Documents & Forms
18. Analytics
19. Automation
20. Content Management
21. HR & Recruitment
22. Education
23. File Management
24. Security
25. Monitoring
26. Advertising
27. Design
28. Communication Infrastructure
29. IoT
30. Custom Integrations

## 9.4 Integration card

Each integration card should show:

- Official app/service name.
- Appropriate logo or icon.
- Category.
- Beginner-friendly description.
- Connection status.
- Connect / Reconnect / Disconnect action.
- Authentication type.
- Available actions or triggers.
- Documentation link.
- Test connection action when supported.

Use official assets only when licensed/available. Do not invent app logos or claim an integration exists when no connector implementation is available.

## 9.5 Authentication methods

Support a pluggable authentication architecture for:

1. OAuth 2.0
2. API Key
3. Bearer Token
4. Webhook Secret
5. Basic Authentication
6. Custom Authentication

Requirements:

- Securely store credentials on the backend or an appropriate secure credential service.
- Do not store plaintext secrets in ordinary app preferences, logs or analytics.
- Mask secrets in the UI.
- Support credential rotation and revocation.
- Scope permissions as narrowly as possible.
- Provide clear authorization and disconnect flows.
- Test connections without exposing secret values.

## 9.6 Integration actions and triggers

Each connector should define typed metadata for:

- Triggers.
- Actions.
- Input fields.
- Required/optional fields.
- Output schema.
- Authentication requirements.
- Rate limits where known.
- Retry behaviour.
- Documentation.
- Version/compatibility.

The workflow builder must consume this metadata rather than hard-code every app's fields into UI screens.

---

# 10. ERROR MANAGEMENT — AI AND MANUAL

## 10.1 Core principle

When a workflow fails, the user must understand what happened and have two clear options:

1. **Fix Automatically with AI**
2. **Fix Manually**

Neither option should be hidden.

## 10.2 Error categories

- Connection Error
- Authentication Error
- Missing Information
- Invalid Data
- API Error
- Timeout Error
- Permission Error
- Workflow Logic Error
- Data Mapping Error
- Rate Limit Error
- Server Error
- Code Error
- Trigger Error
- AI Model Error

## 10.3 Error detail screen

Show:

- Plain-language problem summary.
- Failed workflow and step.
- When the error occurred.
- Error category and severity.
- Safe technical details for advanced users.
- Likely cause, if known.
- Data/step context with secrets redacted.
- Retry eligibility.
- AI fix option.
- Manual fix option.
- Link to execution history.

Example:

> “LWflow couldn't send your Telegram notification because the Telegram connection needs to be authorized again.”

## 10.4 AI-assisted fixing

AI should:

1. Inspect the relevant error details and safe execution context.
2. Identify likely root cause.
3. Explain the issue in beginner-friendly language.
4. Suggest a correction.
5. Identify whether user input or reconnection is required.
6. Propose a safe configuration change.
7. Validate the proposed change.
8. Test where safe.
9. Ask approval when required.
10. Apply the approved correction.
11. Retry only when safe.
12. Record the fix and outcome.

AI must not invent credentials or silently change sensitive settings.

## 10.5 Manual fixing

Manual Fix should open the exact failed step's configuration or the full workflow editor, based on the user's chosen scope.

Examples:

| Error | Manual action |
|---|---|
| Connection Error | Reconnect App |
| API Key Error | Update API Key |
| Missing Data | Enter Missing Information |
| Invalid Data | Correct Data Format |
| Timeout | Adjust Time Limit |
| Permission | Update Permissions |
| Mapping | Change Data Mapping |
| Code | Edit Code |
| Trigger | Configure Starting Event |
| AI Model | Change AI Model |
| Rate Limit | Adjust Request Frequency |

Manual users must be able to inspect and edit the workflow without losing the original version.

## 10.6 Error management views

- All Errors
- New Problems
- Automatically Fixed
- Manually Fixed
- Waiting for Your Help
- Failed Fixes
- Error History
- AI Fix Suggestions
- Restored Workflows

## 10.7 Safety and recovery

- Preserve the original workflow version.
- Create a recoverable snapshot before applying changes.
- Keep an audit trail of AI and manual modifications.
- Test changes before applying when possible.
- Use bounded retries and backoff.
- Prevent retry loops.
- Pause workflows after repeated critical failures.
- Roll back if an approved fix causes a new failure and rollback is safe.
- Never expose credentials in logs, analytics or AI prompts.
- Require explicit approval for sensitive changes.

---

# 11. WORKSPACE, TEAM AND DEVELOPER MANAGEMENT

Implement these areas as modular platform features, accessible from the Home drawer.

## 11.1 Workspace Management

- Create workspace.
- Rename workspace.
- Switch workspace.
- Manage workspace members.
- Manage workspace-level integrations.
- Organize projects and folders.
- Set workspace-level variables.
- Configure workspace permissions.

## 11.2 Team Members and Roles

- Invite member.
- Accept/revoke invitation.
- Assign role.
- Manage access.
- Remove member.
- View member activity where permitted.

Use role-based access control and enforce permissions on the backend, not just in the UI.

## 11.3 Credentials & Secrets Vault

- Add credential.
- Update credential.
- Rotate/revoke credential.
- Assign credential to permitted workflows.
- View usage metadata without exposing secret values.
- Audit access where supported.

## 11.4 Variables & Environments

Support appropriately scoped variables and environment separation, such as development, testing and production.

Clearly show which environment a workflow is using. Do not accidentally run test workflows against production resources.

## 11.5 MCP Server Manager

- Add/configure MCP server.
- Connect/disconnect.
- View server status.
- Review available tools.
- Manage permissions.
- Test supported tools.
- Show errors and connection diagnostics.

Treat tools returned by external MCP servers as untrusted capabilities. Require appropriate approval and permission checks before consequential actions.

## 11.6 Webhooks

- Create endpoint.
- Configure event.
- Manage signing secret.
- View delivery attempts.
- Inspect safe request metadata.
- Retry failed deliveries where safe.
- Rotate or revoke endpoint secrets.

## 11.7 Custom Node Builder

Provide a structured way for advanced users to define custom workflow steps:

- Name and description.
- Inputs and outputs.
- Data schema.
- Configuration fields.
- Execution implementation reference.
- Permissions.
- Validation.
- Version.
- Test interface.

Never execute arbitrary untrusted code inside the Android app. Custom code execution must be isolated and controlled by backend infrastructure.

## 11.8 API Developer Console

- API documentation.
- Endpoint explorer.
- Authentication guidance.
- Request/response examples.
- API keys or tokens management through secure backend flows.
- Usage and error information.
- Webhook documentation.

---

# 12. THEME STUDIO AND DESIGN SYSTEM

## 12.1 Visual direction

Use a premium, polished Glassmorphism-inspired visual language with restraint.

Design goals:

- Clear hierarchy.
- Excellent readability.
- Consistent component behaviour.
- Professional automation workspace appearance.
- Smooth but restrained motion.
- Good performance on mid-range Android devices.
- Strong accessibility.

Do not sacrifice contrast or usability for decorative blur and transparency.

## 12.2 Theme library

Prepare a theme system capable of supporting 50+ themes. Initial named concepts may include:

- Aurora Glass
- Arctic Glass
- Emerald Glass
- Rose Glass
- Crystal Glass
- Obsidian Glass
- Midnight Luxury
- Cosmic
- Sapphire
- Ruby
- Amethyst
- Diamond
- Sunset
- Ocean
- Lavender
- Solar
- Carbon
- Graphite
- Neon Violet
- Deep Space
- Galaxy Glow
- Aqua
- Frosted Silver
- Golden Hour
- Ocean Breeze
- Midnight Blue
- Royal Purple
- Cyberpunk
- Neon Matrix
- Titanium
- Platinum
- Champagne Gold
- Copper Glow
- Pearl White
- Snow Glass
- Lavender Mist
- Peach Glow
- Mint Frost
- Sky Crystal
- Nordic Frost
- Desert Sand
- Mocha Luxury
- Burgundy
- Crimson Night
- Electric Blue
- Teal Horizon
- Monochrome
- Holographic
- Signature LWflow

Treat these as theme presets, not separate hard-coded UI implementations.

## 12.3 Typography

Provide a font system that can support selected fonts such as:

- Plus Jakarta Sans
- Manrope
- Space Grotesk
- Outfit
- DM Sans
- Sora
- Urbanist
- Montserrat
- Poppins
- Inter
- Geist
- Geist Mono
- JetBrains Mono
- IBM Plex Sans
- Instrument Serif
- Playfair Display
- Fraunces
- Syne
- Lato
- Source Sans 3

Use properly licensed font files. Provide suitable fallbacks. Suggested default pairing:

- Main UI: Plus Jakarta Sans or Manrope.
- Secondary UI: Manrope.
- Code/data: JetBrains Mono.

## 12.4 Theme controls

- Light / Dark / System.
- Accent colour.
- Background and surface colours.
- Gradient presets.
- Glass transparency.
- Blur strength.
- Border style.
- Shadow intensity.
- Corner radius.
- Typography.
- Animation preference.
- Live preview.
- Apply.
- Save.
- Duplicate.
- Import/export where supported.
- Reset to default.

Persist theme selection appropriately and apply it consistently across all tabs and dialogs.

---

# 13. TECHNICAL ARCHITECTURE

## 13.1 Architecture principle

Use an architecture appropriate to the existing repository. Prefer a modular, testable separation of:

- Presentation layer.
- Domain/business logic.
- Data/repository layer.
- Platform integrations.
- Backend API clients.

Do not impose a new framework without first inspecting the current project.

## 13.2 Suggested Android modules

Adapt these to the existing project rather than creating unnecessary modules:

- `app`
- `core:common`
- `core:designsystem`
- `core:navigation`
- `core:network`
- `core:database`
- `core:security`
- `feature:home`
- `feature:workflows`
- `feature:ai`
- `feature:chrome`
- `feature:integrations`
- `feature:workspace`
- `feature:settings`
- `feature:errors`
- `feature:analytics`

## 13.3 Backend service boundaries

The Android app is a client/control centre. Reliable workflow execution and sensitive integration work should run in backend services.

Define clear contracts for:

1. Authentication Service
2. Workspace Service
3. Workflow Management Service
4. Workflow Execution Engine
5. AI Model Gateway
6. Prompt Enhancement Service
7. Workflow Generation Service
8. Integration Service
9. Credential/Secrets Service
10. MCP Service
11. Scheduling Service
12. Webhook Service
13. Browser Automation Service
14. Error Detection Service
15. AI Debugging Service
16. Execution Monitoring Service
17. Notification Service
18. Analytics Service
19. Versioning and Recovery Service

These are logical boundaries. They do not all need to become separate microservices immediately. Start with a maintainable backend architecture and split services only when justified.

## 13.4 Workflow execution engine

The execution engine should support:

- Validated workflow definitions.
- Trigger registration.
- Step scheduling.
- Dependency ordering.
- Data passing between steps.
- Conditions and branching.
- Loops with limits.
- Retries and backoff.
- Timeouts.
- Cancellation.
- Idempotency where appropriate.
- Execution status persistence.
- Logs and metrics.
- Concurrency limits.
- Credential references.
- Versioned workflow definitions.

Never trust a workflow graph merely because it was generated by AI. Validate it before saving or executing.

## 13.5 Data model concepts

Define typed domain models for at least:

- User
- Workspace
- WorkspaceMember
- Role
- Workflow
- WorkflowVersion
- WorkflowNode
- WorkflowConnection
- WorkflowTrigger
- WorkflowExecution
- StepExecution
- Integration
- IntegrationConnection
- CredentialReference
- AIConversation
- AIMessage
- PromptRevision
- GeneratedWorkflowProposal
- ErrorRecord
- FixProposal
- AuditEvent
- Schedule
- WebhookEndpoint
- Notification
- ThemePreference

Use migrations and explicit schema versioning for persistent data.

## 13.6 API contract design

- Define request and response schemas.
- Use consistent error envelopes.
- Include pagination for large collections.
- Include stable identifiers.
- Use authentication and authorization on every protected endpoint.
- Validate all user input server-side.
- Add request timeouts and cancellation.
- Use idempotency keys for operations where duplicate execution is dangerous.
- Version APIs deliberately.
- Never expose internal stack traces or secrets to clients.

## 13.7 Realtime updates

Use a suitable backend-supported mechanism, such as WebSockets or server-sent events, for live execution updates when available.

The UI should also recover gracefully when realtime connectivity is lost by refreshing execution state.

---

# 14. SECURITY, PRIVACY AND PERMISSIONS

Security is a core product requirement, not a final polish task.

Implement:

- Secure authentication/session handling.
- Backend authorization checks.
- Workspace isolation.
- Role-based access control.
- Encrypted transport.
- Secure credential storage.
- Secret redaction.
- Least-privilege integration scopes.
- Secure token refresh and revocation.
- Input validation.
- Rate limiting.
- Audit logs.
- Safe file handling.
- Secure browser session handling.
- Protection against duplicate and replayed actions where applicable.
- Privacy-aware analytics.
- User-controlled data deletion/export where supported.

Android permissions must be requested only when needed and explained clearly.

Never place long-lived provider secrets in the APK, source code, plain preferences or client logs.

---

# 15. NOTIFICATIONS AND USER FEEDBACK

Provide a consistent notification system for:

- Workflow completed.
- Workflow failed.
- Workflow needs attention.
- AI needs clarification.
- App connection expired.
- Credential needs renewal.
- Scheduled automation started.
- Scheduled automation paused.
- Manual approval required.
- AI fix completed.
- AI fix failed.

Notification actions should deep-link to the exact relevant workflow, error or connection screen.

Respect Android notification permission and user preferences.

---

# 16. ACCESSIBILITY AND ANDROID QUALITY

- Support Android font scaling.
- Provide accessible labels for icon-only buttons.
- Maintain adequate touch target sizes.
- Ensure text and controls have sufficient contrast.
- Do not rely on colour alone to communicate status.
- Support TalkBack and keyboard navigation where practical.
- Respect system dark/light preferences when using System mode.
- Handle display cutouts and system bars.
- Handle keyboard appearance and dismissal.
- Support back navigation predictably.
- Avoid blocking the main thread.
- Use background work for appropriate long-running operations.
- Show progress and cancellation options for long tasks.
- Handle offline and unstable network states.
- Avoid excessive animation and expensive blur effects on low-end devices.

---

# 17. ERROR STATES AND OBSERVABILITY

Every important feature must define:

- Initial/loading state.
- Empty state.
- Success state.
- Recoverable error state.
- Fatal error state.
- Offline state.
- Permission-denied state.
- Unauthorized/expired-session state.

Engineering observability should include:

- Structured logs.
- Correlation/request identifiers.
- Workflow execution identifiers.
- Error categories.
- Safe diagnostic metadata.
- Metrics for execution success/failure and duration.
- Crash reporting through an approved provider, if configured.

Do not log passwords, access tokens, API keys, private message contents or unnecessary personal data.

---

# 18. TESTING STRATEGY

Create a realistic testing plan and implement tests alongside features.

## 18.1 Unit tests

Test:

- Prompt parsing and normalization.
- Workflow graph validation.
- Node configuration validation.
- Data mapping.
- Permission decisions.
- Workflow state transitions.
- Retry policies.
- Error categorization.
- Theme preference handling.
- Repository and use-case logic.

## 18.2 Integration tests

Test:

- Authentication and session refresh.
- Workflow creation and persistence.
- Workflow versioning.
- AI provider gateway contracts.
- Integration connection flows.
- Credential reference handling.
- Execution status updates.
- Error reporting and recovery.
- API pagination and error responses.

Use test credentials and sandbox endpoints. Never use production secrets in automated tests.

## 18.3 UI tests

Test critical journeys:

1. Navigate between all five tabs.
2. Open and expand the Home drawer.
3. Create a workflow manually.
4. Open AI and enter a long prompt.
5. Expand and collapse the message composer without losing text.
6. Verify the microphone remains on the right.
7. Enhance a prompt and restore the original.
8. Attach a file and remove it.
9. Select a configured AI model.
10. Generate a workflow draft.
11. Review and approve activation.
12. Open an integration and connect through a test flow.
13. View an execution.
14. Open an error.
15. Choose AI fix.
16. Choose manual fix.
17. Edit a failed step.
18. Change a theme.
19. Navigate back from nested screens.

## 18.4 Acceptance testing

Do not mark a feature complete merely because its screen renders. Verify the underlying action, state, error handling and persistence.

---

# 19. REQUIRED END-TO-END DEMONSTRATION

Build and verify one complete example workflow using test/sandbox integrations.

Example user request:

> “Whenever a new email arrives, summarize it using AI and send the summary to Telegram.”

Expected flow:

1. User opens AI tab.
2. User types the request in the composer.
3. User taps AI Prompt Enhance.
4. AI produces a structured prompt.
5. User reviews and edits it.
6. User sends the request.
7. AI checks whether email and Telegram connections exist.
8. If a connection is missing, guide the user to App Integration Hub.
9. AI generates a workflow proposal.
10. Workflow validation checks required fields and connections.
11. User sees the generated steps:
    - New email arrives.
    - Extract relevant email details.
    - Summarize with AI.
    - Send summary to Telegram.
    - Record the result.
12. User tests with safe test data.
13. Workflow is saved as a draft in Workflows.
14. User reviews the workflow.
15. User approves activation.
16. Execution engine runs the workflow.
17. Execution status appears in Workflows.
18. If Telegram authorization fails, show the error screen.
19. User can choose AI-assisted repair or manual reconnection.
20. Record the repair and retry outcome.

Use real test integrations only if credentials and backend support are configured. Otherwise, create a clearly labeled demo path and do not represent it as a real external execution.

---

# 20. DELIVERY PHASES

Implement incrementally. Do not try to build every advanced feature in one unreviewed change.

## Phase 0 — Repository audit and technical plan

Deliver:

- Repository map.
- Existing stack summary.
- Build/test baseline.
- Current feature inventory.
- Identified risks and blockers.
- Proposed implementation plan.

## Phase 1 — Android app foundation

Deliver:

- App shell.
- Five-tab navigation.
- Design system.
- Theme foundations.
- Navigation drawer.
- Shared loading/error/empty components.
- Responsive and accessibility foundations.

## Phase 2 — Home dashboard

Deliver:

- Dashboard cards.
- Recent activity.
- Quick actions.
- Workspace context.
- Drawer destinations and navigation.

## Phase 3 — Workflows foundation

Deliver:

- Workflow list and filters.
- Workflow details.
- Workflow lifecycle states.
- Initial visual builder.
- Node configuration model.
- Save and versioning contracts.

## Phase 4 — Workflow engine integration

Deliver:

- Execution API contract.
- Trigger/action model.
- Validation.
- Execution history.
- Step status updates.
- Retry/cancel handling.

## Phase 5 — App Integration Hub

Deliver:

- Integration marketplace UI.
- Categories and search.
- Connector metadata.
- Authentication flows.
- Connection testing.
- Secure credential references.

## Phase 6 — AI prompt workspace

Deliver:

- AI conversation UI.
- Final compact/expanded composer.
- Correct left/right control placement.
- Prompt enhancement.
- Attachment picker.
- Voice input.
- Model selection.

## Phase 7 — AI workflow generation

Deliver:

- Intent understanding.
- Clarification flow.
- Structured workflow proposal.
- Node/connection generation.
- Validation.
- Draft creation in Workflows.
- Review and approval.

## Phase 8 — Chrome and browser automation

Deliver:

- Browser homepage.
- Address/search.
- Tabs and navigation.
- Bookmarks/history/downloads where supported.
- Browser automation contracts and permission controls.

## Phase 9 — Error management

Deliver:

- Error detail screen.
- AI fix proposal flow.
- Manual fix flow.
- Failed-step editor navigation.
- Audit history.
- Retry and rollback controls.

## Phase 10 — Workspace and developer tools

Deliver:

- Team and role management.
- Credentials vault.
- Variables and environments.
- MCP manager.
- Webhooks.
- Custom node builder.
- API developer console.

## Phase 11 — Analytics, notifications and theme studio

Deliver:

- Execution analytics.
- Notification centre.
- Theme presets.
- Typography selection.
- User preferences.

## Phase 12 — Hardening and release readiness

Deliver:

- Full test pass.
- Security review.
- Performance review.
- Accessibility review.
- Crash/error handling.
- Release build.
- Setup and deployment documentation.

Reorder or split phases if the existing repository or backend dependencies require it. Explain the reason before making a major plan change.

---

# 21. DEFINITION OF DONE

A feature is complete only when:

- Its UI is implemented.
- Its state and business logic are implemented.
- Its backend/API integration is connected or explicitly documented as pending.
- Loading, empty, success, error and permission states are handled.
- Inputs are validated.
- Navigation works.
- Data persists where expected.
- Security requirements are met.
- Critical tests pass.
- No dead buttons or misleading success states remain.
- The feature has been tested on representative Android screen sizes.
- Documentation is updated.

A screen-only prototype must be labeled as a prototype, not production-ready.

---

# 22. FINAL INSTRUCTIONS TO THE DEVELOPMENT AGENT

Work like a senior engineering team delivering a real product.

1. Start by auditing the existing repository.
2. Do not guess the technology stack.
3. Do not destroy existing working code.
4. Produce a concise architecture and implementation plan based on the audit.
5. Implement the app in the delivery phases above.
6. Keep Android as the current client platform.
7. Keep workflow execution and sensitive provider integrations behind secure backend services.
8. Make AI workflow generation the central differentiator.
9. Ensure the AI composer matches the exact final layout:
   - Left: Plus, AI Prompt Enhance, selected model name.
   - Right: Microphone, Send, Expand/Collapse.
   - Microphone remains on the right in both states.
10. Preserve long prompt text through expansion, collapse, editing and submission.
11. Keep AI fixes and manual fixes equally accessible.
12. Keep beginner-friendly labels while preserving advanced capabilities.
13. Do not claim integrations or tests work unless verified.
14. Do not replace real functionality with static mockups.
15. Do not leave critical buttons non-functional.
16. Ask only for information that is genuinely blocking implementation.
17. At the end of each phase, report:
    - What changed.
    - Files/modules changed.
    - Features completed.
    - Tests run and results.
    - Known limitations.
    - Next phase.
18. If a requirement conflicts with the current codebase or platform limitations, explain the constraint and implement the closest safe, maintainable alternative.
19. Prioritize correctness, reliability, security and user control over flashy visuals.
20. Deliver a cohesive, maintainable LWflow Android application—not just a visual demo.

**Final product outcome:** A user should be able to describe a supported task in ordinary language, enhance the prompt, generate a workflow, connect the required services, review and approve it, execute it, monitor the result, and repair failures with AI assistance or manual controls—all from LWflow on Android.
