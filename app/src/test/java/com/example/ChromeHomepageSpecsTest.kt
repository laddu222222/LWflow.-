package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.remote.ChromeDiscoverFeedService
import com.example.domain.model.BrowserTabState
import com.example.domain.model.ChromeDiscoverArticle
import com.example.domain.model.ChromeShortcutItem
import com.example.domain.model.DiscoverFeedTab
import com.example.domain.model.UiState
import com.example.ui.screens.ChromeAutomationScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ChromeHomepageSpecsTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun chromeShortcuts_defaultsAndSerializationRoundTrip() {
    val defaults = ChromeShortcutItem.defaults()
    assertEquals(listOf("YouTube", "Google", "Facebook", "Instagram", "Wikipedia"), defaults.map { it.title })
    assertEquals("https://github.com", ChromeShortcutItem.normalizeUrl("github.com"))
    val roundTrip = ChromeShortcutItem.parseList(ChromeShortcutItem.serializeList(defaults))
    assertEquals(defaults.size, roundTrip.size)
    assertEquals("youtube", roundTrip.first().brandKey)
  }

  @Test
  fun discoverFeedParser_parsesRssAndAtomWithThumbnailsAndRelativeTimes() {
    val nowMs = 1_764_580_000_000L // fixed clock for deterministic check
    val rssXml =
      """
      <?xml version="1.0" encoding="UTF-8"?>
      <rss version="2.0" xmlns:media="http://search.yahoo.com/mrss/">
        <channel>
          <title>Tech Feed</title>
          <item>
            <title>Android Studio &amp; Compose Updates</title>
            <link>https://android-developers.googleblog.com/2026/compose-update</link>
            <source>Android Developers</source>
            <media:thumbnail url="https://example.com/thumb1.jpg" />
          </item>
        </channel>
      </rss>
      """.trimIndent()
    val rssParsed = ChromeDiscoverFeedService.parseFeedXml(rssXml, "Fallback", nowMs)
    assertEquals(1, rssParsed.size)
    assertEquals("Android Studio & Compose Updates", rssParsed.first().title)
    assertEquals("Android Developers", rssParsed.first().source)
    assertEquals("https://example.com/thumb1.jpg", rssParsed.first().imageUrl)

    val atomXml =
      """
      <?xml version="1.0" encoding="utf-8"?>
      <feed xmlns="http://www.w3.org/2005/Atom">
        <entry>
          <title>Modern Web Standards</title>
          <link rel="alternate" href="https://example.org/web-standards" />
          <author><name>The Verge</name></author>
          <content type="html">&lt;img src="https://example.org/hero.png" /&gt; Summary</content>
        </entry>
      </feed>
      """.trimIndent()
    val atomParsed = ChromeDiscoverFeedService.parseFeedXml(atomXml, "Verge Fallback", nowMs)
    assertEquals(1, atomParsed.size)
    assertEquals("https://example.org/web-standards", atomParsed.first().url)
    assertEquals("https://example.org/hero.png", atomParsed.first().imageUrl)
    assertEquals("The Verge", atomParsed.first().source)
    assertTrue(ChromeDiscoverFeedService.formatRelativeTime(nowMs - 2 * 3600_000L, nowMs) == "2h")
  }

  @Test
  @Config(sdk = [34], qualifiers = "w390dp-h844dp")
  fun chromeHomepage_rendersToolbarGoogleLogoShortcutsAndDiscoverOnPhone() {
    renderChromeHomepage()
    composeRule.onNodeWithTag("chrome_home_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_address_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_bookmark_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_tabs_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_more_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_google_logo").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_home_search_bar").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_home_mic_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_home_lens_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_youtube").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_google").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_facebook").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_instagram").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_wikipedia").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_add_shortcut_button").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_discover_tab").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_following_tab").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_discover_settings").assertIsDisplayed()
    composeRule.onNodeWithText("Live headline from Discover").assertIsDisplayed()
  }

  @Test
  @Config(sdk = [34], qualifiers = "w900dp-h700dp")
  fun chromeHomepage_rendersResponsivelyOnTablet() {
    renderChromeHomepage()
    composeRule.onNodeWithTag("chrome_google_logo").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_shortcut_youtube").assertIsDisplayed()
    composeRule.onNodeWithTag("chrome_add_shortcut_button").assertIsDisplayed()
    composeRule.onNodeWithText("Live headline from Discover").assertIsDisplayed()
  }

  private fun renderChromeHomepage() {
    val sampleLiveStories =
      listOf(
        ChromeDiscoverArticle(
          id = "art_1",
          title = "Live headline from Discover",
          url = "https://feeds.bbci.co.uk/news/sample",
          source = "BBC News",
          publishedLabel = "1h",
          publishedEpochMs = 1_764_576_400_000L,
          imageUrl = null,
        )
      )
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        ChromeAutomationScreen(
          dashboardState = UiState.Loading as UiState<WorkspaceDashboardSnapshot>,
          httpTestState = HttpTestUiState(),
          shortcuts = ChromeShortcutItem.defaults(),
          browserTabs = listOf(BrowserTabState()),
          activeTabIndex = 0,
          discoverTab = DiscoverFeedTab.DISCOVER,
          discoverArticlesState = UiState.Success(sampleLiveStories),
          onRunHttpTest = { _, _, _, _, _, _ -> },
          onSaveRelayConnector = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
          onCopied = {},
        )
      }
    }
  }
}
