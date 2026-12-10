# 01. Layout (`com.example.ui.library.layout`)

- **Icon (`LwflowIcons`)**: `layout-dashboard` (`LwflowIcons.LayoutDashboard`)
- **Purpose**: Provide responsive containers, glassmorphic cards, sections, grids, split layouts, dividers, and draggable resizable panels.
- **Components**: `LwflowContainer`, `LwflowCard`, `LwflowSection`, `LwflowPanel`, `LwflowStack`, `LwflowRow`, `LwflowColumn`, `LwflowGrid`, `LwflowDivider`, `LwflowSplitLayout`, `LwflowResizablePanel`.
- **Properties & Defaults**: `maxWidth = 920.dp`, `variant = LwflowVariant.GLASS`, `state = LwflowComponentState.DEFAULT`, `columns = 2`, `breakpoint = 600.dp`, `initialRatio = 0.5f` (clamped `[0.25..0.75]`).
- **Variants / Sizes / States**: `Glass`, `Frosted Glass`, `Elevated`, `Flat`, `Outline`; `SM/MD/LG`; `Default`, `Selected`, `Disabled`, `Error`, `Focus`, `Pressed`.
- **Interaction & Accessibility**: Optional clickable ripple surface on `LwflowCard`; `LwflowSplitLayout` reflows side-by-side at `>=600.dp`; `LwflowResizablePanel` captures horizontal drag safely.
- **Dependencies**: Compose Foundation, Material 3 `Card`/`Surface`, `c21_anatomy`, `c22_variants`, `c23_states`.
- **Status**: Complete (wraps & extends `LwflowGlassCard`).

```kotlin
LwflowSection(title = "Summary", icon = LwflowIcons.Layers) {
  LwflowSplitLayout(
    primary = { LwflowPanel { Text("Left") } },
    secondary = { LwflowPanel { Text("Right") } },
  )
}
```
