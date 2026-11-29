package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontChoice

data class LwflowThemePreset(
  val id: String,
  val name: String,
  val category: String,
  val primaryHex: Long,
  val secondaryHex: Long,
  val tertiaryHex: Long,
)

object LwflowThemeCatalog {
  val presets: List<LwflowThemePreset> =
    listOf(
      LwflowThemePreset("signature_lwflow", "Signature LWflow", "Signature", 0xFF4F46E5, 0xFF059669, 0xFF7C3AED),
      LwflowThemePreset("aurora_glass", "Aurora Glass", "Glass", 0xFF0EA5E9, 0xFF10B981, 0xFF8B5CF6),
      LwflowThemePreset("arctic_glass", "Arctic Glass", "Glass", 0xFF0284C7, 0xFF0D9488, 0xFF6366F1),
      LwflowThemePreset("emerald_glass", "Emerald Glass", "Glass", 0xFF059669, 0xFF0284C7, 0xFF14B8A6),
      LwflowThemePreset("rose_glass", "Rose Glass", "Glass", 0xFFE11D48, 0xFFDB2777, 0xFF9333EA),
      LwflowThemePreset("crystal_glass", "Crystal Glass", "Glass", 0xFF38BDF8, 0xFF2DD4BF, 0xFF818CF8),
      LwflowThemePreset("obsidian_glass", "Obsidian Glass", "Dark", 0xFF6366F1, 0xFF34D399, 0xFFA78BFA),
      LwflowThemePreset("midnight_luxury", "Midnight Luxury", "Dark", 0xFF3B82F6, 0xFFF59E0B, 0xFF8B5CF6),
      LwflowThemePreset("cosmic", "Cosmic", "Gradient", 0xFF7C3AED, 0xFFEC4899, 0xFF06B6D4),
      LwflowThemePreset("sapphire", "Sapphire", "Gem", 0xFF2563EB, 0xFF0EA5E9, 0xFF4F46E5),
      LwflowThemePreset("ruby", "Ruby", "Gem", 0xFFDC2626, 0xFFF97316, 0xFFBE185D),
      LwflowThemePreset("amethyst", "Amethyst", "Gem", 0xFF9333EA, 0xFFC084FC, 0xFF4F46E5),
      LwflowThemePreset("diamond", "Diamond", "Gem", 0xFF0369A1, 0xFF64748B, 0xFF0EA5E9),
      LwflowThemePreset("sunset", "Sunset", "Gradient", 0xFFEA580C, 0xFFF59E0B, 0xFFDB2777),
      LwflowThemePreset("ocean", "Ocean", "Nature", 0xFF0284C7, 0xFF06B6D4, 0xFF0D9488),
      LwflowThemePreset("lavender", "Lavender", "Pastel", 0xFF8B5CF6, 0xFFEC4899, 0xFF6366F1),
      LwflowThemePreset("solar", "Solar", "Bright", 0xFFD97706, 0xFFEA580C, 0xFF059669),
      LwflowThemePreset("carbon", "Carbon", "Dark", 0xFF475569, 0xFF10B981, 0xFF6366F1),
      LwflowThemePreset("graphite", "Graphite", "Minimal", 0xFF334155, 0xFF0284C7, 0xFF64748B),
      LwflowThemePreset("neon_violet", "Neon Violet", "Neon", 0xFF8B5CF6, 0xFF22D3EE, 0xFFF43F5E),
      LwflowThemePreset("deep_space", "Deep Space", "Dark", 0xFF4338CA, 0xFF06B6D4, 0xFFA855F7),
      LwflowThemePreset("galaxy_glow", "Galaxy Glow", "Gradient", 0xFF6D28D9, 0xFFEC4899, 0xFF3B82F6),
      LwflowThemePreset("aqua", "Aqua", "Fresh", 0xFF0891B2, 0xFF10B981, 0xFF3B82F6),
      LwflowThemePreset("frosted_silver", "Frosted Silver", "Minimal", 0xFF475569, 0xFF0EA5E9, 0xFF6366F1),
      LwflowThemePreset("golden_hour", "Golden Hour", "Warm", 0xFFB45309, 0xFFD97706, 0xFF0D9488),
      LwflowThemePreset("ocean_breeze", "Ocean Breeze", "Fresh", 0xFF0D9488, 0xFF0284C7, 0xFF22C55E),
      LwflowThemePreset("midnight_blue", "Midnight Blue", "Dark", 0xFF1D4ED8, 0xFF38BDF8, 0xFF6366F1),
      LwflowThemePreset("royal_purple", "Royal Purple", "Rich", 0xFF6B21A8, 0xFFF59E0B, 0xFF4F46E5),
      LwflowThemePreset("cyberpunk", "Cyberpunk", "Neon", 0xFFE11D48, 0xFF06B6D4, 0xFFFACC15),
      LwflowThemePreset("neon_matrix", "Neon Matrix", "Neon", 0xFF16A34A, 0xFF22C55E, 0xFF06B6D4),
      LwflowThemePreset("titanium", "Titanium", "Minimal", 0xFF3F3F46, 0xFF2563EB, 0xFF71717A),
      LwflowThemePreset("platinum", "Platinum", "Minimal", 0xFF52525B, 0xFF0EA5E9, 0xFF6366F1),
      LwflowThemePreset("champagne_gold", "Champagne Gold", "Luxury", 0xFFA16207, 0xFFCA8A04, 0xFF059669),
      LwflowThemePreset("copper_glow", "Copper Glow", "Warm", 0xFFC2410C, 0xFFEA580C, 0xFF0D9488),
      LwflowThemePreset("pearl_white", "Pearl White", "Minimal", 0xFF4F46E5, 0xFF0EA5E9, 0xFF14B8A6),
      LwflowThemePreset("snow_glass", "Snow Glass", "Glass", 0xFF2563EB, 0xFF06B6D4, 0xFF7C3AED),
      LwflowThemePreset("lavender_mist", "Lavender Mist", "Pastel", 0xFF7C3AED, 0xFF818CF8, 0xFFEC4899),
      LwflowThemePreset("peach_glow", "Peach Glow", "Warm", 0xFFEA580C, 0xFFF43F5E, 0xFFD97706),
      LwflowThemePreset("mint_frost", "Mint Frost", "Fresh", 0xFF059669, 0xFF14B8A6, 0xFF0284C7),
      LwflowThemePreset("sky_crystal", "Sky Crystal", "Glass", 0xFF0284C7, 0xFF38BDF8, 0xFF6366F1),
      LwflowThemePreset("nordic_frost", "Nordic Frost", "Minimal", 0xFF1E40AF, 0xFF0D9488, 0xFF64748B),
      LwflowThemePreset("desert_sand", "Desert Sand", "Warm", 0xFFB45309, 0xFF059669, 0xFFC2410C),
      LwflowThemePreset("mocha_luxury", "Mocha Luxury", "Warm", 0xFF78350F, 0xFFD97706, 0xFF0D9488),
      LwflowThemePreset("burgundy", "Burgundy", "Rich", 0xFF9F1239, 0xFFE11D48, 0xFF7C3AED),
      LwflowThemePreset("crimson_night", "Crimson Night", "Dark", 0xFFB91C1C, 0xFFF97316, 0xFF6366F1),
      LwflowThemePreset("electric_blue", "Electric Blue", "Neon", 0xFF2563EB, 0xFF06B6D4, 0xFF7C3AED),
      LwflowThemePreset("teal_horizon", "Teal Horizon", "Nature", 0xFF0F766E, 0xFF0284C7, 0xFF10B981),
      LwflowThemePreset("monochrome", "Monochrome", "Minimal", 0xFF18181B, 0xFF52525B, 0xFF3F3F46),
      LwflowThemePreset("holographic", "Holographic", "Gradient", 0xFF6366F1, 0xFF06B6D4, 0xFFEC4899),
      LwflowThemePreset("emerald_forest", "Emerald Forest", "Nature", 0xFF047857, 0xFF16A34A, 0xFF0284C7),
    )

  fun findById(id: String): LwflowThemePreset =
    presets.firstOrNull { it.id == id } ?: presets.first()
}

private fun presetColorScheme(preset: LwflowThemePreset, darkTheme: Boolean): ColorScheme {
  if (preset.id == "signature_lwflow") {
    return if (darkTheme) {
      darkColorScheme(
        primary = IndigoPrimaryDark,
        onPrimary = OnIndigoPrimaryDark,
        primaryContainer = IndigoContainerDark,
        onPrimaryContainer = OnIndigoContainerDark,
        secondary = EmeraldSecondaryDark,
        onSecondary = OnEmeraldSecondaryDark,
        secondaryContainer = EmeraldContainerDark,
        onSecondaryContainer = OnEmeraldContainerDark,
        tertiary = VioletTertiaryDark,
        onTertiary = OnVioletTertiaryDark,
        tertiaryContainer = VioletContainerDark,
        onTertiaryContainer = OnVioletContainerDark,
        background = DarkBackground,
        onBackground = DarkOnSurface,
        surface = DarkSurface,
        onSurface = DarkOnSurface,
        surfaceVariant = DarkSurfaceVariant,
        onSurfaceVariant = DarkOnSurfaceVariant,
        outline = DarkOutline,
        outlineVariant = DarkOutlineVariant,
        error = ErrorDark,
        errorContainer = ErrorContainerDark,
        onErrorContainer = OnErrorContainerDark,
      )
    } else {
      lightColorScheme(
        primary = IndigoPrimary,
        onPrimary = OnIndigoPrimary,
        primaryContainer = IndigoContainer,
        onPrimaryContainer = OnIndigoContainer,
        secondary = EmeraldSecondary,
        onSecondary = OnEmeraldSecondary,
        secondaryContainer = EmeraldContainer,
        onSecondaryContainer = OnEmeraldContainer,
        tertiary = VioletTertiary,
        onTertiary = OnVioletTertiary,
        tertiaryContainer = VioletContainer,
        onTertiaryContainer = OnVioletContainer,
        background = LightBackground,
        onBackground = LightOnSurface,
        surface = LightSurface,
        onSurface = LightOnSurface,
        surfaceVariant = LightSurfaceVariant,
        onSurfaceVariant = LightOnSurfaceVariant,
        outline = LightOutline,
        outlineVariant = LightOutlineVariant,
        error = ErrorLight,
        errorContainer = ErrorContainerLight,
        onErrorContainer = OnErrorContainerLight,
      )
    }
  }

  val basePrimary = Color(preset.primaryHex)
  val baseSecondary = Color(preset.secondaryHex)
  val baseTertiary = Color(preset.tertiaryHex)

  return if (darkTheme) {
    val lightPrimary = Color(
      red = (basePrimary.red * 0.65f + 0.35f).coerceIn(0f, 1f),
      green = (basePrimary.green * 0.65f + 0.35f).coerceIn(0f, 1f),
      blue = (basePrimary.blue * 0.65f + 0.35f).coerceIn(0f, 1f),
    )
    darkColorScheme(
      primary = lightPrimary,
      onPrimary = Color(0xFF0B1120),
      primaryContainer = basePrimary.copy(alpha = 0.28f),
      onPrimaryContainer = Color(0xFFF1F5F9),
      secondary = baseSecondary,
      onSecondary = Color(0xFF042F2E),
      secondaryContainer = baseSecondary.copy(alpha = 0.24f),
      onSecondaryContainer = Color(0xFFECFDF5),
      tertiary = baseTertiary,
      onTertiary = Color(0xFF1E1B4B),
      tertiaryContainer = baseTertiary.copy(alpha = 0.25f),
      onTertiaryContainer = Color(0xFFF5F3FF),
      background = DarkBackground,
      onBackground = DarkOnSurface,
      surface = DarkSurface,
      onSurface = DarkOnSurface,
      surfaceVariant = DarkSurfaceVariant,
      onSurfaceVariant = DarkOnSurfaceVariant,
      outline = DarkOutline,
      outlineVariant = DarkOutlineVariant,
      error = ErrorDark,
      errorContainer = ErrorContainerDark,
      onErrorContainer = OnErrorContainerDark,
    )
  } else {
    lightColorScheme(
      primary = basePrimary,
      onPrimary = Color.White,
      primaryContainer = basePrimary.copy(alpha = 0.14f),
      onPrimaryContainer = Color(0xFF0F172A),
      secondary = baseSecondary,
      onSecondary = Color.White,
      secondaryContainer = baseSecondary.copy(alpha = 0.14f),
      onSecondaryContainer = Color(0xFF064E3B),
      tertiary = baseTertiary,
      onTertiary = Color.White,
      tertiaryContainer = baseTertiary.copy(alpha = 0.14f),
      onTertiaryContainer = Color(0xFF3B0764),
      background = LightBackground,
      onBackground = LightOnSurface,
      surface = LightSurface,
      onSurface = LightOnSurface,
      surfaceVariant = basePrimary.copy(alpha = 0.08f),
      onSurfaceVariant = LightOnSurfaceVariant,
      outline = LightOutline,
      outlineVariant = LightOutlineVariant,
      error = ErrorLight,
      errorContainer = ErrorContainerLight,
      onErrorContainer = OnErrorContainerLight,
    )
  }
}

fun buildLwflowShapes(cornerRadiusDp: Int = 14): Shapes {
  val base = cornerRadiusDp.coerceIn(6, 26)
  return Shapes(
    small = RoundedCornerShape((base - 4).coerceAtLeast(4).dp),
    medium = RoundedCornerShape(base.dp),
    large = RoundedCornerShape((base + 6).dp),
    extraLarge = RoundedCornerShape((base + 12).dp),
  )
}

val LwflowShapes = buildLwflowShapes(14)

@Composable
fun LWflowTheme(
  darkTheme: Boolean = isSystemInDarkTheme(),
  themePresetId: String = "signature_lwflow",
  fontChoice: AppFontChoice = AppFontChoice.PLUS_JAKARTA_SANS,
  cornerRadiusDp: Int = 14,
  dynamicColor: Boolean = false,
  content: @Composable () -> Unit,
) {
  val preset = remember(themePresetId) { LwflowThemeCatalog.findById(themePresetId) }
  val colorScheme =
    if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val context = LocalContext.current
      if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    } else {
      remember(preset, darkTheme) { presetColorScheme(preset, darkTheme) }
    }
  val typography = remember(fontChoice) { buildLwflowTypography(fontChoice) }
  val shapes = remember(cornerRadiusDp) { buildLwflowShapes(cornerRadiusDp) }

  MaterialTheme(
    colorScheme = colorScheme,
    typography = typography,
    shapes = shapes,
    content = content,
  )
}
