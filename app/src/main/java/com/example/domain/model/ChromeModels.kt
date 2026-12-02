package com.example.domain.model

import android.os.Bundle
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

const val CHROME_HOME_URL = "about:newtab"

enum class DiscoverFeedTab(val label: String) {
  DISCOVER("Discover"),
  FOLLOWING("Following"),
}

val ALL_DISCOVER_TOPICS: List<String> =
  listOf("Technology", "AI", "Android & Dev", "World", "Science", "Business")

val DEFAULT_DISCOVER_TOPICS: Set<String> =
  setOf("Technology", "AI", "Android & Dev")

data class ChromeShortcutItem(
  val id: String = UUID.randomUUID().toString(),
  val title: String,
  val url: String,
  val brandKey: String = "",
) {
  fun toJson(): JSONObject =
    JSONObject()
      .put("id", id)
      .put("title", title)
      .put("url", url)
      .put("brandKey", brandKey)

  companion object {
    fun defaults(): List<ChromeShortcutItem> =
      listOf(
        ChromeShortcutItem(
          id = "shortcut_youtube",
          title = "YouTube",
          url = "https://m.youtube.com",
          brandKey = "youtube",
        ),
        ChromeShortcutItem(
          id = "shortcut_google",
          title = "Google",
          url = "https://www.google.com",
          brandKey = "google",
        ),
        ChromeShortcutItem(
          id = "shortcut_facebook",
          title = "Facebook",
          url = "https://m.facebook.com",
          brandKey = "facebook",
        ),
        ChromeShortcutItem(
          id = "shortcut_instagram",
          title = "Instagram",
          url = "https://www.instagram.com",
          brandKey = "instagram",
        ),
        ChromeShortcutItem(
          id = "shortcut_wikipedia",
          title = "Wikipedia",
          url = "https://en.m.wikipedia.org",
          brandKey = "wikipedia",
        ),
      )

    fun parseList(raw: String): List<ChromeShortcutItem> {
      if (raw.isBlank() || raw == "[]") return defaults()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            if (url.isNotBlank()) {
              add(
                ChromeShortcutItem(
                  id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                  title = obj.optString("title").ifBlank { url },
                  url = url,
                  brandKey = obj.optString("brandKey"),
                )
              )
            }
          }
        }
      }.getOrDefault(defaults())
    }

    fun serializeList(list: List<ChromeShortcutItem>): String =
      JSONArray(list.map { it.toJson() }).toString()

    fun normalizeUrl(rawUrl: String): String {
      val trimmed = rawUrl.trim()
      if (trimmed.isBlank()) return ""
      return if (
        trimmed.startsWith("https://", ignoreCase = true) ||
        trimmed.startsWith("http://", ignoreCase = true)
      ) {
        trimmed
      } else {
        "https://$trimmed"
      }
    }
  }
}

data class ChromeDiscoverArticle(
  val id: String,
  val title: String,
  val url: String,
  val source: String,
  val publishedLabel: String,
  val publishedEpochMs: Long,
  val imageUrl: String? = null,
  val summary: String = "",
)

data class BrowserTabState(
  val id: String = UUID.randomUUID().toString(),
  val url: String = CHROME_HOME_URL,
  val title: String = "Chrome Home",
  val isIncognito: Boolean = false,
  val canGoBack: Boolean = false,
  val canGoForward: Boolean = false,
  val isLoading: Boolean = false,
  val loadProgress: Int = 100,
  val errorMessage: String? = null,
  val failingUrl: String? = null,
  val savedState: Bundle? = null,
)

data class ChromeDownloadItem(
  val id: String = UUID.randomUUID().toString(),
  val downloadManagerId: Long = -1L,
  val fileName: String,
  val url: String,
  val mimeType: String = "application/octet-stream",
  val contentLengthBytes: Long = -1L,
  val status: String = "Queued",
  val createdAtEpochMs: Long = System.currentTimeMillis(),
) {
  fun toJson(): JSONObject =
    JSONObject()
      .put("id", id)
      .put("downloadManagerId", downloadManagerId)
      .put("fileName", fileName)
      .put("url", url)
      .put("mimeType", mimeType)
      .put("contentLengthBytes", contentLengthBytes)
      .put("status", status)
      .put("createdAtEpochMs", createdAtEpochMs)

  companion object {
    fun parseList(raw: String): List<ChromeDownloadItem> {
      if (raw.isBlank() || raw == "[]") return emptyList()
      return runCatching {
        val arr = JSONArray(raw)
        buildList {
          for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val url = obj.optString("url").trim()
            val fileName = obj.optString("fileName").trim()
            if (url.isNotBlank() && fileName.isNotBlank()) {
              add(
                ChromeDownloadItem(
                  id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                  downloadManagerId = obj.optLong("downloadManagerId", -1L),
                  fileName = fileName,
                  url = url,
                  mimeType = obj.optString("mimeType", "application/octet-stream"),
                  contentLengthBytes = obj.optLong("contentLengthBytes", -1L),
                  status = obj.optString("status", "Completed"),
                  createdAtEpochMs = obj.optLong("createdAtEpochMs", 0L),
                ),
              )
            }
          }
        }
      }.getOrDefault(emptyList())
    }

    fun serializeList(list: List<ChromeDownloadItem>): String =
      JSONArray(list.map { it.toJson() }).toString()
  }
}
