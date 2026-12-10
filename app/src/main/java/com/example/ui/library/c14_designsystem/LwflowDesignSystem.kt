package com.example.ui.library.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkOutline
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.DarkSurfaceVariant
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.EmeraldSecondaryDark
import com.example.ui.theme.ErrorDark
import com.example.ui.theme.GlassBorderBlue
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassBorderViolet
import com.example.ui.theme.GlassMidnightBottom
import com.example.ui.theme.GlassMidnightMid
import com.example.ui.theme.GlassMidnightTop
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright

/**
 * Category 14 — Centralized Design System Tokens for spacing, radius, opacity, elevation,
 * gradients, glassmorphism surfaces, and semantic color variables.
 */
object LwflowSpacing {
  val none: Dp = 0.dp
  val xxs: Dp = 2.dp
  val xs: Dp = 4.dp
  val sm: Dp = 8.dp
  val md: Dp = 12.dp
  val lg: Dp = 16.dp
  val xl: Dp = 24.dp
  val xxl: Dp = 32.dp
  val xxxl: Dp = 48.dp
  val minTouchTarget: Dp = 48.dp
}

object LwflowRadius {
  val none: Dp = 0.dp
  val xs: Dp = 6.dp
  val sm: Dp = 8.dp
  val md: Dp = 12.dp
  val lg: Dp = 16.dp
  val xl: Dp = 22.dp
  val xxl: Dp = 28.dp
  val pill: Dp = 999.dp
}

object LwflowOpacity {
  const val disabled: Float = 0.38f
  const val subtle: Float = 0.14f
  const val softFill: Float = 0.22f
  const val medium: Float = 0.55f
  const val frosted: Float = 0.72f
  const val glass: Float = 0.85f
  const val elevated: Float = 0.94f
  const val scrim: Float = 0.58f
}

object LwflowElevation {
  val none: Dp = 0.dp
  val low: Dp = 2.dp
  val medium: Dp = 6.dp
  val high: Dp = 12.dp
  val floating: Dp = 16.dp
}

@Immutable
data class LwflowSemanticPalette(
  val backgroundTop: Color = GlassMidnightTop,
  val backgroundMid: Color = GlassMidnightMid,
  val backgroundBottom: Color = GlassMidnightBottom,
  val glassPanel: Color = GlassPanelTranslucentDark,
  val glassPanelElevated: Color = GlassPanelElevatedDark,
  val glassPanelSolid: Color = GlassPanelDark,
  val accentPrimary: Color = NeonViolet,
  val accentPrimaryBright: Color = NeonVioletBright,
  val accentSecondary: Color = ElectricBlue,
  val accentCyan: Color = NeonCyan,
  val success: Color = EmeraldSecondaryDark,
  val warning: Color = AmberWarning,
  val danger: Color = ErrorDark,
  val borderViolet: Color = GlassBorderViolet,
  val borderBlue: Color = GlassBorderBlue,
  val borderSubtle: Color = GlassBorderSubtle,
)

object LwflowDesignTokens {
  val palette: LwflowSemanticPalette = LwflowSemanticPalette()

  fun primaryGradient(): Brush = Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue))

  fun canvasGradient(): Brush = Brush.verticalGradient(listOf(GlassMidnightTop, GlassMidnightMid, GlassMidnightBottom))

  fun neonBorderGradient(alpha: Float = 0.55f): Brush =
    Brush.horizontalGradient(listOf(NeonViolet.copy(alpha = alpha), ElectricBlue.copy(alpha = alpha)))

  fun subtleGlowGradient(color: Color = NeonViolet, alpha: Float = 0.18f): Brush =
    Brush.linearGradient(listOf(color.copy(alpha = alpha), Color.Transparent))
}

@Composable
fun Modifier.lwflowGlassSurface(
  shape: Shape = MaterialTheme.shapes.large,
  frosted: Boolean = false,
  highlighted: Boolean = false,
): Modifier {
  val isDark = isDarkSurfaceTheme()
  val bg =
    when {
      isDark && frosted -> GlassPanelDark.copy(alpha = LwflowOpacity.frosted)
      isDark -> GlassPanelTranslucentDark
      frosted -> MaterialTheme.colorScheme.surface.copy(alpha = LwflowOpacity.frosted)
      else -> MaterialTheme.colorScheme.surface.copy(alpha = LwflowOpacity.elevated)
    }
  val borderBrush =
    when {
      highlighted -> LwflowDesignTokens.neonBorderGradient(0.75f)
      isDark -> Brush.linearGradient(listOf(DarkOutline.copy(alpha = 0.65f), NeonViolet.copy(alpha = 0.25f)))
      else -> Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outline))
    }
  return this
    .clip(shape)
    .background(bg, shape)
    .border(width = 1.dp, brush = borderBrush, shape = shape)
}

@Composable
fun LwflowThemeVariablesSummary(): Map<String, String> =
  mapOf(
    "foundation.bg" to "#${DarkBackground.value.toString(16)}",
    "foundation.surface" to "#${DarkSurface.value.toString(16)}",
    "foundation.surfaceVariant" to "#${DarkSurfaceVariant.value.toString(16)}",
    "accent.neonViolet" to "#${NeonViolet.value.toString(16)}",
    "accent.electricBlue" to "#${ElectricBlue.value.toString(16)}",
    "accent.neonCyan" to "#${NeonCyan.value.toString(16)}",
    "spacing.grid" to "4dp / 8dp / 12dp / 16dp / 24dp / 32dp",
    "radius.scale" to "6dp / 8dp / 12dp / 16dp / 22dp / pill",
  )
