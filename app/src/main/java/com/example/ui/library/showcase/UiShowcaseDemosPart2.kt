package com.example.ui.library.showcase

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontChoice
import com.example.ui.library.accessibility.LwflowAccessibilityControlsPanel
import com.example.ui.library.accessibility.LwflowAccessibilityPreferences
import com.example.ui.library.accessibility.LwflowSkipToContentBar
import com.example.ui.library.accessibility.calculateContrastRatio
import com.example.ui.library.accessibility.lwflowSemanticHeading
import com.example.ui.library.anatomy.LwflowAnatomyFrame
import com.example.ui.library.anatomy.LwflowAnatomyPart
import com.example.ui.library.anatomy.LwflowDragHandle
import com.example.ui.library.anatomy.LwflowHelperText
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowRadius
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.interactions.LwflowInteractiveSurface
import com.example.ui.library.interactions.LwflowPinchZoomBox
import com.example.ui.library.interactions.LwflowShortcutHint
import com.example.ui.library.interactions.LwflowSwipeActionRow
import com.example.ui.library.layout.LwflowCard
import com.example.ui.library.layout.LwflowPanel
import com.example.ui.library.motion.LwflowAnimatedContainer
import com.example.ui.library.motion.LwflowPulseContainer
import com.example.ui.library.motion.LwflowShakeContainer
import com.example.ui.library.motion.LwflowShimmerPlaceholder
import com.example.ui.library.motion.LwflowSpinningContainer
import com.example.ui.library.motion.LwflowTransitionKind
import com.example.ui.library.registry.UiCategoryId
import com.example.ui.library.responsive.LwflowAdaptiveGrid
import com.example.ui.library.responsive.LwflowStickySectionHeader
import com.example.ui.library.security.LwflowAuditLogEntry
import com.example.ui.library.security.LwflowAuditLogRow
import com.example.ui.library.security.LwflowMaskedKeyRow
import com.example.ui.library.security.LwflowPasswordStrengthMeter
import com.example.ui.library.security.LwflowRoleSelector
import com.example.ui.library.security.LwflowTwoFactorCodeInput
import com.example.ui.library.security.maskSecretHint
import com.example.ui.library.states.LwflowComponentState
import com.example.ui.library.states.LwflowStatefulContent
import com.example.ui.library.states.resolveComponentStateStyle
import com.example.ui.library.system.LwflowBackgroundTaskRow
import com.example.ui.library.system.LwflowCacheStatusCard
import com.example.ui.library.system.LwflowDebugLogConsole
import com.example.ui.library.system.LwflowNetworkStatusBadge
import com.example.ui.library.system.LwflowServiceHealthRow
import com.example.ui.library.system.LwflowSystemErrorBoundaryCard
import com.example.ui.library.typography.LwflowBlockquote
import com.example.ui.library.typography.LwflowCaption
import com.example.ui.library.typography.LwflowCodeBlock
import com.example.ui.library.typography.LwflowFontSelector
import com.example.ui.library.typography.LwflowHeading
import com.example.ui.library.typography.LwflowHeadingLevel
import com.example.ui.library.typography.LwflowInlineCode
import com.example.ui.library.typography.LwflowParagraph
import com.example.ui.library.typography.LwflowRichText
import com.example.ui.library.typography.LwflowTextLink
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant

@Composable
fun UiShowcaseDemosPart2(
  category: UiCategoryId,
  selectedVariant: LwflowVariant,
  selectedSize: LwflowSize,
  selectedState: LwflowComponentState,
  onStatusToast: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md)) {
    when (category) {
      UiCategoryId.C13_TYPOGRAPHY -> {
        var fontChoice by remember { mutableStateOf(AppFontChoice.SYSTEM_DEFAULT) }
        LwflowHeading("Heading H1 Scale", level = LwflowHeadingLevel.H1)
        LwflowHeading("Heading H3 Sub-Section", level = LwflowHeadingLevel.H3)
        LwflowParagraph("Consistent typographic spacing paired with inline tokens and monochrome syntax blocks.")
        Row(horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
          LwflowInlineCode("workflow.run()")
          LwflowCaption("Caption • 11sp muted")
        }
        LwflowRichText(prefix = "Powered by ", highlighted = "LWflow Design Tokens", suffix = " across all screens.")
        LwflowBlockquote(quote = "Preserve intent, verify permissions, never invent workflow steps.", attribution = "LWflow Core Principle")
        LwflowTextLink(label = "Inspect Typography Guidelines", onClick = { onStatusToast("TextLink clicked") })
        LwflowCodeBlock(
          title = "SAMPLE JSON PAYLOAD",
          code = "{\n  \"trigger\": \"webhook\",\n  \"verified\": true\n}",
          onCopied = { onStatusToast("Copied JSON") },
        )
        LwflowFontSelector(selected = fontChoice, onSelect = { fontChoice = it })
      }

      UiCategoryId.C14_DESIGN_SYSTEM -> {
        LwflowPanel {
          Text("Spacing & Radii Tokens", fontWeight = FontWeight.Bold)
          Text("xs=${LwflowSpacing.xs}, sm=${LwflowSpacing.sm}, md=${LwflowSpacing.md}, lg=${LwflowSpacing.lg}, touch=${LwflowSpacing.minTouchTarget}")
          Text("Radius: lg=${LwflowRadius.lg}, xl=${LwflowRadius.xl}, pill=${LwflowRadius.pill}")
        }
        LwflowCard(variant = LwflowVariant.GLASS) { Text("Glass Surface Token") }
        LwflowCard(variant = LwflowVariant.FROSTED_GLASS) { Text("Frosted Glass Surface Token") }
      }

      UiCategoryId.C15_ANIMATION_MOTION -> {
        var visible by remember { mutableStateOf(true) }
        var shakeKey by remember { mutableIntStateOf(0) }
        Row(horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
          LwflowButton("Toggle Slide", onClick = { visible = !visible }, size = LwflowSize.SM)
          LwflowButton("Trigger Shake", onClick = { shakeKey++ }, variant = LwflowVariant.DESTRUCTIVE, size = LwflowSize.SM)
        }
        LwflowAnimatedContainer(visible = visible, kind = LwflowTransitionKind.SLIDE_VERTICAL) {
          LwflowPanel { Text("Animated Slide + Fade Container (<300ms)") }
        }
        LwflowShakeContainer(shakeKey = shakeKey) {
          LwflowPanel { Text("Shake target (shakeKey=$shakeKey)") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          LwflowPulseContainer(active = true) { LwflowPanel { Text("Pulse") } }
        }
        LwflowSpinningContainer(spinning = true) {
          LwflowIcon(icon = LwflowIcons.RefreshCw, contentDescription = "Spinning sync indicator")
        }
        LwflowShimmerPlaceholder(height = 48.dp)
      }

      UiCategoryId.C16_INTERACTIONS_GESTURES -> {
        var selected by remember { mutableStateOf(false) }
        LwflowInteractiveSurface(
          selected = selected,
          onClick = { selected = !selected },
          onLongPress = { onStatusToast("Long-press haptic fired!") },
          onDoubleTap = { onStatusToast("Double-tap detected!") },
        ) {
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Tap, Double-Tap, or Long-Press Me", fontWeight = FontWeight.SemiBold)
            LwflowShortcutHint(listOf("⌘", "K"))
          }
        }
        LwflowSwipeActionRow(onSwipedEnd = { onStatusToast("Swipe threshold triggered!") }) {
          LwflowPanel { Text("<- Swipe horizontally to trigger action ->") }
        }
        LwflowPinchZoomBox { scale ->
          LwflowPanel { Text("Pinch-to-Zoom Surface (scale=${String.format(java.util.Locale.US, "%.2f", scale)}x)") }
        }
      }

      UiCategoryId.C17_RESPONSIVE_MOBILE -> {
        LwflowStickySectionHeader(title = "Sticky Responsive Header", trailingText = "BoxWithConstraints")
        LwflowAdaptiveGrid(
          compactColumns = 1,
          mediumColumns = 2,
          expandedColumns = 3,
          items =
            listOf(
              { LwflowPanel { Text("Adaptive Item 1 (48dp+ targets)") } },
              { LwflowPanel { Text("Adaptive Item 2") } },
              { LwflowPanel { Text("Adaptive Item 3") } },
            ),
        )
      }

      UiCategoryId.C18_ACCESSIBILITY -> {
        var prefs by remember { mutableStateOf(LwflowAccessibilityPreferences()) }
        val ratio = calculateContrastRatio(Color.White, Color(0xFF0A0618))
        LwflowSkipToContentBar(onSkip = { onStatusToast("Skipped to primary content") })
        Text("Semantic Heading Sample", modifier = Modifier.lwflowSemanticHeading(), fontWeight = FontWeight.Bold)
        Text("Dark Navy Contrast Ratio: ${String.format(java.util.Locale.US, "%.1f", ratio)}:1 (WCAG AAA)")
        LwflowAccessibilityControlsPanel(preferences = prefs, onChange = { prefs = it })
      }

      UiCategoryId.C19_SECURITY_PERMISSIONS -> {
        var otp by remember { mutableStateOf("") }
        var role by remember { mutableStateOf("Admin") }
        LwflowPasswordStrengthMeter(password = "Lwflow!Secure99")
        LwflowTwoFactorCodeInput(code = otp, onCodeChange = { otp = it }, onVerify = { onStatusToast("Verified OTP $otp") })
        LwflowRoleSelector(selectedRole = role, onSelectRole = { role = it })
        LwflowMaskedKeyRow(
          keyLabel = "OpenAI Production Key",
          maskedHint = maskSecretHint("sk-live-secret-9988"),
          onRotateOrEdit = { onStatusToast("Rotate credential") },
          onRevoke = { onStatusToast("Revoke credential") },
        )
        LwflowAuditLogRow(
          entry = LwflowAuditLogEntry(actor = "Owner", action = "Approved Chrome click automation", timestamp = "2m ago", isSensitive = true),
        )
      }

      UiCategoryId.C20_SYSTEM_DEVELOPER -> {
        var online by remember { mutableStateOf(true) }
        var showBoundaryError by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LwflowNetworkStatusBadge(isOnline = online)
          LwflowButton("Toggle Offline", onClick = { online = !online }, size = LwflowSize.XS, variant = LwflowVariant.OUTLINE)
          LwflowButton("Toggle Error", onClick = { showBoundaryError = !showBoundaryError }, size = LwflowSize.XS, variant = LwflowVariant.DESTRUCTIVE)
        }
        LwflowSystemErrorBoundaryCard(
          errorMessage = if (showBoundaryError) "Timeout reaching MCP server." else null,
          onRetry = { showBoundaryError = false },
        ) {
          LwflowCacheStatusCard(cachedItemCount = 24, lastSyncedLabel = "Just now", onClearOrRefresh = { onStatusToast("Synced local cache") })
        }
        LwflowServiceHealthRow(serviceName = "Gemini AI Logic", endpointSummary = "Firebase App Check active", latencyMs = 142, isHealthy = true)
        LwflowBackgroundTaskRow(taskName = "Daily Invoice Sync", statusLabel = "Step 2 / 4", isActive = true, onStopOrCancel = { onStatusToast("Cancelled task") })
        LwflowDebugLogConsole(title = "RUNTIME LOGS", logLines = listOf("[INFO] Registry loaded 23 categories", "[OK] Icons mapped"), onCopied = { onStatusToast("Logs copied") })
      }

      UiCategoryId.C21_COMPONENT_ANATOMY -> {
        LwflowAnatomyFrame(
          showSeparators = true,
          header = {
            LwflowSlotRow(
              leading = { LwflowIcon(LwflowIcons.Code, contentDescription = null) },
              trailing = { Text("22 Parts", style = MaterialTheme.typography.labelSmall) },
            ) {
              Text("Standard Anatomy Frame", fontWeight = FontWeight.Bold)
            }
          },
          footer = { LwflowDragHandle() },
        ) {
          Text("Explicit slots: root -> wrapper -> container -> header/leading/body/trailing/footer.")
          LwflowHelperText(helperText = "Includes ${LwflowAnatomyPart.entries.size} standardized structural roles.")
        }
      }

      UiCategoryId.C22_COMPONENT_VARIANTS -> {
        Text("All ${LwflowVariant.entries.size} Variants & ${LwflowSize.entries.size} Sizes", fontWeight = FontWeight.Bold)
        LwflowVariant.entries.chunked(2).forEach { pair ->
          Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            pair.forEach { v ->
              LwflowButton(
                label = v.label,
                onClick = { onStatusToast("Variant ${v.label}") },
                variant = v,
                size = selectedSize,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      UiCategoryId.C23_COMPONENT_STATES -> {
        var mode by remember { mutableIntStateOf(0) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LwflowButton("Data", onClick = { mode = 0 }, size = LwflowSize.XS, variant = if (mode == 0) LwflowVariant.PRIMARY else LwflowVariant.OUTLINE)
          LwflowButton("Loading", onClick = { mode = 1 }, size = LwflowSize.XS, variant = if (mode == 1) LwflowVariant.PRIMARY else LwflowVariant.OUTLINE)
          LwflowButton("Error", onClick = { mode = 2 }, size = LwflowSize.XS, variant = if (mode == 2) LwflowVariant.PRIMARY else LwflowVariant.OUTLINE)
          LwflowButton("Empty", onClick = { mode = 3 }, size = LwflowSize.XS, variant = if (mode == 3) LwflowVariant.PRIMARY else LwflowVariant.OUTLINE)
        }
        LwflowStatefulContent(
          isLoading = mode == 1,
          errorMessage = if (mode == 2) "Simulated network interruption." else null,
          data = if (mode == 3) emptyList<String>() else listOf("Active Node Pipeline"),
          isEmpty = { it.isEmpty() },
          emptyTitle = "No records found",
          emptyActionLabel = "Restore",
          onEmptyAction = { mode = 0 },
          onRetry = { mode = 0 },
        ) { items ->
          val st = resolveComponentStateStyle(selectedState)
          LwflowCard(state = selectedState) {
            Text("Loaded ${items.first()} • State=${selectedState.label} (alpha=${st.alpha})")
          }
        }
      }

      else -> Unit
    }
  }
}
