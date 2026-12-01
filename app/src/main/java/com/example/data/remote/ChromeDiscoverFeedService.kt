package com.example.data.remote

import android.util.Log
import android.util.Xml
import com.example.domain.model.ChromeDiscoverArticle
import com.example.domain.model.DEFAULT_DISCOVER_TOPICS
import com.example.domain.model.DiscoverFeedTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

object ChromeDiscoverFeedService {
  private const val TAG = "ChromeDiscoverFeed"

  private data class FeedSpec(
    val url: String,
    val sourceLabel: String,
  )

  private val httpClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
      .connectTimeout(10, TimeUnit.SECONDS)
      .readTimeout(12, TimeUnit.SECONDS)
      .followRedirects(true)
      .build()
  }

  private val imgSrcRegex =
    Pattern.compile("<img[^>]+src=[\"']([^\"']+)[\"']", Pattern.CASE_INSENSITIVE)
  private val htmlTagRegex = Pattern.compile("<[^>]+>")

  private val datePatterns =
    listOf(
      "EEE, dd MMM yyyy HH:mm:ss Z",
      "EEE, dd MMM yyyy HH:mm:ss zzz",
      "dd MMM yyyy HH:mm:ss Z",
      "yyyy-MM-dd'T'HH:mm:ss'Z'",
      "yyyy-MM-dd'T'HH:mm:ssXXX",
      "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
      "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
    )

  suspend fun fetchFeed(
    tab: DiscoverFeedTab,
    topics: Set<String>,
  ): Result<List<ChromeDiscoverArticle>> =
    withContext(Dispatchers.IO) {
      val specs = specsFor(tab, topics)
      if (specs.isEmpty()) {
        return@withContext Result.success(emptyList())
      }

      val results =
        coroutineScope {
          specs.map { spec ->
            async {
              fetchSingleFeed(spec)
            }
          }.awaitAll()
        }

      val combined =
        results
          .flatMap { it.getOrElse { emptyList() } }
          .distinctBy { it.url.trimEnd('/').lowercase() }
          .sortedByDescending { it.publishedEpochMs }
          .take(28)

      if (combined.isNotEmpty()) {
        Result.success(combined)
      } else {
        val firstFailure = results.firstOrNull { it.isFailure }?.exceptionOrNull()
        Result.failure(
          firstFailure
            ?: IllegalStateException("Unable to load live Discover news. Check your connection and try again.")
        )
      }
    }

  private fun specsFor(
    tab: DiscoverFeedTab,
    topics: Set<String>,
  ): List<FeedSpec> {
    val activeTopics = topics.ifEmpty { DEFAULT_DISCOVER_TOPICS }
    return when (tab) {
      DiscoverFeedTab.DISCOVER -> {
        buildList {
          add(FeedSpec("https://feeds.bbci.co.uk/news/rss.xml", "BBC News"))
          add(FeedSpec("https://techcrunch.com/feed/", "TechCrunch"))
          add(FeedSpec("https://www.theverge.com/rss/index.xml", "The Verge"))
          if ("World" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/world/rss.xml", "BBC World"))
          }
          if ("Science" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/science_and_environment/rss.xml", "BBC Science"))
          }
          if ("Business" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/business/rss.xml", "BBC Business"))
          }
        }.distinctBy { it.url }
      }
      DiscoverFeedTab.FOLLOWING -> {
        buildList {
          if ("Android & Dev" in activeTopics) {
            add(FeedSpec("https://android-developers.googleblog.com/feeds/posts/default?alt=rss", "Android Developers"))
            add(FeedSpec("https://github.blog/feed/", "GitHub Blog"))
          }
          if ("Technology" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/technology/rss.xml", "BBC Tech"))
            add(FeedSpec("https://feeds.arstechnica.com/arstechnica/index", "Ars Technica"))
          }
          if ("AI" in activeTopics) {
            add(
              FeedSpec(
                "https://news.google.com/rss/search?q=artificial+intelligence&hl=en-US&gl=US&ceid=US:en",
                "Google News • AI",
              )
            )
          }
          if ("World" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/world/rss.xml", "BBC World"))
          }
          if ("Science" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/science_and_environment/rss.xml", "BBC Science"))
          }
          if ("Business" in activeTopics) {
            add(FeedSpec("https://feeds.bbci.co.uk/news/business/rss.xml", "BBC Business"))
          }
        }.distinctBy { it.url }
      }
    }
  }

  private fun fetchSingleFeed(spec: FeedSpec): Result<List<ChromeDiscoverArticle>> {
    return try {
      val request =
        Request.Builder()
          .url(spec.url)
          .get()
          .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) LWflowChrome/1.0")
          .header("Accept", "application/rss+xml, application/atom+xml, application/xml, text/xml;q=0.9")
          .build()
      httpClient.newCall(request).execute().use { resp ->
        val xml = resp.body?.string().orEmpty()
        if (!resp.isSuccessful || xml.isBlank()) {
          return Result.failure(IllegalStateException("${spec.sourceLabel} returned HTTP ${resp.code}"))
        }
        val items = parseFeedXml(xml, spec.sourceLabel)
        Result.success(items)
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Log.w(TAG, "Failed fetching ${spec.url}: ${e.message}")
      Result.failure(e)
    }
  }

  internal fun parseFeedXml(
    xml: String,
    fallbackSource: String,
    nowMs: Long = System.currentTimeMillis(),
  ): List<ChromeDiscoverArticle> {
    val articles = mutableListOf<ChromeDiscoverArticle>()
    val parser = Xml.newPullParser()
    parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
    parser.setInput(StringReader(xml))

    var inItem = false
    var isAtomEntry = false
    var currentTag = ""
    var title = ""
    var link = ""
    var source = ""
    var pubDateRaw = ""
    var imageUrl: String? = null
    var descriptionHtml = ""

    fun flushItem() {
      val cleanTitle = decodeHtml(title).trim()
      val cleanUrl = link.trim()
      if (cleanTitle.isNotBlank() && (cleanUrl.startsWith("https://") || cleanUrl.startsWith("http://"))) {
        val cleanImage =
          imageUrl?.trim()?.takeIf { it.startsWith("https://") || it.startsWith("http://") }
            ?: extractImageFromHtml(descriptionHtml)
        val epoch = parseEpochMs(pubDateRaw).let { if (it > 0L) it else nowMs }
        val resolvedSource = decodeHtml(source).trim().ifBlank { fallbackSource }
        articles.add(
          ChromeDiscoverArticle(
            id = "${cleanUrl.hashCode()}_${articles.size}",
            title = cleanTitle,
            url = cleanUrl,
            source = resolvedSource,
            publishedLabel = formatRelativeTime(epoch, nowMs),
            publishedEpochMs = epoch,
            imageUrl = cleanImage,
            summary = stripHtml(descriptionHtml).take(160),
          )
        )
      }
    }

    var eventType = parser.eventType
    while (eventType != XmlPullParser.END_DOCUMENT) {
      when (eventType) {
        XmlPullParser.START_TAG -> {
          val tagName = parser.name.orEmpty().lowercase(Locale.US)
          currentTag = tagName
          if (tagName == "item" || tagName == "entry") {
            inItem = true
            isAtomEntry = (tagName == "entry")
            title = ""
            link = ""
            source = ""
            pubDateRaw = ""
            imageUrl = null
            descriptionHtml = ""
          } else if (inItem) {
            when (tagName) {
              "media:thumbnail", "media:content" -> {
                val u = parser.getAttributeValue(null, "url").orEmpty()
                if (imageUrl.isNullOrBlank() && u.startsWith("http")) {
                  imageUrl = u
                }
              }
              "enclosure" -> {
                val type = parser.getAttributeValue(null, "type").orEmpty()
                val u = parser.getAttributeValue(null, "url").orEmpty()
                if (imageUrl.isNullOrBlank() && u.startsWith("http") && (type.isBlank() || type.startsWith("image/"))) {
                  imageUrl = u
                }
              }
              "link" -> {
                val href = parser.getAttributeValue(null, "href").orEmpty()
                val rel = parser.getAttributeValue(null, "rel").orEmpty()
                if (isAtomEntry && href.isNotBlank() && (rel.isBlank() || rel == "alternate")) {
                  link = href
                }
              }
            }
          }
        }
        XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
          if (inItem) {
            val text = parser.text.orEmpty()
            when (currentTag) {
              "title" -> title += text
              "link" -> if (link.isBlank()) link += text
              "source", "dc:creator", "author", "name" -> if (source.isBlank()) source += text
              "pubdate", "published", "updated", "dc:date" -> if (pubDateRaw.isBlank()) pubDateRaw += text
              "description", "content:encoded", "content", "summary" -> descriptionHtml += text
            }
          }
        }
        XmlPullParser.END_TAG -> {
          val tagName = parser.name.orEmpty().lowercase(Locale.US)
          if (tagName == "item" || tagName == "entry") {
            flushItem()
            inItem = false
          }
          currentTag = ""
        }
      }
      eventType = parser.next()
    }
    return articles
  }

  private fun extractImageFromHtml(html: String): String? {
    if (html.isBlank()) return null
    val matcher = imgSrcRegex.matcher(html)
    while (matcher.find()) {
      val candidate = matcher.group(1)?.trim().orEmpty()
      if (candidate.startsWith("https://") || candidate.startsWith("http://")) {
        if (!candidate.contains("pixel", ignoreCase = true) && !candidate.contains("1x1")) {
          return candidate
        }
      }
    }
    return null
  }

  private fun parseEpochMs(raw: String): Long {
    val clean = raw.trim()
    if (clean.isBlank()) return 0L
    for (pattern in datePatterns) {
      val parsed =
        runCatching {
          SimpleDateFormat(pattern, Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = true
          }.parse(clean)?.time
        }.getOrNull()
      if (parsed != null && parsed > 0L) return parsed
    }
    return 0L
  }

  internal fun formatRelativeTime(epochMs: Long, nowMs: Long = System.currentTimeMillis()): String {
    val diffMs = (nowMs - epochMs).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
      mins < 1L -> "Just now"
      mins < 60L -> "${mins}m"
      hours < 24L -> "${hours}h"
      days < 7L -> "${days}d"
      else -> SimpleDateFormat("MMM d", Locale.US).format(java.util.Date(epochMs))
    }
  }

  private fun stripHtml(html: String): String {
    if (html.isBlank()) return ""
    return decodeHtml(htmlTagRegex.matcher(html).replaceAll(" "))
      .replace(Regex("\\s+"), " ")
      .trim()
  }

  private fun decodeHtml(input: String): String =
    input
      .replace("&amp;", "&")
      .replace("&quot;", "\"")
      .replace("&#39;", "'")
      .replace("&apos;", "'")
      .replace("&lt;", "<")
      .replace("&gt;", ">")
      .replace("&nbsp;", " ")
}
