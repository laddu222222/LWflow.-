package com.example.ui.library.variants

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.library.designsystem.LwflowElevation
import com.example.ui.library.designsystem.LwflowOpacity
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonViolet

/**
 * Category 22 — Standardized Component Variants & Sizes shared across buttons, cards, badges, inputs, and overlays.
 */
enum class LwflowVariant(val label: String) {
  PRIMARY("Primary"),
  SECONDARY("Secondary"),
  TERTIARY("Tertiary"),
  OUTLINE("Outline"),
  GHOST("Ghost"),
  LINK("Link"),
  DESTRUCTIVE("Destructive"),
  SOFT("Soft"),
  ELEVATED("Elevated"),
  FLAT("Flat"),
  GLASS("Glass"),
  FROSTED_GLASS("Frosted Glass"),
  TRANSPARENT("Transparent"),
  FILLED("Filled"),
  INSET("Inset"),
}

enum class LwflowSize(
  val label: String,
  val minHeight: Dp,
  val horizontalPadding: Dp,
  val verticalPadding: Dp,
  val fontSize: TextUnit,
) {
  XS("XS", 36.dp, 10.dp, 6.dp, 12.sp),
  SM("SM", 42.dp, 12.dp, 8.dp, 13.sp),
  MD("MD", 48.dp, 16.dp, 12.dp, 14.sp),
  LG("LG", 54.dp, 20.dp, 14.dp, 16.sp),
  XL("XL", 60.dp, 24.dp, 16.dp, 18.sp),
}

@Immutable
data class LwflowResolvedVariantStyle(
  val containerColor: Color,
  val containerBrush: Brush? = null,
  val contentColor: Color,
  val border: BorderStroke? = null,
  val elevation: Dp = LwflowElevation.none,
)

@Composable
fun resolveLwflowVariantStyle(
  variant: LwflowVariant,
  enabled: Boolean = true,
): LwflowResolvedVariantStyle {
  val scheme = MaterialTheme.colorScheme
  val isDark = isDarkSurfaceTheme()

  val resolved =
    when (variant) {
      LwflowVariant.PRIMARY ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.primary,
          containerBrush = Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue)),
          contentColor = Color.White,
          elevation = LwflowElevation.low,
        )
      LwflowVariant.SECONDARY ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.secondaryContainer,
          contentColor = scheme.onSecondaryContainer,
          border = BorderStroke(1.dp, scheme.secondary.copy(alpha = 0.35f)),
        )
      LwflowVariant.TERTIARY ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.tertiaryContainer,
          contentColor = scheme.onTertiaryContainer,
          border = BorderStroke(1.dp, scheme.tertiary.copy(alpha = 0.35f)),
        )
      LwflowVariant.OUTLINE ->
        LwflowResolvedVariantStyle(
          containerColor = Color.Transparent,
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, scheme.outline),
        )
      LwflowVariant.GHOST ->
        LwflowResolvedVariantStyle(
          containerColor = Color.Transparent,
          contentColor = scheme.onSurfaceVariant,
        )
      LwflowVariant.LINK ->
        LwflowResolvedVariantStyle(
          containerColor = Color.Transparent,
          contentColor = scheme.primary,
        )
      LwflowVariant.DESTRUCTIVE ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.errorContainer,
          contentColor = scheme.onErrorContainer,
          border = BorderStroke(1.dp, scheme.error.copy(alpha = 0.45f)),
        )
      LwflowVariant.SOFT ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.primary.copy(alpha = LwflowOpacity.subtle),
          contentColor = scheme.primary,
        )
      LwflowVariant.ELEVATED ->
        LwflowResolvedVariantStyle(
          containerColor = if (isDark) GlassPanelElevatedDark else scheme.surface,
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, scheme.outline.copy(alpha = 0.4f)),
          elevation = LwflowElevation.high,
        )
      LwflowVariant.FLAT ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.surfaceVariant,
          contentColor = scheme.onSurfaceVariant,
        )
      LwflowVariant.GLASS ->
        LwflowResolvedVariantStyle(
          containerColor = if (isDark) GlassPanelTranslucentDark else scheme.surface.copy(alpha = LwflowOpacity.glass),
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.38f)),
          elevation = LwflowElevation.medium,
        )
      LwflowVariant.FROSTED_GLASS ->
        LwflowResolvedVariantStyle(
          containerColor = if (isDark) GlassPanelDark.copy(alpha = LwflowOpacity.frosted) else scheme.surface.copy(alpha = LwflowOpacity.frosted),
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, Brush.horizontalGradient(listOf(NeonViolet.copy(alpha = 0.55f), ElectricBlue.copy(alpha = 0.45f)))),
          elevation = LwflowElevation.low,
        )
      LwflowVariant.TRANSPARENT ->
        LwflowResolvedVariantStyle(
          containerColor = Color.Transparent,
          contentColor = scheme.onSurface,
        )
      LwflowVariant.FILLED ->
        LwflowResolvedVariantStyle(
          containerColor = scheme.surfaceVariant,
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, scheme.outlineVariant),
        )
      LwflowVariant.INSET ->
        LwflowResolvedVariantStyle(
          containerColor = if (isDark) Color(0xD90A061A) else scheme.surfaceVariant.copy(alpha = 0.65f),
          contentColor = scheme.onSurface,
          border = BorderStroke(1.dp, scheme.outlineVariant.copy(alpha = 0.55f)),
        )
    }

  return if (enabled) {
    resolved
  } else {
    resolved.copy(
      containerColor = scheme.surfaceVariant.copy(alpha = LwflowOpacity.disabled),
      containerBrush = null,
      contentColor = scheme.onSurface.copy(alpha = LwflowOpacity.disabled),
      border = resolved.border?.let { BorderStroke(1.dp, scheme.outline.copy(alpha = 0.25f)) },
      elevation = LwflowElevation.none,
    )
  }
}
