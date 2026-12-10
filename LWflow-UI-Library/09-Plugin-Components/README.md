# 09. Plugin Components (`com.example.ui.library.plugin`)

- **Icon (`LwflowIcons`)**: `plug` (`LwflowIcons.Plug`)
- **Purpose**: App plugin discovery cards, category filtering, install/connect states, OAuth/API scope toggles, and MCP server sync controls.
- **Components**: `LwflowPluginCard`, `LwflowPluginCategoryFilter`, `LwflowPluginPermissionRow`, `LwflowMcpServerCard` (reusing `PluginIconTile`).
- **States**: `Store`, `Installed`, `Connected`, `Offline`.
- **Accessibility**: `48.dp` toggle rows with clear permission descriptions.
- **Status**: Complete & Reused.
