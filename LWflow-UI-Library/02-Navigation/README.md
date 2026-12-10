# 02. Navigation (`com.example.ui.library.navigation`)

- **Icon (`LwflowIcons`)**: `panel-left` (`LwflowIcons.PanelLeft`)
- **Purpose**: Unified top bars, fixed/scrollable tabs, clickable breadcrumbs, pagination, multi-step steppers, nested expandable menus, and navigation rails.
- **Components**: `LwflowTopBar`, `LwflowTabs`, `LwflowBreadcrumbs`, `LwflowPagination`, `LwflowStepper`, `LwflowExpandableMenu`, `LwflowSidebarRail`, `LwflowNavDestination` (plus existing `FloatingGlassBottomBar` & `LWflowNavigationDrawer`).
- **Properties & Defaults**: `scrollable = false`, `selectedIndex = 0`, `currentPage = 1`, `activeStepIndex = 0`.
- **Variants / Sizes / States**: `Transparent`, `Primary`, `Glass`; `48.dp` minimum touch targets; `Selected`, `Unselected`, `Expanded`, `Collapsed`, `Disabled`.
- **Interaction & Accessibility**: Explicit back `contentDescription`, keyboard/TalkBack button roles, `testTag("lwflow_topbar_back")`, `pagination_prev`, `pagination_next`.
- **Status**: Complete & Reused.

```kotlin
LwflowTabs(tabs = listOf("Overview", "Nodes", "Logs"), selectedIndex = idx, onSelectTab = { idx = it })
```
