# 03. Inputs & Forms (`com.example.ui.library.inputs`)

- **Icon (`LwflowIcons`)**: `sliders` (`LwflowIcons.Sliders`)
- **Purpose**: Standardized form fields, secret inputs, live search, dropdowns, autocomplete, toggles, sliders, pickers, and reusable validation rules.
- **Components**: `LwflowTextField`, `LwflowPasswordField`, `LwflowSearchInput`, `LwflowTextArea`, `LwflowDropdown`, `LwflowAutocomplete`, `LwflowCheckboxItem`, `LwflowRadioGroup`, `LwflowToggleRow`, `LwflowSliderField`, `LwflowPickerTriggerField`, `LwflowFormValidator`.
- **Properties & Defaults**: `singleLine = true`, `enabled = true`, `readOnly = false`, `valueRange = 0f..100f`.
- **Validation**: `validateRequired`, `validateEmail`, `validateHttpsUrl(allowLocalhost = true)`, `validateMinLength`.
- **Accessibility**: Minimum `48.dp` touch height on checkbox/radio/switch rows with `Role.Checkbox`, `Role.RadioButton`, `Role.Switch`, and paired `isError` + helper text.
- **Status**: Complete.

```kotlin
val error = LwflowFormValidator.validateEmail(email)
LwflowTextField(value = email, onValueChange = { email = it }, label = "Email", errorText = error)
```
