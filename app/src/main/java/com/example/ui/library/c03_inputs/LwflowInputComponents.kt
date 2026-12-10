package com.example.ui.library.inputs

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.library.anatomy.LwflowHelperText
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import kotlin.math.roundToInt

/**
 * Category 03 — Inputs & Forms
 * Text fields, password fields, search inputs, text areas, dropdowns, autocomplete,
 * checkboxes, radio groups, toggles, sliders, date/time selector triggers, file pickers,
 * and shared form validation utilities.
 */

object LwflowFormValidator {
  fun validateRequired(value: String, fieldLabel: String): String? =
    if (value.trim().isEmpty()) "$fieldLabel is required" else null

  fun validateEmail(email: String): String? {
    val clean = email.trim()
    if (clean.isEmpty()) return "Email is required"
    val pattern = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    return if (pattern.matches(clean)) null else "Enter a valid email address"
  }

  fun validateHttpsUrl(url: String, allowLocalhost: Boolean = true): String? {
    val clean = url.trim()
    if (clean.isEmpty()) return "URL is required"
    val isHttps = clean.startsWith("https://", ignoreCase = true)
    val isLocalHttp =
      allowLocalhost &&
        (clean.startsWith("http://localhost", ignoreCase = true) ||
          clean.startsWith("http://127.0.0.1") ||
          clean.startsWith("http://10.0.2.2"))
    return if (isHttps || isLocalHttp) null else "URL must start with https://"
  }

  fun validateMinLength(value: String, min: Int, fieldLabel: String): String? =
    if (value.trim().length < min) "$fieldLabel must be at least $min characters" else null
}

@Composable
fun LwflowTextField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  placeholder: String = "",
  leadingIcon: ImageVector? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  helperText: String? = null,
  errorText: String? = null,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  singleLine: Boolean = true,
  maxLines: Int = if (singleLine) 1 else 6,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label) },
      placeholder = if (placeholder.isNotBlank()) ({ Text(placeholder) }) else null,
      leadingIcon = leadingIcon?.let { ic -> { LwflowIcon(icon = ic, contentDescription = null, size = LwflowIconSize.SM) } },
      trailingIcon = trailingIcon,
      isError = !errorText.isNullOrBlank(),
      enabled = enabled,
      readOnly = readOnly,
      singleLine = singleLine,
      maxLines = maxLines,
      modifier = Modifier.fillMaxWidth(),
    )
    LwflowHelperText(helperText = helperText, errorText = errorText)
  }
}

@Composable
fun LwflowPasswordField(
  value: String,
  onValueChange: (String) -> Unit,
  label: String = "Password",
  modifier: Modifier = Modifier,
  helperText: String? = null,
  errorText: String? = null,
  enabled: Boolean = true,
) {
  var visible by remember { mutableStateOf(false) }
  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label) },
      leadingIcon = { LwflowIcon(icon = LwflowIcons.Lock, contentDescription = null, size = LwflowIconSize.SM) },
      trailingIcon = {
        IconButton(
          onClick = { visible = !visible },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp),
        ) {
          LwflowIcon(
            icon = if (visible) LwflowIcons.EyeOff else LwflowIcons.Eye,
            contentDescription = if (visible) "Hide password" else "Show password",
            size = LwflowIconSize.MD,
          )
        }
      },
      visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
      isError = !errorText.isNullOrBlank(),
      enabled = enabled,
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    LwflowHelperText(helperText = helperText, errorText = errorText)
  }
}

@Composable
fun LwflowSearchInput(
  query: String,
  onQueryChange: (String) -> Unit,
  placeholder: String = "Search...",
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = query,
    onValueChange = onQueryChange,
    singleLine = true,
    placeholder = { Text(placeholder) },
    leadingIcon = { LwflowIcon(icon = LwflowIcons.Search, contentDescription = null, size = LwflowIconSize.SM) },
    trailingIcon = {
      if (query.isNotEmpty()) {
        IconButton(
          onClick = { onQueryChange("") },
          modifier = Modifier.defaultMinSize(48.dp, 48.dp),
        ) {
          LwflowIcon(icon = LwflowIcons.X, contentDescription = "Clear search", size = LwflowIconSize.SM)
        }
      }
    },
    modifier = modifier.fillMaxWidth(),
  )
}

@Composable
fun LwflowTextArea(
  value: String,
  onValueChange: (String) -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  helperText: String? = null,
  errorText: String? = null,
  minLines: Int = 3,
  maxLines: Int = 8,
  readOnly: Boolean = false,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = onValueChange,
      label = { Text(label) },
      minLines = minLines,
      maxLines = maxLines,
      readOnly = readOnly,
      isError = !errorText.isNullOrBlank(),
      modifier = Modifier.fillMaxWidth(),
    )
    LwflowHelperText(helperText = helperText, errorText = errorText)
  }
}

@Composable
fun <T> LwflowDropdown(
  label: String,
  options: List<T>,
  selectedOption: T?,
  optionLabel: (T) -> String,
  onSelectOption: (T) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  var expanded by remember { mutableStateOf(false) }
  Box(modifier = modifier.fillMaxWidth()) {
    Surface(
      shape = MaterialTheme.shapes.small,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
      modifier =
        Modifier
          .fillMaxWidth()
          .defaultMinSize(minHeight = 52.dp)
          .clickable(enabled = enabled, role = Role.DropdownList) { expanded = true },
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Text(
            text = selectedOption?.let(optionLabel) ?: "Select option",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
          )
        }
        LwflowIcon(icon = LwflowIcons.ChevronDown, contentDescription = "Expand $label", size = LwflowIconSize.MD)
      }
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
      options.forEach { option ->
        DropdownMenuItem(
          text = { Text(optionLabel(option)) },
          onClick = {
            expanded = false
            onSelectOption(option)
          },
        )
      }
    }
  }
}

@Composable
fun LwflowAutocomplete(
  label: String,
  value: String,
  suggestions: List<String>,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showSuggestions by remember { mutableStateOf(false) }
  val filtered =
    remember(value, suggestions) {
      val q = value.trim().lowercase()
      if (q.isEmpty()) suggestions.take(5)
      else suggestions.filter { it.lowercase().contains(q) && !it.equals(value, ignoreCase = true) }.take(5)
    }
  Column(modifier = modifier.fillMaxWidth()) {
    OutlinedTextField(
      value = value,
      onValueChange = {
        onValueChange(it)
        showSuggestions = true
      },
      label = { Text(label) },
      singleLine = true,
      modifier = Modifier.fillMaxWidth(),
    )
    if (showSuggestions && filtered.isNotEmpty()) {
      Surface(
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
      ) {
        Column {
          filtered.forEach { match ->
            Text(
              text = match,
              style = MaterialTheme.typography.bodySmall,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .clickable {
                    onValueChange(match)
                    showSuggestions = false
                  }
                  .padding(horizontal = 12.dp, vertical = 10.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
fun LwflowCheckboxItem(
  label: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  enabled: Boolean = true,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clickable(enabled = enabled, role = Role.Checkbox) { onCheckedChange(!checked) }
        .padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
    Spacer(Modifier.width(LwflowSpacing.sm))
    Column(modifier = Modifier.weight(1f)) {
      Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowRadioGroup(
  options: List<String>,
  selectedOption: String,
  onSelectOption: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    options.forEach { option ->
      val selected = option == selectedOption
      Row(
        modifier =
          Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable(role = Role.RadioButton) { onSelectOption(option) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(LwflowSpacing.sm))
        Text(option, style = MaterialTheme.typography.bodyMedium)
      }
    }
  }
}

@Composable
fun LwflowToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  subtitle: String? = null,
  enabled: Boolean = true,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) },
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = LwflowSpacing.md)) {
      Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
      if (!subtitle.isNullOrBlank()) {
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
    Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
  }
}

@Composable
fun LwflowSliderField(
  label: String,
  value: Float,
  onValueChange: (Float) -> Unit,
  valueRange: ClosedFloatingPointRange<Float> = 0f..100f,
  steps: Int = 0,
  unitSuffix: String = "",
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
      Text(
        "${value.roundToInt()}$unitSuffix",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
    }
    Slider(value = value, onValueChange = onValueChange, valueRange = valueRange, steps = steps)
  }
}

@Composable
fun LwflowPickerTriggerField(
  label: String,
  displayValue: String,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  actionLabel: String = "Select",
) {
  Surface(
    shape = MaterialTheme.shapes.small,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 52.dp)
        .clickable(role = Role.Button, onClick = onClick),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LwflowIcon(icon = icon, contentDescription = null, size = LwflowIconSize.MD, tint = MaterialTheme.colorScheme.primary)
      Spacer(Modifier.width(LwflowSpacing.md))
      Column(modifier = Modifier.weight(1f)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(displayValue.ifBlank { "Not selected" }, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
      }
      OutlinedButton(onClick = onClick, modifier = Modifier.defaultMinSize(minHeight = 40.dp)) {
        Text(actionLabel)
      }
    }
  }
}
