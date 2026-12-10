# 06. Overlays & Feedback (`com.example.ui.library.overlays`)

- **Icon (`LwflowIcons`)**: `bell` (`LwflowIcons.Bell`)
- **Purpose**: Modal dialogs, destructive confirmation prompts, anchored popovers, draggable modal bottom sheets, status banners, and searchable command palette.
- **Components**: `LwflowModalDialog`, `LwflowConfirmDialog`, `LwflowPopover`, `LwflowBottomSheet`, `LwflowBanner` (`INFO`, `SUCCESS`, `WARNING`, `ERROR`), `LwflowCommandPalette`, `LwflowCommandItem`.
- **Properties & Defaults**: `destructive = false`, `tone = LwflowBannerTone.INFO`, `confirmLabel = "Confirm"`.
- **Accessibility**: Focus-trapped dialogs, scrim dismissal, `LwflowDragHandle` on bottom sheets, `48.dp` action buttons.
- **Status**: Complete.

```kotlin
LwflowBanner(message = "Draft autosaved", tone = LwflowBannerTone.SUCCESS, actionLabel = "Undo", onAction = onUndo)
```
