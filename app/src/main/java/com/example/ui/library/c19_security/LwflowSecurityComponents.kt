package com.example.ui.library.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.buttons.LwflowIconActionButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowDropdown
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSecondaryDark

/**
 * Category 19 — Security & Permissions
 * Password Strength Meter, Two-Factor OTP Input, Role Selector, Masked API Key Row,
 * Audit Log Entry Row, Session Lock Status Card, and Sensitive Action Approval Banner.
 */

enum class LwflowPasswordStrength(val label: String, val fraction: Float) {
  WEAK("Weak", 0.25f),
  FAIR("Fair", 0.5f),
  GOOD("Good", 0.75f),
  STRONG("Strong", 1f),
}

fun evaluatePasswordStrength(password: String): LwflowPasswordStrength {
  if (password.length < 6) return LwflowPasswordStrength.WEAK
  var score = 0
  if (password.length >= 10) score++
  if (password.any { it.isUpperCase() } && password.any { it.isLowerCase() }) score++
  if (password.any { it.isDigit() }) score++
  if (password.any { !it.isLetterOrDigit() }) score++
  return when {
    score >= 4 -> LwflowPasswordStrength.STRONG
    score >= 3 -> LwflowPasswordStrength.GOOD
    score >= 2 -> LwflowPasswordStrength.FAIR
    else -> LwflowPasswordStrength.WEAK
  }
}

fun maskSecretHint(secret: String): String {
  val clean = secret.trim()
  if (clean.length <= 4) return "••••"
  return "••••${clean.takeLast(4)}"
}

@Composable
fun LwflowPasswordStrengthMeter(
  password: String,
  modifier: Modifier = Modifier,
) {
  val strength = evaluatePasswordStrength(password)
  val color =
    when (strength) {
      LwflowPasswordStrength.WEAK -> MaterialTheme.colorScheme.error
      LwflowPasswordStrength.FAIR -> AmberWarning
      LwflowPasswordStrength.GOOD -> MaterialTheme.colorScheme.primary
      LwflowPasswordStrength.STRONG -> EmeraldSecondaryDark
    }
  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
      Text("Password Strength", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      Text(strength.label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = color)
    }
    LinearProgressIndicator(
      progress = { strength.fraction },
      color = color,
      modifier = Modifier.fillMaxWidth(),
    )
  }
}

@Composable
fun LwflowTwoFactorCodeInput(
  code: String,
  onCodeChange: (String) -> Unit,
  onVerify: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        LwflowIcon(icon = LwflowIcons.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text("Two-Factor Verification", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
      OutlinedTextField(
        value = code,
        onValueChange = { next -> onCodeChange(next.filter { it.isDigit() }.take(6)) },
        label = { Text("6-digit verification code") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      LwflowButton(
        label = "Verify Code",
        onClick = onVerify,
        enabled = code.length == 6,
        size = LwflowSize.SM,
      )
    }
  }
}

@Composable
fun LwflowRoleSelector(
  selectedRole: String,
  onSelectRole: (String) -> Unit,
  roles: List<String> = listOf("Owner", "Admin", "Builder", "Viewer"),
  modifier: Modifier = Modifier,
) {
  LwflowDropdown(
    label = "Access Role",
    options = roles,
    selectedOption = selectedRole,
    optionLabel = { it },
    onSelectOption = onSelectRole,
    modifier = modifier,
  )
}

@Composable
fun LwflowMaskedKeyRow(
  keyLabel: String,
  maskedHint: String,
  onRotateOrEdit: () -> Unit,
  onRevoke: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
      LwflowSlotRow(
        leading = { LwflowIcon(icon = LwflowIcons.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailing = {
          LwflowIconActionButton(icon = LwflowIcons.Pencil, contentDescription = "Edit $keyLabel", onClick = onRotateOrEdit)
          LwflowIconActionButton(icon = LwflowIcons.Trash2, contentDescription = "Revoke $keyLabel", onClick = onRevoke, variant = LwflowVariant.DESTRUCTIVE)
        },
      ) {
        Text(keyLabel, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(maskedHint.ifBlank { "Stored in Android Keystore" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Immutable
data class LwflowAuditLogEntry(
  val actor: String,
  val action: String,
  val timestamp: String,
  val isSensitive: Boolean = false,
)

@Composable
fun LwflowAuditLogRow(
  entry: LwflowAuditLogEntry,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    border = BorderStroke(1.dp, if (entry.isSensitive) AmberWarning.copy(alpha = 0.45f) else Color.Transparent),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(entry.action, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        Text("${entry.actor} • ${entry.timestamp}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
      if (entry.isSensitive) StatusPill("Sensitive", PillTone.WARNING)
    }
  }
}
