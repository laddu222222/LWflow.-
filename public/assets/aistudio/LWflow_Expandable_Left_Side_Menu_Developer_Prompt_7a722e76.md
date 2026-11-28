# LWflow – Professional Expandable Left Navigation Drawer
## Android Implementation Master Prompt

Act as a Senior Android Engineer, Kotlin Architect, Jetpack Compose Specialist, and Mobile UX Engineer.

Your task is to implement a production-quality, expandable and collapsible left-side navigation drawer for the existing LWflow Android application.

This is an implementation task, not a learning app or a static mockup. Build working navigation and interactions in the existing project.

---

## 1. Product Context

LWflow is an AI-powered work automation platform. Its five primary destinations must remain in this exact order:

1. Home
2. Workflows
3. AI
4. Chrome
5. App Integration Hub

The left navigation drawer provides access to the primary destinations and platform-wide management areas.

Do not change the five primary destinations, rename them, or reorder them. Do not create duplicate top-level destinations that conflict with the five-tab navigation. Where a drawer item represents one of those primary destinations, navigate to the existing destination.

## 2. Exact Left Menu Items

Implement the following menu labels in this exact order:

1. Home
2. Workflows
3. AI
4. Chrome
5. App Integration Hub
6. Workspace Switcher
7. Workspace Management
8. Team Members
9. Roles & Permissions
10. Credentials & Secrets Vault
11. Variables & Environments
12. Folders & Projects
13. MCP Server Manager
14. Webhooks
15. Custom Node Builder
16. API Developer Console
17. Data Sources
18. Execution Logs
19. Analytics & Reports
20. Notifications Center
21. Schedules & History
22. Settings
23. Appearance & Themes
24. Documentation & Help
25. Support Center
26. About LWflow
27. User Profile
28. Subscription & Billing
29. Logout

Preserve the exact visible names and ordering above. Do not silently add, remove, rename, or regroup these entries. If grouping is needed visually, preserve the same sequence and labels.

## 3. Expand / Collapse Behaviour

The drawer must support expandable and collapsible menu items.

Requirements:
- Each item that has child destinations must show a trailing expand/collapse indicator.
- Tapping an expandable parent toggles its submenu.
- Use a downward chevron when expanded and a right-pointing chevron when collapsed.
- Animate submenu expansion and collapse smoothly.
- Support nested submenu levels, including 3–4 levels where the product hierarchy requires them.
- A child can itself be an expandable parent.
- Multiple parent groups may remain expanded at the same time. Do not automatically collapse other groups when one opens.
- Tapping a leaf item navigates to its destination.
- Tapping an expandable parent should expand/collapse it, not unexpectedly navigate.
- Avoid assigning child screens to menu items unless those screens or routes actually exist. Create functional destinations for the requested menu entries as part of implementation, or clearly report any blocked destinations.
- Preserve expanded/collapsed state while navigating between drawer destinations for the current app session.
- Restore expansion state after configuration changes and process recreation where appropriate, using a suitable saved-state mechanism.
- Keep the drawer scroll position stable when a submenu opens or closes.
- Ensure a selected child remains visible by scrolling it into view where practical.

Important: The user requested every menu item to be tappable and support expand/collapse. Implement expandable behavior for entries with children, and direct navigation for leaf entries. Do not make leaf entries display meaningless empty chevrons or fake empty submenus.

## 4. Suggested Menu Hierarchy

Use the exact 29 labels from Section 2. Build meaningful child menus under parent entries where applicable. The following is a proposed hierarchy to make the menu useful; preserve parent labels exactly.

- Home
  - Dashboard
  - Recent Activity
  - Favorites

- Workflows
  - All Workflows
  - Create Workflow
  - Templates
  - Drafts
  - Active Workflows
  - Executions
    - Running
    - Successful
    - Failed
    - Execution History

- AI
  - AI Overview
  - AI Chat
  - AI Agents
    - Agent Builder
    - Agent Library
    - Agent Runs
  - AI Models
    - Providers
    - Model Configuration
  - Knowledge Base
  - AI Usage & Logs

- Chrome
  - Browser Dashboard
  - Browser Sessions
  - Browser Profiles
  - Browser Automation
  - Browser History
  - Downloads
  - Browser Logs

- App Integration Hub
  - Discover Integrations
  - Connected Apps
  - Categories
  - Custom API
  - Integration Logs

- Workspace Switcher
  - Current Workspace
  - Other Workspaces
  - Create Workspace

- Workspace Management
  - Workspace Overview
  - Workspace Details
  - Workspace Settings
  - Workspace Activity

- Team Members
  - All Members
  - Invite Member
  - Pending Invitations

- Roles & Permissions
  - Roles
  - Permission Matrix
  - Custom Roles
  - Access Policies

- Credentials & Secrets Vault
  - All Credentials
  - Add Credential
  - OAuth Connections
  - API Keys
  - Credential Audit History

- Variables & Environments
  - Global Variables
  - Workspace Variables
  - Environment Variables
  - Development
  - Testing
  - Production

- Folders & Projects
  - All Folders
  - All Projects
  - Create Folder
  - Create Project
  - Archived Items

- MCP Server Manager
  - Connected Servers
  - Add MCP Server
  - Server Configuration
  - Available Tools
  - Server Logs

- Webhooks
  - Incoming Webhooks
  - Outgoing Webhooks
  - Create Webhook
  - Delivery History

- Custom Node Builder
  - My Custom Nodes
  - Create Node
  - Node Templates
  - Node Versions

- API Developer Console
  - API Overview
  - API Keys
  - API Requests
  - API Documentation

- Data Sources
  - Connected Sources
  - Databases
  - Files
  - Add Data Source

- Execution Logs
  - All Logs
  - Workflow Logs
  - AI Agent Logs
  - Browser Logs
  - Error Logs

- Analytics & Reports
  - Overview
  - Workflow Analytics
  - AI Usage Analytics
  - Browser Analytics
  - Custom Reports

- Notifications Center
  - All Notifications
  - Unread
  - Workflow Alerts
  - AI Alerts
  - Security Alerts
  - Notification Preferences

- Schedules & History
  - Scheduled Workflows
  - Upcoming Runs
  - Past Runs
  - Recurring Schedules

- Settings
  - General
  - Account & Profile
  - Workspace Settings
  - Security
  - Privacy
  - Data & Backup
  - Advanced Settings

- Appearance & Themes
  - System Theme
  - Light Theme
  - Dark Theme
  - Accent Colors
  - Layout Preferences

- Documentation & Help
  - Getting Started
  - Documentation
  - Tutorials
  - FAQs
  - Release Notes

- Support Center
  - Contact Support
  - Report a Bug
  - Submit Feedback
  - Feature Requests

- About LWflow
  - App Information
  - Version Details
  - Open-Source Licenses
  - Legal Information

- User Profile
  - View Profile
  - Edit Profile
  - Connected Accounts
  - Active Sessions

- Subscription & Billing
  - Current Plan
  - Usage Overview
  - Billing History
  - Payment Methods

- Logout
  - Do not create a child submenu.
  - Show a confirmation dialog before signing out.
  - Clear or revoke the authenticated session securely, then navigate to the sign-in screen.

The hierarchy above is a starting information architecture. Only expose features that exist or are being implemented. Do not represent unimplemented backend operations as completed functionality. If a child route is not yet available, provide a clearly labelled not-yet-available state only when appropriate and report it in the implementation summary.

## 5. Visual Design Requirements

Follow LWflow's established visual direction:
- Premium dark-first interface.
- Deep navy / charcoal surfaces.
- Purple and blue accent colors.
- Clear contrast and readable typography.
- Rounded but restrained surfaces.
- Consistent line icons.
- Subtle dividers between logical areas.
- Comfortable touch targets.
- Avoid excessive gradients, glow effects, and visual clutter.

Drawer layout:
- Header with LWflow logo and app name.
- Workspace selector card near the top.
- Scrollable menu body.
- Bottom profile/account area.
- Logout action separated from ordinary navigation.
- Current route highlighted with a purple-accented selected state.
- Expanded parent visually distinguished from its children.
- Child indentation and icon sizing consistent at every nesting level.
- Long labels must wrap or ellipsize safely without overlapping chevrons.
- Respect system insets, status bar, navigation bar, and display cutouts.

Support dark and light themes if the app already supports them. Do not hardcode text colors in a way that breaks light mode.

## 6. Interaction and Accessibility

- Entire menu row should have an adequate touch target.
- Chevron must clearly communicate expand/collapse.
- Use semantic labels and accessibility descriptions.
- Support TalkBack.
- Support keyboard and D-pad navigation where applicable.
- Respect Android font scaling.
- Avoid color-only selection indicators.
- Provide haptic feedback only if consistent with app preferences.
- Prevent rapid repeated taps from causing inconsistent animation or navigation.
- Preserve scroll position and expanded state.
- Make nested menus usable on narrow Android screens.

## 7. Android Technical Architecture

Use the project's existing architecture and conventions. If no established pattern exists, use:

- Kotlin
- Jetpack Compose
- Material 3
- Navigation Compose
- MVVM
- Repository pattern where data is needed
- Kotlin Coroutines and StateFlow
- Hilt if already used or appropriate
- SavedStateHandle / saveable state for UI restoration

Build reusable components such as:
- `LWflowNavigationDrawer`
- `ExpandableMenuItem`
- `MenuItemRow`
- `NestedMenuList`
- `WorkspaceSelector`
- `DrawerProfileFooter`
- `LogoutConfirmationDialog`

Represent the menu as typed data, not duplicated hardcoded composables. A menu model should support:
- Stable unique ID
- Display label
- Icon identifier
- Optional route
- Children
- Expandability derived from children
- Selected state derived from navigation
- Optional badge/count only when backed by real data
- Required permission/role metadata when applicable

Use stable keys for list items. Avoid deeply nested, duplicated UI code. Keep navigation logic out of composables where practical.

## 8. Navigation and State Rules

- Integrate with the existing LWflow navigation graph.
- Keep the five primary destinations in their existing bottom-navigation order:
  1. Home
  2. Workflows
  3. AI
  4. Chrome
  5. App Integration Hub
- Do not create duplicate independent navigation stacks for the same destination unless the current architecture requires it.
- Use a single source of truth for the selected route.
- Ensure Back behavior is predictable:
  - Close an open drawer before leaving the current screen.
  - Do not unexpectedly sign the user out.
- Keep the drawer state independent from selected route where appropriate.
- Deep links must select the correct menu item and expand its ancestors.
- On navigation to a nested route, automatically expand its parent chain.
- If the user lacks permission, hide the item or show an access-denied state according to product policy. Never rely on UI hiding alone for backend security.

## 9. Security and Role-Based Access

- Respect workspace roles and permissions.
- Do not expose credentials, tokens, or secret values in menu labels, badges, logs, or accessibility descriptions.
- Logout requires confirmation.
- Revoke/clear local authentication state using the existing authentication architecture.
- Secure backend authorization remains authoritative.
- Do not create fake owner/admin privileges.
- Do not hardcode secrets or API credentials.

## 10. Performance and Reliability

- Use lazy rendering for large menu trees where appropriate.
- Avoid unnecessary recompositions.
- Keep expand/collapse animations smooth.
- Avoid blocking the main thread.
- Handle loading and permission changes.
- Prevent crashes when menu data is missing or a route is unavailable.
- Keep menu state stable during recomposition.
- Ensure the drawer remains responsive with 29 top-level entries and multiple nested levels.

## 11. Testing Requirements

Add unit/UI tests for:
- Rendering all 29 top-level labels in the correct order.
- Expanding and collapsing each parent.
- Nested expansion to 3–4 levels.
- Multiple groups remaining expanded simultaneously.
- Tapping a leaf navigates to the correct route.
- Tapping a parent toggles only its submenu.
- Selected child automatically expands ancestors.
- Expanded state restoration after configuration change.
- Scroll position stability.
- Logout confirmation and cancellation.
- Logout success navigation.
- Role-based visibility and access denial.
- Long labels and large font sizes.
- Dark and light themes.
- TalkBack semantics.
- Back-button behavior.

## 12. Definition of Done

The implementation is complete only when:
1. All 29 exact top-level labels appear in the required order.
2. Expandable items show correct chevron states.
3. Parent rows expand and collapse on tap.
4. Nested items support 3–4 levels where required.
5. Multiple parent sections can stay expanded simultaneously.
6. Leaf items navigate to real routes.
7. Selected routes and ancestor expansion remain synchronized.
8. Drawer scroll position and state behave correctly.
9. The five primary destinations remain unchanged and in the exact order.
10. Logout is confirmed and securely handled.
11. The UI follows LWflow's visual design and accessibility standards.
12. Tests pass and the Android project builds successfully.

## 13. Required Developer Workflow

Before coding:
1. Inspect the existing Android project structure.
2. Inspect current navigation, drawer, bottom navigation, theme, icons, authentication, and dependency setup.
3. Identify existing reusable components and routes.
4. Prepare a concise implementation plan.
5. Do not overwrite unrelated features.

Then:
1. Implement the menu data model.
2. Implement the reusable expandable menu components.
3. Integrate the existing navigation graph.
4. Implement state restoration and deep-link ancestor expansion.
5. Implement logout confirmation and secure sign-out.
6. Add accessibility semantics.
7. Add tests.
8. Build the app and fix compile/runtime issues.

At completion, report:
- Files created or modified.
- Menu hierarchy and route coverage.
- Expand/collapse behavior implemented.
- Tests run and results.
- Build result.
- Any routes, backend permissions, or integrations still blocked.

Do not claim a feature is implemented or tested unless it actually is. Do not stop after producing a design or explanation; implement the working feature in the existing LWflow Android project.
