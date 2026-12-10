package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.library.accessibility.calculateContrastRatio
import com.example.ui.library.anatomy.LwflowAnatomyPart
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowFormValidator
import com.example.ui.library.media.clampPdfPageIndex
import com.example.ui.library.media.formatMediaDurationMs
import com.example.ui.library.motion.LwflowMotionDuration
import com.example.ui.library.registry.UiCategoryId
import com.example.ui.library.registry.UiLibraryRegistry
import com.example.ui.library.responsive.LwflowWindowSizeClass
import com.example.ui.library.responsive.classifyWidthDp
import com.example.ui.library.security.LwflowPasswordStrength
import com.example.ui.library.security.evaluatePasswordStrength
import com.example.ui.library.security.maskSecretHint
import com.example.ui.library.states.LwflowComponentState
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LwflowUiLibraryTest {

  @Test
  fun registryCoversAll23CategoriesAndResolvesIcons() {
    assertEquals(23, UiCategoryId.entries.size)
    UiCategoryId.entries.forEach { category ->
      val docs = UiLibraryRegistry.componentsForCategory(category)
      assertTrue("Missing registry entries for ${category.folderName}", docs.isNotEmpty())
      assertTrue("Category icon missing in registry: ${category.lucideIconName}", LwflowIcons.registryByName.containsKey(category.lucideIconName))
      docs.forEach { doc ->
        assertTrue("Component icon missing in registry: ${doc.iconName}", LwflowIcons.registryByName.containsKey(doc.iconName))
      }
    }
  }

  @Test
  fun registrySearchMatchesAcrossCategories() {
    val chartMatches = UiLibraryRegistry.search("Heatmap")
    assertTrue(chartMatches.any { it.category == UiCategoryId.C12_CHARTS_VISUALIZATION })
    val all = UiLibraryRegistry.search("")
    assertEquals(UiLibraryRegistry.components.size, all.size)
  }

  @Test
  fun variantsSizesStatesAndAnatomyEnumCompleteness() {
    assertEquals(15, LwflowVariant.entries.size)
    assertEquals(5, LwflowSize.entries.size)
    assertEquals(16, LwflowComponentState.entries.size)
    assertEquals(22, LwflowAnatomyPart.entries.size)
    assertTrue(LwflowSpacing.minTouchTarget >= 48.dp)
    assertTrue(LwflowMotionDuration.NORMAL_MS < 300)
  }

  @Test
  fun formValidatorChecksRequiredEmailAndHttpsUrl() {
    assertNotNull(LwflowFormValidator.validateRequired("   ", "Name"))
    assertNull(LwflowFormValidator.validateRequired("LWflow", "Name"))

    assertNotNull(LwflowFormValidator.validateEmail("bad-email"))
    assertNull(LwflowFormValidator.validateEmail("dev@lwflow.app"))

    assertNotNull(LwflowFormValidator.validateHttpsUrl("http://example.com", allowLocalhost = true))
    assertNull(LwflowFormValidator.validateHttpsUrl("https://api.lwflow.dev"))
    assertNull(LwflowFormValidator.validateHttpsUrl("http://localhost:8080", allowLocalhost = true))
  }

  @Test
  fun securityHelpersScorePasswordsAndMaskSecrets() {
    assertEquals(LwflowPasswordStrength.WEAK, evaluatePasswordStrength("123"))
    assertEquals(LwflowPasswordStrength.STRONG, evaluatePasswordStrength("Lwflow!2026Secure"))
    assertEquals("••••", maskSecretHint("abc"))
    assertEquals("••••9988", maskSecretHint("sk-live-secret-9988"))
  }

  @Test
  fun responsiveBreakpointsAndWcagContrastRatioWork() {
    assertEquals(LwflowWindowSizeClass.COMPACT, classifyWidthDp(390.dp))
    assertEquals(LwflowWindowSizeClass.MEDIUM, classifyWidthDp(700.dp))
    assertEquals(LwflowWindowSizeClass.EXPANDED, classifyWidthDp(1024.dp))

    val darkContrast = calculateContrastRatio(Color.White, Color(0xFF0A0618))
    assertTrue("Expected high WCAG contrast ratio on dark navy surface, got $darkContrast", darkContrast >= 12f)
  }

  @Test
  fun mediaDurationFormattingAndPdfPageClampingWork() {
    assertEquals("00:00", formatMediaDurationMs(-500L))
    assertEquals("00:09", formatMediaDurationMs(9_000L))
    assertEquals("01:05", formatMediaDurationMs(65_000L))
    assertEquals("12:34", formatMediaDurationMs((12 * 60 + 34) * 1000L))

    assertEquals(0, clampPdfPageIndex(3, 0))
    assertEquals(0, clampPdfPageIndex(-2, 5))
    assertEquals(4, clampPdfPageIndex(9, 5))
    assertEquals(2, clampPdfPageIndex(2, 5))
  }
}
