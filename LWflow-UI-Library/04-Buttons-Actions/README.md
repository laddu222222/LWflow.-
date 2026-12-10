# 04. Buttons & Actions (`com.example.ui.library.buttons`)

- **Icon (`LwflowIcons`)**: `play` (`LwflowIcons.Play`)
- **Purpose**: Centralized button system replacing ad-hoc styling across Primary, Secondary, Tertiary, Outline, Ghost, Link, Destructive, Soft, Glass, Split, Floating, and semantic action presets.
- **Components**: `LwflowButton`, `LwflowIconActionButton`, `LwflowSplitButton`, `LwflowFloatingAction`, `LwflowActionButtons` (`Save`, `Edit`, `Delete`, `Copy`, `Share`, `Upload`, `Download`, `Undo`, `Redo`).
- **Properties & Defaults**: `variant = LwflowVariant.PRIMARY`, `size = LwflowSize.MD`, `enabled = true`, `isLoading = false`.
- **States**: `Default`, `Disabled`, `Loading` (disables duplicate taps and replaces leading icon with spinner).
- **Accessibility**: `48.dp` minimum touch height for `MD+` and `48x48dp` for all `LwflowIconActionButton` instances with required `contentDescription`.
- **Status**: Complete.

```kotlin
LwflowButton(label = "Save Draft", onClick = onSave, variant = LwflowVariant.PRIMARY, isLoading = saving)
```
