# LWflow App Plugin --- Reference-Based Full Implementation Master Prompt

**Target:** Antigravity\
**Project:** Existing LWflow Android application\
**Reference:** User-provided 8-screen App Plugin design image\
**Deliverable:** Actual working Android implementation and verified APK
where the environment permits.

## 1. Mission

Act as a senior Android UI/UX designer, Kotlin/Android engineer, backend
architect, security engineer, and QA engineer.

Upgrade the existing LWflow application so its App Plugin module follows
the supplied 8-screen reference image as closely as practical. Match its
premium dark navy/purple glassmorphism, neon highlights, typography,
spacing, cards, buttons, icon treatment, screen composition, and bottom
navigation.

This is not a mockup-only task. Modify the real existing Android
project, connect the screens to real state and services, build the app,
and verify it.

**User-specific change to the reference:** Remove all category and
subcategory UI from all eight screens. This overrides every category
chip, category card, category header, category description, category
count, category filter, category selector, and category-wise grouping
visible in the reference. Do not reintroduce these elements under
another name.

## 2. Mandatory project audit

Before editing, inspect the existing project and identify: - App entry
point and navigation graph. - Actual route/screen currently showing App
Integration Hub. - UI framework and architecture. Preserve the existing
framework; if it uses Kotlin/Jetpack Compose, continue with it. -
Plugin/connector registry, models, IDs, categories, capabilities,
actions, and connection states. - Existing repositories, ViewModels,
persistence, API clients, dependency injection, and backend contracts. -
OAuth, API-key, custom endpoint/model, HTTP, and MCP implementations. -
Workflow/action references and existing tests.

Write a concise audit of relevant files and dependencies, then continue
implementation. Do not stop after the audit unless a genuine blocker
exists. Do not create a duplicate registry or an unused screen.

## 3. Reference visual system

Use the supplied image as the visual source of truth: - Deep midnight
navy / near-black backgrounds. - Purple and indigo gradients. - Violet
neon highlights and restrained cyan accents. - Dark glass-like surfaces
with subtle borders. - Rounded cards and buttons. - Soft shadows and
controlled glow. - White primary text and muted lavender secondary
text. - Consistent icons, typography, spacing, and visual hierarchy.

Match the reference's overall composition, card proportions, search
field, plugin logo placement, button placement, details hierarchy,
centered connection flow, success confirmation, installed-plugin list,
action rows, MCP information card, More Actions menu, and bottom
navigation.

Adapt to real Android screen sizes and safe areas. Prevent text
clipping, overlapping cards, and content hidden behind system bars or
bottom navigation. Do not replace the design with generic Material
defaults or an unrelated visual style.

### Bottom navigation

Keep exactly the existing six destinations: 1. Dashboard 2. Workflows 3.
AI 4. App Plugin 5. Chrome 6. Terminal

App Plugin must show the selected purple/neon state. Do not add top tabs
or a Settings destination.

## 4. Global category/subcategory removal --- applies to all eight screens

Remove from every screen, nested view, dialog, and sheet: - Main
category chips/tabs. - Subcategory chips/tabs. - Category and
subcategory cards. - Category/subcategory section headers. -
Category/subcategory descriptions. - Category/subcategory count
badges. - Category filters, selectors, and dropdowns. - Category-wise
grouping and category-specific section containers. - Category selection
navigation and category-specific empty states. - Any equivalent taxonomy
UI under another label.

Do not replace these with another taxonomy, horizontal chip row,
expandable category list, or grouped category cards.

**Preserve data:** Do not delete plugin records, plugin IDs, provider
identifiers, action IDs, capabilities, workflow references, account
connections, or category metadata required internally for registry
integrity and backend compatibility. Remove category presentation and
user-facing category navigation only. Internal metadata may remain
invisible where technically needed.

## 5. Eight screens

### Screen 1 --- Plugin Store

Follow the first reference screen, excluding all category UI.

-   LWflow / App Plugin Store header and short subtitle.
-   Search plugins by name, provider, capability, or supported action.
-   Filter control may expose only useful non-category filters supported
    by real data.
-   Show plugins in one continuous vertical list.
-   No category chips, category headers, category counts, or
    category-wise grouping.
-   Recommended/Featured sections only if backed by actual metadata;
    otherwise use one neutral list.
-   Cards show real provider icon, plugin name, concise description, and
    appropriate action.
-   Do not invent ratings, review counts, or verification badges.
-   Tapping card information opens Plugin Details.
-   Tapping Install starts installation directly and does not open
    Details.
-   Show actual progress and result.
-   After install, show Connect Account if required; show Connected only
    after confirmation.
-   Prevent duplicate installation requests.

### Screen 2 --- Plugin Details

Follow the second reference screen: - Back button, plugin logo/name,
short description. - Verification and ratings only if real. - Install /
Connect Account / Manage action based on actual state. - About,
supported features/actions, permissions, reasons for permissions,
connection requirements, and current status. - Information sections may
be vertically arranged. If About/Features/Permissions/Reviews tabs are
used, they are information tabs, not categories. - No category or
subcategory UI.

### Screen 3 --- Connect Account

Follow the third reference screen: - Back button and "Connect
\[Provider\]" title. - Provider logo and clear explanation. - Requested
permissions with plain-language reasons. - OAuth/provider authorization
when supported. - API Key and Custom Model/endpoint options only when
supported. - MCP option only when relevant. - Validate inputs, provide
show/hide secret control, test connection when supported, and display
real loading/success/error states. - Store secrets securely and never
log credentials. - Do not simulate OAuth or connection success. - No
category or subcategory UI.

### Screen 4 --- Connection Success

Follow the fourth reference screen: - Clear success indicator. -
Provider/plugin logo and name. - Connected account details only when
safely available. - Confirmed Connected status. - Done and Manage
Account actions. - Show this screen only after the real provider/service
confirms success. Otherwise show an actionable error/retry state. - No
category or subcategory UI.

### Screen 5 --- Installed Plugins

Follow the fifth reference screen: - Installed Plugins title and
search. - Non-category status filters such as All, Connected, Not
Connected, with accurate counts if available. - Continuous installed
plugin list. - Real plugin icon, name, installation status, connection
status, Manage and More Actions. - Installation and connection are
separate states. - Support real states such as Installed/Connected,
Installed/Not Connected, Connection Expired, Update Available,
Installation Failed. - No category filters, chips, or grouped sections.

### Screen 6 --- Actions Library

Follow the sixth reference screen's list style: - Actions Library title
and search. - Continuous vertical list of actual registered actions. -
Action icon, name, short description, associated plugin, Add action
control. - Remove all category chips and category filters. - Do not
replace them with subcategory filters. - Add must pass the correct
action ID and configuration schema into the real workflow/node selection
flow. - Show installation/connection prerequisites. - Do not invent
runnable actions.

### Screen 7 --- MCP Server Management

Follow the seventh reference screen: - MCP Server title and Add Server
action. - Brief explanation card if useful. - Real server list, server
name/icon, connection state, enable/disable where supported,
Manage/details. - Available tools, permissions, last connection result,
and useful errors. - Add/configure flow: server name, supported
transport/connection type, endpoint/configuration, authentication if
required, Test Connection, Save. - Validate configuration, protect
credentials, and obtain user consent. - No category/subcategory
groupings or filters.

### Screen 8 --- Plugin More Actions

Follow the eighth reference screen's compact menu/sheet: - Plugin icon,
name, and actual connection status. - Supported actions only: Manage
Account, View Permissions, View Logs, Update Plugin, Disconnect Account,
Uninstall Plugin. - Clear icons and consistent spacing. - Confirm
destructive actions. - Show actual operation progress/results. - No
category or subcategory UI.

## 6. UX requirements across all screens

-   Correct Android back navigation.
-   Preserve useful search, filter, and scroll state when returning.
-   Avoid unnecessary reloads and layout jumps.
-   Prevent duplicate submissions.
-   Disable controls appropriately during operations.
-   Provide progress, success, and actionable error/retry feedback.
-   Confirm destructive operations.
-   Ensure dialogs/sheets do not cover critical controls.
-   Respect accessibility font scaling, content descriptions, and touch
    targets.
-   Use stable list keys and lifecycle-aware state.
-   Handle offline, timeout, permission-denied, and expired-connection
    states.
-   Never show success before the operation succeeds.

Implement relevant states: initial loading, loaded, empty, no search
results, installing, installed, connecting, connected, expired,
disconnecting, confirmation, success, recoverable error, permission
denied, offline/network failure, and retry.

## 7. Backend and real data integration

Inspect the existing backend and Android API contracts first. Reuse
existing working services and contracts. Do not invent endpoints and
assume they exist.

Ensure the UI is connected to real implementations for the supported
capabilities: - Plugin catalog and details. - Installation state. -
Account connection state. - OAuth callback/state handling. - Secure
API-key/custom credential handling. - Connection testing. -
Disconnect/reconnect. - Update/uninstall where supported. - Action
catalog and configuration schemas. - Add action to workflow. - MCP
server create/configure/test/enable/disable/remove where supported. -
Logs and operation results. - Retry-safe error handling.

Preserve plugin IDs, provider identifiers, action IDs, workflow
references, connection records, and user settings. Avoid duplicate
records. Use safe, backward-compatible migrations if needed. Never
silently reset user data.

### Security

-   Never hardcode API keys, OAuth secrets, or passwords.
-   Store credentials using appropriate secure storage.
-   Redact secrets from logs and error reports.
-   Validate inputs client-side and server-side.
-   Authenticate and authorize protected operations.
-   Use secure transport.
-   Validate OAuth state and callback handling.
-   Apply least-privilege permissions.
-   Require user approval for sensitive permissions and destructive
    actions.
-   Treat remote plugin metadata as untrusted data.

If a feature lacks a backend implementation or credentials, show its
true unavailable/configuration-required state. Do not use hardcoded fake
success. Report the missing dependency.

## 8. Android implementation rules

-   Modify the actual existing App Plugin destination used by
    navigation.
-   Do not create unused screens, previews-only implementations, or a
    duplicate route.
-   Preserve current language, framework, architecture, package
    structure, and dependency injection.
-   If using Jetpack Compose, use reusable composables and
    lifecycle-aware ViewModels/state.
-   Keep business logic out of composables and repository/API access out
    of visual components.
-   Use real plugin data sources and stable UI state.
-   Keep the six bottom navigation destinations.
-   Do not change unrelated app modules.

Create reusable components for plugin cards/icons, search, non-category
filters, connection status, Install/Connect/Manage buttons, permission
rows, action rows, MCP server cards, confirmation dialogs, and
loading/empty/error states.

## 9. Visual QA against reference

Compare each implemented screen against the supplied 8-screen image: -
Composition and hierarchy. - Header alignment and typography. -
Background/gradient treatment. - Card dimensions, borders, spacing, and
glow. - Icon sizes and alignment. - Button shape, color, size, and
placement. - Scroll behavior and safe-area spacing. - Bottom navigation
and selected state.

The design must remain recognizably faithful to the reference while
adapting to real device dimensions. Capture emulator screenshots where
possible and correct clipping, overlap, spacing, or missing elements. Do
not claim pixel-perfect matching unless an actual screenshot comparison
was performed.

## 10. Build, tests, and device verification

-   Run the repository's existing Gradle build tasks.
-   Fix compilation errors introduced by the changes.
-   Run relevant unit and UI/navigation tests.
-   Test search and non-category filters.
-   Test card navigation separately from Install button behavior.
-   Test installation and connection success/failure states.
-   Test Actions Library adding a real action.
-   Test MCP configuration/connection where a real test server is
    available.
-   Test More Actions and destructive confirmations.
-   Verify category/subcategory UI is absent from all eight screens.
-   Build the correct debug APK and report its exact output path.
-   If a device/emulator is available, install the newly built APK, open
    all eight screens, verify navigation/interactions, capture
    screenshots, and check for crashes.

If a device, emulator, provider credentials, or backend service is
unavailable, state exactly what could not be verified. Never invent test
results.

## 11. Acceptance checklist

-   [ ] Existing project audited.
-   [ ] Actual App Plugin destination identified and replaced.
-   [ ] All eight screens implemented and reachable.
-   [ ] Reference visual style consistently applied.
-   [ ] All category/subcategory UI removed from all eight screens.
-   [ ] Internal metadata and user data preserved.
-   [ ] Existing plugin IDs, action IDs, capabilities, connections, and
    workflow references preserved.
-   [ ] Search works.
-   [ ] Non-category filters work where shown.
-   [ ] Install/Connect/Manage actions reflect actual states.
-   [ ] OAuth/API-key/custom methods shown only when supported.
-   [ ] Actions Library uses real registered actions.
-   [ ] MCP management uses real server state.
-   [ ] Loading, empty, error, and success states handled.
-   [ ] No fake data or fake success.
-   [ ] Build result and APK path reported.
-   [ ] Device/emulator verification status reported honestly.

## 12. Required final report from Antigravity

Report: 1. Audit findings and original screen entry point. 2. Files
created and modified. 3. How the old screen was replaced. 4. How all
eight screens are connected through navigation. 5. Confirmation that
category/subcategory UI is absent from all eight screens. 6. Which
plugin, connection, action, and MCP operations genuinely work. 7.
Features blocked by missing APIs, credentials, or backend services. 8.
Tests executed and exact results. 9. Build result and exact APK output
path. 10. Whether the APK was installed and visually checked on a
device/emulator.

Do not respond with only a plan. Execute the implementation in the
existing project. Do not stop after documentation, mockups, or unused
composables.

## Final instruction

Use the user's supplied 8-screen image as the master visual reference.
Match its premium dark navy/purple neon glassmorphism design and screen
composition as closely as practical.

The only explicit visual structure removal is the complete removal of
all category and subcategory UI across all eight screens. Preserve
underlying plugin data and functionality.

Deliver a real LWflow Android experience with reliable UX, honest
backend integration, secure connections, tests, and a verified APK
wherever the available environment permits.
