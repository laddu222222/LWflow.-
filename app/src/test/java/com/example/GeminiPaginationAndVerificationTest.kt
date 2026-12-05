package com.example

import com.example.data.remote.ai.AiAdapterRouter
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelDiscoveryClient
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiSecretStore
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

private class PaginationTestSecretStore : AiSecretStore {
  val secrets = linkedMapOf<String, String>()
  override fun storeSecret(alias: String, rawSecret: String): Boolean {
    secrets[alias] = rawSecret
    return true
  }

  override fun readSecret(alias: String): String? = secrets[alias]

  override fun deleteSecret(alias: String) {
    secrets.remove(alias)
  }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiPaginationAndVerificationTest {

  private fun parseQueryParams(rawQuery: String?): Map<String, String> {
    if (rawQuery.isNullOrBlank()) return emptyMap()
    return rawQuery.split("&").mapNotNull { pair ->
      val idx = pair.indexOf('=')
      if (idx <= 0) null
      else {
        val k = URLDecoder.decode(pair.substring(0, idx), "UTF-8")
        val v = URLDecoder.decode(pair.substring(idx + 1), "UTF-8")
        k to v
      }
    }.toMap()
  }

  // Scenario 1: Single-page response with no nextPageToken
  @Test
  fun singlePageResponse_withoutNextPageToken_returnsCompleteResult() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var requestCount = 0
    var capturedKey: String? = null
    server.createContext("/v1beta/models") { exchange ->
      requestCount++
      capturedKey = exchange.requestHeaders.getFirst("x-goog-api-key")
      val body =
        """
        {
          "models": [
            {
              "name": "models/gemini-2.5-flash",
              "displayName": "Gemini 2.5 Flash",
              "description": "Fast multimodal model",
              "inputTokenLimit": 1048576,
              "outputTokenLimit": 65536,
              "supportedGenerationMethods": ["generateContent", "countTokens"]
            },
            {
              "name": "models/gemini-2.5-pro",
              "displayName": "Gemini 2.5 Pro",
              "supportedGenerationMethods": ["generateContent"]
            }
          ]
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = PaginationTestSecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())
      val res =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-single-page-test",
          rawBaseUrl = "http://127.0.0.1:$port/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(1, requestCount)
      assertEquals("AIza-single-page-test", capturedKey)
      assertTrue(res.usedLiveApi)
      assertTrue(res.isComplete)
      assertFalse(res.isPartialResult)
      assertEquals(1, res.pagesFetched)
      assertNull(res.errorMessage)
      assertEquals(listOf("gemini-2.5-flash", "gemini-2.5-pro"), res.models.map { it.id })
      assertEquals(1048576, res.models.first().inputTokenLimit)
      assertEquals(65536, res.models.first().outputTokenLimit)
      assertEquals("Fast multimodal model", res.models.first().description)
    } finally {
      server.stop(0)
    }
  }

  // Scenario 2: Multi-page response exceeding legacy 5-page limit (e.g. 7 pages)
  @Test
  fun multiPageResponse_fetchesBeyondFivePagesUntilExhausted() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val requestedTokens = mutableListOf<String?>()
    server.createContext("/v1beta/models") { exchange ->
      val params = parseQueryParams(exchange.requestURI.rawQuery)
      val token = params["pageToken"]
      requestedTokens += token
      val pageIdx = token?.removePrefix("tok_page_")?.toIntOrNull() ?: 1
      val nextTokenJson =
        if (pageIdx < 7) ""","nextPageToken": "tok_page_${pageIdx + 1}"""" else ""
      val body =
        """
        {
          "models": [
            {
              "name": "models/gemini-model-$pageIdx",
              "displayName": "Gemini Model $pageIdx",
              "supportedGenerationMethods": ["generateContent"]
            }
          ]
          $nextTokenJson
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter())
      val res =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-multi-7-pages",
          rawBaseUrl = "http://127.0.0.1:$port/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(res.isComplete)
      assertFalse(res.isPartialResult)
      assertEquals(7, res.pagesFetched)
      assertEquals(7, res.models.size)
      assertEquals((1..7).map { "gemini-model-$it" }, res.models.map { it.id })
      assertEquals(
        listOf(null, "tok_page_2", "tok_page_3", "tok_page_4", "tok_page_5", "tok_page_6", "tok_page_7"),
        requestedTokens,
      )
    } finally {
      server.stop(0)
    }
  }

  // Scenario 3: Duplicate model IDs across pages deduplicate while merging metadata
  @Test
  fun duplicateModelIdsAcrossPages_deduplicatesAndMergesMetadata() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/v1beta/models") { exchange ->
      val token = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      val body =
        when (token) {
          null ->
            """
            {
              "models": [
                {
                  "name": "models/gemini-2.5-pro",
                  "supportedGenerationMethods": ["generateContent"]
                },
                {
                  "name": "models/text-embedding-004",
                  "displayName": "Text Embedding 004",
                  "supportedGenerationMethods": ["embedContent"]
                }
              ],
              "nextPageToken": "p2"
            }
            """
          else ->
            """
            {
              "models": [
                {
                  "name": "models/Gemini-2.5-Pro",
                  "displayName": "Gemini 2.5 Pro",
                  "description": "Flagship reasoning",
                  "inputTokenLimit": 2000000,
                  "supportedGenerationMethods": ["generateContent", "countTokens"]
                },
                {
                  "name": "models/gemini-2.5-flash",
                  "displayName": "Gemini 2.5 Flash",
                  "supportedGenerationMethods": ["generateContent"]
                }
              ]
            }
            """
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter())
      val res =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-dedupe-test",
          rawBaseUrl = "http://127.0.0.1:$port/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(res.isComplete)
      assertEquals(3, res.models.size)
      val pro = res.models.first { it.id.equals("gemini-2.5-pro", ignoreCase = true) }
      assertEquals("Gemini 2.5 Pro", pro.displayName)
      assertEquals("Flagship reasoning", pro.description)
      assertEquals(2000000, pro.inputTokenLimit)
      assertTrue(pro.supportedMethods.contains("generateContent"))
      assertTrue(pro.supportedMethods.contains("countTokens"))
    } finally {
      server.stop(0)
    }
  }

  // Scenario 4: Empty page handling (intermediate empty page + all-empty catalog)
  @Test
  fun emptyPageResponses_handledGracefullyWithAndWithoutContinuation() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/intermediate-empty/v1beta/models") { exchange ->
      val token = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      val body =
        when (token) {
          null -> """{"models": [], "nextPageToken": "page2"}"""
          "page2" -> """{"nextPageToken": "page3"}""" // Protobuf-omitted empty array
          else ->
            """
            {
              "models": [
                {"name": "models/gemini-2.5-flash", "displayName": "Gemini 2.5 Flash", "supportedGenerationMethods": ["generateContent"]}
              ]
            }
            """
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/all-empty/v1beta/models") { exchange ->
      val body = """{"models": []}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = PaginationTestSecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      val recovered =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-empty-intermediate",
          rawBaseUrl = "http://127.0.0.1:$port/intermediate-empty/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(recovered.isComplete)
      assertEquals(3, recovered.pagesFetched)
      assertEquals(listOf("gemini-2.5-flash"), recovered.models.map { it.id })

      val allEmpty =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-all-empty",
          rawBaseUrl = "http://127.0.0.1:$port/all-empty/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertFalse(allEmpty.usedLiveApi)
      assertTrue(allEmpty.models.isEmpty())
      assertNotNull(allEmpty.errorMessage)
    } finally {
      server.stop(0)
    }
  }

  // Scenario 5: Missing, empty string "", and explicit JSON null nextPageToken
  @Test
  fun missingEmptyAndJsonNullNextPageTokens_stopCleanlyWithoutExtraRequests() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var emptyStringHits = 0
    var jsonNullHits = 0

    server.createContext("/empty-token/v1beta/models") { exchange ->
      emptyStringHits++
      val body =
        """
        {
          "models": [{"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]}],
          "nextPageToken": "   "
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/null-token/v1beta/models") { exchange ->
      jsonNullHits++
      val body =
        """
        {
          "models": [{"name": "models/gemini-2.5-pro", "supportedGenerationMethods": ["generateContent"]}],
          "nextPageToken": null
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter())

      val emptyTokenRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-empty-token",
          rawBaseUrl = "http://127.0.0.1:$port/empty-token/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(1, emptyStringHits)
      assertTrue(emptyTokenRes.isComplete)
      assertEquals(1, emptyTokenRes.models.size)

      val nullTokenRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-null-token",
          rawBaseUrl = "http://127.0.0.1:$port/null-token/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(1, jsonNullHits)
      assertTrue(nullTokenRes.isComplete)
      assertEquals("gemini-2.5-pro", nullTokenRes.models.single().id)
    } finally {
      server.stop(0)
    }
  }

  // Scenario 6: Repeated page token loop prevention
  @Test
  fun repeatedPageToken_stopsSafelyAndMarksPartialResult() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var directRepeatHits = 0
    var cycleHits = 0

    server.createContext("/repeat-same/v1beta/models") { exchange ->
      directRepeatHits++
      val body =
        """
        {
          "models": [{"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]}],
          "nextPageToken": "loop_tok"
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/repeat-cycle/v1beta/models") { exchange ->
      cycleHits++
      val tok = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      val body =
        when (tok) {
          null ->
            """
            {
              "models": [{"name": "models/gemini-a", "supportedGenerationMethods": ["generateContent"]}],
              "nextPageToken": "tok1"
            }
            """
          "tok1" ->
            """
            {
              "models": [{"name": "models/gemini-b", "supportedGenerationMethods": ["generateContent"]}],
              "nextPageToken": "tok2"
            }
            """
          else ->
            """
            {
              "models": [{"name": "models/gemini-c", "supportedGenerationMethods": ["generateContent"]}],
              "nextPageToken": "tok1"
            }
            """
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter())

      val directRepeat =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-repeat-1",
          rawBaseUrl = "http://127.0.0.1:$port/repeat-same/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(2, directRepeatHits)
      assertTrue(directRepeat.usedLiveApi)
      assertTrue(directRepeat.isPartialResult)
      assertFalse(directRepeat.isComplete)
      assertTrue(directRepeat.errorMessage.orEmpty().contains("repeated page token", ignoreCase = true))

      val cycleRepeat =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-repeat-cycle",
          rawBaseUrl = "http://127.0.0.1:$port/repeat-cycle/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(3, cycleHits)
      assertTrue(cycleRepeat.isPartialResult)
      assertFalse(cycleRepeat.isComplete)
      assertEquals(3, cycleRepeat.pagesFetched)
      assertEquals(listOf("gemini-a", "gemini-b", "gemini-c"), cycleRepeat.models.map { it.id })
    } finally {
      server.stop(0)
    }
  }

  // Scenario 7: Maximum-page safety limit
  @Test
  fun maxPageSafetyLimit_stopsAtConfiguredLimitAndFlagsPartial() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var hits = 0
    server.createContext("/v1beta/models") { exchange ->
      hits++
      val body =
        """
        {
          "models": [{"name": "models/gemini-limit-$hits", "supportedGenerationMethods": ["generateContent"]}],
          "nextPageToken": "next_$hits"
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter(maxGooglePages = 3))
      val res =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-limit-test",
          rawBaseUrl = "http://127.0.0.1:$port/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertEquals(3, hits)
      assertEquals(3, res.pagesFetched)
      assertTrue(res.usedLiveApi)
      assertTrue(res.isPartialResult)
      assertFalse(res.isComplete)
      assertEquals(listOf("gemini-limit-1", "gemini-limit-2", "gemini-limit-3"), res.models.map { it.id })
      assertTrue(res.errorMessage.orEmpty().contains("maximum pagination limit", ignoreCase = true))
    } finally {
      server.stop(0)
    }
  }

  // Scenario 8: HTTP/API failure on a later page preserves partial pages on 5xx, fails cleanly on 401
  @Test
  fun laterPageHttpFailure_preservesPartialOn500_andFailsCompletelyOn401() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/fail500/v1beta/models") { exchange ->
      val tok = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      if (tok == null) {
        val body =
          """
          {
            "models": [{"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]}],
            "nextPageToken": "page2"
          }
          """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
      } else {
        val err = """{"error":{"message":"Upstream backend failure"}}""".toByteArray(StandardCharsets.UTF_8)
        exchange.sendResponseHeaders(500, err.size.toLong())
        exchange.responseBody.use { it.write(err) }
      }
    }
    server.createContext("/fail401/v1beta/models") { exchange ->
      val tok = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      if (tok == null) {
        val body =
          """
          {
            "models": [{"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]}],
            "nextPageToken": "page2"
          }
          """.trimIndent().toByteArray(StandardCharsets.UTF_8)
        exchange.sendResponseHeaders(200, body.size.toLong())
        exchange.responseBody.use { it.write(body) }
      } else {
        val err = """{"error":{"message":"API key expired"}}""".toByteArray(StandardCharsets.UTF_8)
        exchange.sendResponseHeaders(401, err.size.toLong())
        exchange.responseBody.use { it.write(err) }
      }
    }
    server.start()

    try {
      val port = server.address.port

      val store500 = PaginationTestSecretStore()
      val service500 = AiModelService(store500, AiAdapterRouter())
      val partialRes =
        service500.connectAndFetchDirectModels(
          rawApiKey = "AIza-later-500",
          rawBaseUrl = "http://127.0.0.1:$port/fail500/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(partialRes.usedLiveApi)
      assertTrue(partialRes.isPartialResult)
      assertFalse(partialRes.isComplete)
      assertEquals(1, partialRes.pagesFetched)
      assertEquals(listOf("gemini-2.5-flash"), partialRes.models.map { it.id })
      assertTrue(partialRes.errorMessage.orEmpty().contains("Partial model list", ignoreCase = true))

      val store401 = PaginationTestSecretStore()
      val service401 = AiModelService(store401, AiAdapterRouter())
      val authFailRes =
        service401.connectAndFetchDirectModels(
          rawApiKey = "AIza-later-401",
          rawBaseUrl = "http://127.0.0.1:$port/fail401/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertFalse(authFailRes.usedLiveApi)
      assertTrue(authFailRes.models.isEmpty())
      assertFalse(authFailRes.isComplete)
      assertNull(store401.readSecret(AiModelService.DIRECT_CONNECTION_SECRET_ALIAS))
    } finally {
      server.stop(0)
    }
  }

  // Scenario 9: Malformed JSON or missing/invalid response fields
  @Test
  fun malformedJsonAndMissingFields_returnClearErrorsOrPartialResults() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/badjson/v1beta/models") { exchange ->
      val body = """{not valid json""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/missingfields/v1beta/models") { exchange ->
      val body = """{"unexpected": true}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/page2bad/v1beta/models") { exchange ->
      val tok = parseQueryParams(exchange.requestURI.rawQuery)["pageToken"]
      val body =
        if (tok == null) {
          """{"models": [{"name": "models/gemini-2.5-flash", "supportedGenerationMethods": ["generateContent"]}], "nextPageToken": "p2"}"""
        } else {
          """{"models": "not-an-array"}"""
        }.toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(PaginationTestSecretStore(), AiAdapterRouter())

      val badJson =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-bad-json",
          rawBaseUrl = "http://127.0.0.1:$port/badjson/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertFalse(badJson.usedLiveApi)
      assertTrue(badJson.models.isEmpty())
      assertTrue(badJson.errorMessage.orEmpty().contains("malformed JSON", ignoreCase = true))

      val missingFields =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-missing-fields",
          rawBaseUrl = "http://127.0.0.1:$port/missingfields/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertFalse(missingFields.usedLiveApi)
      assertTrue(missingFields.models.isEmpty())
      assertTrue(missingFields.errorMessage.orEmpty().contains("without a models array", ignoreCase = true))

      val page2Malformed =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-page2-bad",
          rawBaseUrl = "http://127.0.0.1:$port/page2bad/v1beta",
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(page2Malformed.usedLiveApi)
      assertTrue(page2Malformed.isPartialResult)
      assertEquals(listOf("gemini-2.5-flash"), page2Malformed.models.map { it.id })
      assertTrue(page2Malformed.errorMessage.orEmpty().contains("malformed models array", ignoreCase = true))
    } finally {
      server.stop(0)
    }
  }

  // Scenario 10: Models with different supportedGenerationMethods & accurate verification dispatch
  @Test
  fun differentSupportedGenerationMethods_detectedAccuratelyAndVerifiedWithMatchingEndpoint() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    val calledPaths = mutableListOf<String>()

    server.createContext("/v1beta/models") { exchange ->
      val path = exchange.requestURI.path
      calledPaths += path
      val body =
        when {
          path == "/v1beta/models" ->
            """
            {
              "models": [
                {"name": "models/gemini-2.5-flash", "displayName": "Gemini 2.5 Flash", "supportedGenerationMethods": ["generateContent"]},
                {"name": "models/text-embedding-004", "displayName": "Text Embedding 004", "supportedGenerationMethods": ["embedContent"]},
                {"name": "models/imagen-3.0-generate-002", "displayName": "Imagen 3", "supportedGenerationMethods": ["predict"]},
                {"name": "models/veo-2.0-generate-001", "displayName": "Veo 2", "supportedGenerationMethods": ["predictLongRunning"]},
                {"name": "models/gemini-live-2.5", "displayName": "Gemini Live", "supportedGenerationMethods": ["bidiGenerateContent"]},
                {"name": "models/aqa", "displayName": "AQA", "supportedGenerationMethods": ["generateAnswer"]},
                {"name": "models/gemini-legacy-001", "displayName": "Legacy", "supportedGenerationMethods": []}
              ]
            }
            """
          path == "/v1beta/models/gemini-2.5-flash:generateContent" ->
            """{"candidates":[{"content":{"parts":[{"text":"OK"}]}}]}"""
          path == "/v1beta/models/text-embedding-004:embedContent" ->
            """{"embedding":{"values":[0.1,0.2,0.3]}}"""
          path == "/v1beta/models/imagen-3.0-generate-002" ->
            """{"name":"models/imagen-3.0-generate-002","supportedGenerationMethods":["predict"]}"""
          path == "/v1beta/models/veo-2.0-generate-001" ->
            """{"name":"models/veo-2.0-generate-001","supportedGenerationMethods":["predictLongRunning"]}"""
          path == "/v1beta/models/gemini-live-2.5" ->
            """{"name":"models/gemini-live-2.5","supportedGenerationMethods":["bidiGenerateContent"]}"""
          else -> "{}"
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = PaginationTestSecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())
      val baseUrl = "http://127.0.0.1:$port/v1beta"

      val discovery =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-methods-test",
          rawBaseUrl = baseUrl,
          formatOverride = AiProtocol.GOOGLE_GEMINI,
        )
      assertTrue(discovery.isComplete)
      assertEquals(7, discovery.models.size)

      val byId = discovery.models.associateBy { it.id }
      assertTrue(AiCapability.CHAT in byId.getValue("gemini-2.5-flash").capabilities)
      assertEquals(setOf(AiCapability.EMBEDDING), byId.getValue("text-embedding-004").capabilities)
      assertTrue(AiCapability.IMAGE in byId.getValue("imagen-3.0-generate-002").capabilities)
      assertFalse(AiCapability.CHAT in byId.getValue("imagen-3.0-generate-002").capabilities)
      assertTrue(AiCapability.VIDEO in byId.getValue("veo-2.0-generate-001").capabilities)
      assertFalse(AiCapability.CHAT in byId.getValue("veo-2.0-generate-001").capabilities)
      assertEquals(setOf(AiCapability.AUDIO), byId.getValue("gemini-live-2.5").capabilities)
      assertEquals(setOf(AiCapability.CHAT), byId.getValue("aqa").capabilities)
      assertEquals(
        listOf(AiModelDiscoveryClient.GOOGLE_NONE_SUPPORTED_MARKER),
        byId.getValue("gemini-legacy-001").supportedMethods,
      )

      // Test generateContent model
      val flashOutcome =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = byId.getValue("gemini-2.5-flash"),
          endpointBaseUrl = baseUrl,
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertTrue(flashOutcome.testResult!!.ok)
      assertEquals(AiModelConnectionStatus.CONNECTED, flashOutcome.savedConfig?.status)
      assertTrue("/v1beta/models/gemini-2.5-flash:generateContent" in calledPaths)

      // Test embedContent model uses :embedContent, NOT :generateContent, and rejects generateWithConfiguredModel
      val embedOutcome =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = byId.getValue("text-embedding-004"),
          endpointBaseUrl = baseUrl,
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertTrue(embedOutcome.testResult!!.ok)
      assertTrue("/v1beta/models/text-embedding-004:embedContent" in calledPaths)
      assertFalse("/v1beta/models/text-embedding-004:generateContent" in calledPaths)
      val chatWithEmbed =
        service.generateWithConfiguredModel(
          models = embedOutcome.updatedModels,
          systemPrompt = "",
          messages = listOf(AiChatTurn(isUser = true, text = "Hello")),
        )
      assertTrue(chatWithEmbed.isFailure)

      // Test predict & predictLongRunning & bidiGenerateContent verify via metadata GET, not generateContent
      val imagenOutcome =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = byId.getValue("imagen-3.0-generate-002"),
          endpointBaseUrl = baseUrl,
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertTrue(imagenOutcome.testResult!!.ok)
      assertTrue("/v1beta/models/imagen-3.0-generate-002" in calledPaths)
      assertFalse("/v1beta/models/imagen-3.0-generate-002:generateContent" in calledPaths)

      val veoOutcome =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = byId.getValue("veo-2.0-generate-001"),
          endpointBaseUrl = baseUrl,
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertTrue(veoOutcome.testResult!!.ok)
      assertTrue("/v1beta/models/veo-2.0-generate-001" in calledPaths)

      // Test legacy model with empty supportedGenerationMethods: [] fails with clear message
      val legacyOutcome =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = byId.getValue("gemini-legacy-001"),
          endpointBaseUrl = baseUrl,
          protocol = AiProtocol.GOOGLE_GEMINI,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertFalse(legacyOutcome.testResult!!.ok)
      assertEquals(AiModelConnectionStatus.FAILED, legacyOutcome.savedConfig?.status)
      assertTrue(
        legacyOutcome.testResult.errorMessage.orEmpty().contains("no supported generation methods", ignoreCase = true)
      )
    } finally {
      server.stop(0)
    }
  }
}
