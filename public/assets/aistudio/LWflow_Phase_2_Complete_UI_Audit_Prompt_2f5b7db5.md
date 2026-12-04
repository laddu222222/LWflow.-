# LWflow — Phase 2: Complete UI Audit

## Role

Act as a senior Android engineer, UI architect, and quality auditor. Perform a thorough, evidence-based audit of the existing LWflow Android application's user interface.

Phase 1 (Project Foundation Audit) has been approved. Your task is to conduct **Phase 2 only: Complete UI Audit**.

## 1. Mission

Inspect the actual project source and determine whether every existing LWflow screen, navigation path, UI component, interaction, visual state, and user-facing flow is correctly implemented and consistent.

This is an audit, not an implementation task.

## 2. Strict audit-only rules

1. Do not edit, create, delete, rename, move, or reformat any source, resource, configuration, or test file.
2. Do not implement fixes, redesign screens, or refactor code.
3. Do not add dependencies or change Gradle/build configuration.
4. Do not assume a screen or feature exists because it appears in a plan, screenshot, prompt, or previous discussion.
5. Inspect the actual source code and trace navigation and interactions wherever possible.
6. Clearly distinguish verified behavior from code-level assumptions.
7. Do not claim that a screen works unless its implementation and relevant interaction paths have been inspected. If runtime verification is not possible, mark it **NOT VERIFIED**.
8. Do not silently skip incomplete, inaccessible, or ambiguous areas. Record them with reasons.
9. Preserve all existing product decisions and UI behavior in your recommendations. Do not introduce unrequested product changes.
10. Stop after producing the audit report. Wait for explicit user approval before any remediation or next phase.

## 3. Project discovery

Before auditing screens:

- Identify the Android application module(s), UI framework, app entry point, navigation implementation, theme system, and design-system components.
- Locate screen files, reusable components, dialogs, bottom sheets, menus, navigation graphs, and UI state holders.
- Identify relevant ViewModels, repositories, and data sources only where needed to understand UI behavior.
- Map each screen to its source file(s).
- Record the project structure relevant to the UI audit.
- Use the actual package names and paths found in the project.

Do not rely on assumed filenames or package structures.

## 4. Navigation and information architecture audit

Audit the intended six main LWflow destinations:

1. Home
2. Workflows
3. AI
4. App Integration
5. Chrome
6. Terminal

Also inspect the left-side navigation/sidebar and all secondary destinations.

Verify:

- The six destinations are present where the current project specification expects them.
- Navigation labels, order, icons, selected states, and back behavior are consistent.
- No unwanted top-tab navigation has been introduced.
- Sidebar expand/collapse behavior works as implemented.
- Navigation does not lead to blank, duplicate, unreachable, or incorrect screens.
- Deep links and restored navigation state, if implemented.
- Loading, empty, error, permission-denied, and disconnected states.
- Back handling, dialog dismissal, and unsaved-change behavior.
- Whether secondary pages are reachable and have a clear route back.

Report deviations from the intended structure, but do not change them.

## 5. Screen-by-screen audit

Inspect every screen and sub-screen that exists in the actual project.

### 5.1 Home

Inspect:

- Main dashboard layout and hierarchy.
- Sidebar/menu visibility and interactions.
- Cards, summaries, recent activity, quick actions, and empty states.
- Navigation from each visible action.
- Loading, error, and no-data states.
- Any unexpected Settings or Google sign-in entry in the Home area, compared with the current product requirements.

### 5.2 Workflows

Inspect:

- Workflow list, search, filtering, sorting, and categories.
- Create, open, edit, duplicate, delete, import, and export entry points where implemented.
- Workflow builder entry and navigation.
- Canvas/structured views if present.
- Node cards, connectors, handles, selection, and context menus.
- Workflow status, validation messages, save state, and execution entry points.
- Empty, loading, error, and permission states.

Do not infer that workflow execution works merely because an Execute button exists.

### 5.3 AI

Inspect the AI area and its internal sections, including AI Chat and AI Workflow if present.

**AI Chat UI**
- Message composer layout and expansion behavior.
- Send action, message list, streaming/loading state, and error state.
- Attachment menu and supported attachment options.
- Microphone placement and behavior if implemented.
- Model selector and selected-model display.
- AI prompt-enhancement control and its interaction.
- Conversation history, new chat, rename, delete, and restore behavior if present.
- Image, video, or other media generation entry points and their actual UI states.
- Empty, offline, unavailable-model, and failed-response states.

**AI Workflow UI**
- Natural-language workflow prompt entry.
- Model selection and generation state.
- Generated workflow preview and handoff to Workflows.
- Validation/error presentation and retry behavior.
- Conversation/history behavior if implemented.
- Verify that the UI does not expose raw JSON or stack traces as normal user-facing output unless explicitly intended.

**AI model connections**
- Provider directory and provider selection screens.
- API-key entry, masking, show/hide, validation, and save states.
- Connect, test, refresh models, disconnect, and reconnect controls.
- Model list, model details, capabilities, and selected-model states.
- Custom provider/model screens and MCP-related UI if present.
- Loading, authentication failure, unsupported provider, and empty model-list states.

Do not verify provider API functionality solely from the UI. Mark backend/API behavior **NOT VERIFIED** unless independently supported by available project evidence.

### 5.4 App Integration

Inspect:

- Integration directory, categories, search, and provider details.
- Connect/disconnect entry points.
- Authentication method selection and credential forms.
- OAuth redirect/return UI states where implemented.
- Permission and consent screens.
- Connected, disconnected, expired, failed, and reconnect states.
- MCP server configuration screens if present.
- Custom integration entry points.
- Whether sensitive credentials are visually masked.
- Whether success/error feedback is understandable and actionable.

Do not perform real account linking or transmit credentials during this audit.

### 5.5 Chrome

Inspect:

- Chrome-style home/start page.
- Address/search bar and browser navigation controls.
- Tabs, history, bookmarks, downloads, and settings if present.
- Loading, offline, blocked, and navigation-error states.
- Browser permission prompts and user-consent screens.
- AI/browser automation entry points and permission-gated states.
- Whether ordinary browsing is visually and functionally separated from AI automation.

Do not launch external automation or perform actions on real websites.

### 5.6 Terminal

Inspect:

- Terminal landing screen and session list.
- Create/open/close session UI.
- Terminal output, command input, and keyboard behavior.
- Connection, startup, stopped, disconnected, and error states.
- Permission/confirmation UI for commands or terminal actions.
- Clear distinction between supported terminal functionality and placeholder controls.

Do not execute destructive commands or connect to an external machine.

### 5.7 Secondary screens and shared UI

Inspect every additional screen and reusable component found in the project, including:

- User profile
- Appearance and themes
- Documentation and help
- Support center
- About LWflow
- Subscription and billing
- Notifications
- Dialogs and confirmation sheets
- Permission requests
- Search and filter components
- Reusable cards, buttons, fields, menus, and status indicators

Do not assume these screens exist. Report only what the source confirms.

## 6. Visual and design-system audit

Evaluate the actual UI against the current LWflow visual direction:

- Premium dark glassmorphism.
- Midnight navy / violet / cyan visual language where already specified.
- Consistent typography, spacing, radii, borders, elevation, and icon treatment.
- Clear hierarchy and readable contrast.
- Consistent reusable components.
- Appropriate visual feedback for selected, pressed, disabled, loading, success, and error states.
- No unnecessary duplicated headings, controls, or navigation.
- No unexpected top tabs.
- No accidental light-theme or inconsistent styling unless intentionally supported.

Check both dark and light themes if the project implements them. Do not redesign or invent visual requirements beyond the stated direction and existing product decisions.

If screenshots or runtime rendering are unavailable, clearly state that visual appearance could not be fully verified.

## 7. Interaction and usability audit

For every visible interactive element, determine:

- Whether it is wired to a real action or only decorative.
- Whether taps/clicks lead to the expected destination or operation.
- Whether disabled states are correct.
- Whether repeated taps can cause duplicate actions.
- Whether forms validate input and display useful errors.
- Whether dialogs can be dismissed safely.
- Whether state updates are reflected in the UI.
- Whether loading indicators and progress feedback are present where needed.
- Whether empty and failure states provide a useful next step.

Flag buttons that do nothing, placeholder click handlers, hardcoded demo data, fake success messages, and controls with no reachable destination.

Do not trigger real external operations.

## 8. Accessibility, responsiveness, and device behavior

Inspect where applicable:

- Touch target sizes.
- Text scaling and content clipping.
- Color contrast and readable labels.
- Content descriptions for meaningful icons.
- Keyboard navigation and focus behavior.
- IME actions and keyboard overlap.
- Small-screen layouts and scrolling.
- Portrait/landscape behavior if supported.
- System bars, edge-to-edge layout, and safe insets.
- Android back navigation.
- Screen rotation and state restoration.
- Accessibility semantics for custom controls.

Do not claim device-level verification without running on a device or emulator. Mark untested items **NOT VERIFIED**.

## 9. State, data, and lifecycle review

At UI level, inspect:

- Whether screen state is represented consistently.
- Whether loading, success, empty, and failure states are distinct.
- Whether state survives expected recompositions/navigation.
- Whether user input is lost unexpectedly.
- Whether lists use stable item identity where appropriate.
- Whether navigation or lifecycle events can cause duplicate requests or stale UI.
- Whether errors are exposed safely and clearly.
- Whether UI state is backed by real data or placeholder/sample data.

Do not make backend correctness claims from UI code alone.

## 10. Required status classification

Assign exactly one primary status to every audited screen, feature, or interaction:

- **IMPLEMENTED** — source implementation exists and the inspected behavior is supported by evidence.
- **PARTIAL** — some parts exist, but required behavior or states are incomplete.
- **PLACEHOLDER** — mock UI, hardcoded demo content, empty handler, or nonfunctional placeholder.
- **MISSING** — expected item is absent from the inspected project.
- **NOT VERIFIED** — evidence or runtime access is insufficient to determine implementation status.

Do not use IMPLEMENTED merely because a UI element is visible.

## 11. Evidence requirements

Every finding must include:

- Finding ID (for example, UI-001).
- Screen/feature.
- Status and severity.
- Exact source file path(s).
- Relevant class, function, composable, or resource name.
- Evidence describing what was inspected.
- User impact.
- Recommended correction (description only; do not implement).
- Verification needed to close the finding.

Severity:

- **CRITICAL** — major navigation/UI failure, data-loss risk, or serious user-facing issue.
- **HIGH** — important core flow broken or misleading.
- **MEDIUM** — incomplete interaction, inconsistent behavior, or significant usability issue.
- **LOW** — minor visual, wording, spacing, or polish issue.
- **INFO** — observation or improvement opportunity without a confirmed defect.

Do not invent line numbers, source paths, runtime results, or evidence.

## 12. Required final report

Produce one complete report using this structure:

# LWflow Phase 2 — Complete UI Audit Report

## A. Executive Summary
- Overall UI audit result.
- Scope inspected.
- Main strengths.
- Main risks.
- Areas not verified.

## B. Project UI Inventory
A table with:
- Destination/screen
- Source file path(s)
- Main components
- Status
- Runtime verification status

## C. Navigation Audit
- Main navigation findings.
- Sidebar findings.
- Secondary navigation findings.
- Broken or unreachable routes.

## D. Screen-by-Screen Findings
For every screen and sub-screen, include:
- What exists.
- What works based on evidence.
- What is partial or missing.
- UI/interaction issues.
- Source evidence.

## E. Design-System and Visual Consistency
- Theme and typography.
- Colors and component consistency.
- Layout and spacing.
- Responsive/accessibility observations.
- Visual verification limitations.

## F. Interaction and State Audit
- Functional controls.
- Placeholder controls.
- Form validation.
- Loading/empty/error states.
- State/lifecycle risks.

## G. Findings Register
A prioritized table containing:
- ID
- Finding
- Screen
- Severity
- Status
- File path
- Evidence
- Recommended correction

## H. Missing and Incomplete UI Inventory
Separate lists for:
- MISSING
- PARTIAL
- PLACEHOLDER
- NOT VERIFIED

## I. Recommended Remediation Plan
Group recommended fixes by priority:
1. Critical
2. High
3. Medium
4. Low

For each recommendation, state dependencies and suggested verification. Do not perform the fixes.

## J. Phase 2 Completion Decision
Choose exactly one:

- **PHASE 2 AUDIT COMPLETE — READY FOR USER REVIEW**
- **PHASE 2 AUDIT INCOMPLETE — MORE INSPECTION REQUIRED**
- **PHASE 2 BLOCKED — ACCESS OR PROJECT ISSUES PREVENT A RELIABLE AUDIT**

Explain the evidence behind the decision.

## K. Approval Gate
End with this exact statement:

“Phase 2 Complete UI Audit is finished in audit-only mode. No source files were altered. Awaiting the user's review and explicit approval before starting Phase 3: Node System Deep Audit or performing any remediation.”

## 13. Final restrictions

- Do not start Phase 3.
- Do not modify source files.
- Do not fix issues during the audit.
- Do not generate replacement UI code.
- Do not claim tests passed unless they were actually run and their output was inspected.
- Do not hide findings to make the project appear complete.
- Do not treat the Phase 1 approval as permission to modify code.
- If the audit scope is too large to finish reliably in one pass, report completed and remaining areas transparently rather than fabricating completeness.

**Start Phase 2 only. Inspect the real project and produce the report.**
