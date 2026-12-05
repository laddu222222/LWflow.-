package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.remote.ai.AiAdapterRouter
import com.example.data.remote.ai.AiCatalogModel
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.AiSecretStore
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.ui.screens.AiModelsScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.DirectApiConnectionUiState
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets

private class InMemorySecretStore : AiSecretStore {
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
class AiModelsAndAdaptersTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun directConnectionResolution_autoDetectsEndpointFromKeyAndValidatesUrlsAndHeaders() {
    val gemini = AiProviderRegistry.resolveDirectConnection("AIzaSyTestKey123").getOrThrow()
    assertEquals("https://generativelanguage.googleapis.com/v1beta", gemini.baseUrl)
    assertEquals(AiProtocol.GOOGLE_GEMINI, gemini.protocol)
    assertEquals(AiAuthScheme.X_GOOG_API_KEY, gemini.authScheme)

    val aqKey = AiProviderRegistry.resolveDirectConnection("AQ.SyntheticGoogleAiStudioKey123").getOrThrow()
    assertEquals("https://generativelanguage.googleapis.com/v1beta", aqKey.baseUrl)
    assertEquals("Google Gemini API", aqKey.apiLabel)
    assertEquals(AiProtocol.GOOGLE_GEMINI, aqKey.protocol)
    assertEquals(AiAuthScheme.X_GOOG_API_KEY, aqKey.authScheme)

    val anthropic = AiProviderRegistry.resolveDirectConnection("sk-ant-api03-xyz").getOrThrow()
    assertEquals("https://api.anthropic.com/v1", anthropic.baseUrl)
    assertEquals(AiProtocol.ANTHROPIC_MESSAGES, anthropic.protocol)
    assertEquals(AiAuthScheme.X_API_KEY, anthropic.authScheme)

    val groq = AiProviderRegistry.resolveDirectConnection("gsk_test123").getOrThrow()
    assertEquals("https://api.groq.com/openai/v1", groq.baseUrl)
    assertEquals(AiProtocol.OPENAI_COMPATIBLE, groq.protocol)

    val openai = AiProviderRegistry.resolveDirectConnection("sk-proj-test123").getOrThrow()
    assertEquals("https://api.openai.com/v1", openai.baseUrl)
    assertEquals(AiProtocol.OPENAI_COMPATIBLE, openai.protocol)

    val huggingFace = AiProviderRegistry.resolveDirectConnection("hf_syntheticToken123").getOrThrow()
    assertEquals("https://router.huggingface.co/v1", huggingFace.baseUrl)
    assertEquals("Hugging Face API", huggingFace.apiLabel)
    assertEquals(AiProtocol.OPENAI_COMPATIBLE, huggingFace.protocol)
    assertEquals(AiAuthScheme.BEARER, huggingFace.authScheme)
    assertEquals(
      "Hugging Face API",
      AiProviderRegistry.deriveEndpointLabel("https://router.huggingface.co/v1", AiProtocol.OPENAI_COMPATIBLE),
    )

    // Unknown prefix without Base URL asks for Endpoint URL clearly without leaking key
    val unknown = AiProviderRegistry.resolveDirectConnection("custom-opaque-secret-token")
    assertTrue(unknown.isFailure)
    assertFalse(unknown.exceptionOrNull()?.message.orEmpty().contains("custom-opaque-secret-token"))

    // URL and header validation checks
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("http://api.example.com/v1").isFailure)
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("https://user:pass@api.example.com/v1").isFailure)
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("https://api.example.com/v1?foo=bar").isFailure)

    val validRemote = AiProviderRegistry.validateCustomEndpointUrl("https://api.example.com/v1/chat/completions")
    assertTrue(validRemote.isSuccess)
    assertEquals("https://api.example.com/v1", validRemote.getOrThrow())

    val localOllama =
      AiProviderRegistry.validateCustomEndpointUrl(
        rawUrl = "http://10.0.2.2:11434/v1",
        allowLocalHttp = true,
      )
    assertTrue(localOllama.isSuccess)

    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("" to "val")).isFailure)
    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("Bad Header" to "val")).isFailure)
    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("X-Test" to "a\nb")).isFailure)

    val cleanHeaders = AiProviderRegistry.validateCustomHeaders(mapOf(" X-Org " to " lwflow "))
    assertTrue(cleanHeaders.isSuccess)
    assertEquals(mapOf("X-Org" to "lwflow"), cleanHeaders.getOrThrow())
  }

  @Test
  fun directModelDiscovery_fetchesLiveModelsWithNamesIdsAndPagination_andStoresKeyOnSuccess() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var capturedAnthropicKey: String? = null
    var capturedGoogleKey: String? = null

    server.createContext("/openai/v1/models") { exchange ->
      val body =
        """
        {
          "data": [
            {"id": "gpt-4o", "name": "GPT-4o"},
            {"id": "gpt-image-1"},
            {"id": "text-embedding-3-large"},
            {"id": "whisper-1"},
            {"id": "Qwen/Qwen2.5-VL-7B-Instruct", "architecture": {"input_modalities": ["text", "image"]}}
          ]
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/anthropic/v1/models") { exchange ->
      capturedAnthropicKey = exchange.requestHeaders.getFirst("x-api-key")
      val query = exchange.requestURI.rawQuery.orEmpty()
      val body =
        if (!query.contains("after_id=claude-sonnet-4-20250514")) {
          """
          {
            "data": [
              {"id": "claude-sonnet-4-20250514", "display_name": "Claude Sonnet 4"}
            ],
            "has_more": true,
            "last_id": "claude-sonnet-4-20250514"
          }
          """
        } else {
          """
          {
            "data": [
              {"id": "claude-haiku-3-5", "display_name": "Claude 3.5 Haiku"}
            ],
            "has_more": false
          }
          """
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/gemini/v1beta/models") { exchange ->
      capturedGoogleKey = exchange.requestHeaders.getFirst("x-goog-api-key")
      val query = exchange.requestURI.rawQuery.orEmpty()
      val body =
        if (!query.contains("pageToken=page2")) {
          """
          {
            "models": [
              {"name": "models/gemini-2.5-flash", "displayName": "Gemini 2.5 Flash", "supportedGenerationMethods": ["generateContent"]}
            ],
            "nextPageToken": "page2"
          }
          """
        } else {
          """
          {
            "models": [
              {"name": "models/text-embedding-004", "displayName": "Text Embedding 004", "supportedGenerationMethods": ["embedContent"]}
            ]
          }
          """
        }.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/vertex/v1beta1/publishers/google/models") { exchange ->
      capturedGoogleKey = exchange.requestHeaders.getFirst("x-goog-api-key")
      val body =
        """
        {
          "publisherModels": [
            {
              "name": "publishers/google/models/gemini-2.5-pro",
              "displayName": "Gemini 2.5 Pro",
              "supportedActions": ["generateContent"]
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
      val secretStore = InMemorySecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      val openaiRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "sk-test-openai-live",
          rawBaseUrl = "http://127.0.0.1:$port/openai/v1",
        )
      assertTrue(openaiRes.usedLiveApi)
      assertNull(openaiRes.errorMessage)
      assertEquals(5, openaiRes.models.size)
      assertEquals("GPT-4o", openaiRes.models.first { it.id == "gpt-4o" }.displayName)
      assertTrue(openaiRes.models.first { it.id == "gpt-image-1" }.capabilities.contains(AiCapability.IMAGE))
      assertTrue(openaiRes.models.first { it.id == "text-embedding-3-large" }.capabilities.contains(AiCapability.EMBEDDING))
      assertTrue(openaiRes.models.first { it.id == "whisper-1" }.capabilities.contains(AiCapability.AUDIO))
      val hfModel = openaiRes.models.first { it.id == "Qwen/Qwen2.5-VL-7B-Instruct" }
      assertEquals("Qwen", hfModel.ownedBy)
      assertTrue(hfModel.capabilities.contains(AiCapability.VISION))
      assertEquals("sk-test-openai-live", secretStore.readSecret(AiModelService.DIRECT_CONNECTION_SECRET_ALIAS))

      val anthropicRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "sk-ant-key-123",
          rawBaseUrl = "http://127.0.0.1:$port/anthropic/v1",
        )
      assertEquals("sk-ant-key-123", capturedAnthropicKey)
      assertTrue(anthropicRes.usedLiveApi)
      assertEquals(2, anthropicRes.models.size)
      assertEquals("Claude Sonnet 4", anthropicRes.models.first { it.id == "claude-sonnet-4-20250514" }.displayName)
      assertEquals("Claude 3.5 Haiku", anthropicRes.models.first { it.id == "claude-haiku-3-5" }.displayName)

      val googleRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "AIza-studio-test",
          rawBaseUrl = "http://127.0.0.1:$port/gemini/v1beta",
        )
      assertEquals("AIza-studio-test", capturedGoogleKey)
      assertTrue(googleRes.usedLiveApi)
      assertEquals(2, googleRes.models.size)
      assertEquals("Gemini 2.5 Flash", googleRes.models.first { it.id == "gemini-2.5-flash" }.displayName)
      assertTrue(googleRes.models.first { it.id == "text-embedding-004" }.capabilities.contains(AiCapability.EMBEDDING))

      val vertexRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "AQ.VertexExpressSyntheticTestKey123",
          rawBaseUrl = "http://127.0.0.1:$port/vertex/v1beta1/publishers/google",
        )
      assertEquals("AQ.VertexExpressSyntheticTestKey123", capturedGoogleKey)
      assertTrue(vertexRes.usedLiveApi)
      assertEquals(1, vertexRes.models.size)
      assertEquals("gemini-2.5-pro", vertexRes.models.single().id)
      assertEquals("Gemini 2.5 Pro", vertexRes.models.single().displayName)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun directModelDiscovery_returnsEmptyAndSanitizedErrorOnApiFailure_neverShowsUnavailableModels() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/badauth/v1/models") { exchange ->
      val body =
        """{"error":{"message":"Unauthorized key sk-invalid-secret-777"}}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(401, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/emptymodels/v1/models") { exchange ->
      val body = """{"data":[]}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = InMemorySecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      val badAuthRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "sk-invalid-secret-777",
          rawBaseUrl = "http://127.0.0.1:$port/badauth/v1",
        )
      assertFalse(badAuthRes.usedLiveApi)
      assertTrue(badAuthRes.models.isEmpty())
      assertNotNull(badAuthRes.errorMessage)
      assertFalse(badAuthRes.errorMessage.orEmpty().contains("sk-invalid-secret-777"))
      assertNull(secretStore.readSecret(AiModelService.DIRECT_CONNECTION_SECRET_ALIAS))

      val emptyRes =
        service.connectAndFetchDirectModels(
          rawApiKey = "sk-valid-but-empty-acct",
          rawBaseUrl = "http://127.0.0.1:$port/emptymodels/v1",
        )
      assertTrue(emptyRes.models.isEmpty())
      assertNotNull(emptyRes.errorMessage)
      assertNull(secretStore.readSecret(AiModelService.DIRECT_CONNECTION_SECRET_ALIAS))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun selectAndVerifyDirectModel_verifiesRealInference_andNeverMarksConnectedOnEmptyHttp200() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var chatResponseJson = """{"choices":[]}"""
    server.createContext("/v1/models") { exchange ->
      val body =
        """{"data":[{"id":"gpt-4o-mini","name":"GPT-4o Mini"}]}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/v1/chat/completions") { exchange ->
      val bytes = chatResponseJson.toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = InMemorySecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      val discovery =
        service.connectAndFetchDirectModels(
          rawApiKey = "sk-live-direct-key-1234",
          rawBaseUrl = "http://127.0.0.1:$port/v1",
        )
      assertTrue(discovery.usedLiveApi)
      val modelItem = discovery.models.single()
      assertEquals("gpt-4o-mini", modelItem.id)
      assertEquals("GPT-4o Mini", modelItem.displayName)

      // Empty HTTP 200 inference response must FAIL
      chatResponseJson = """{"choices":[]}"""
      val failedSelect =
        service.selectAndVerifyDirectModel(
          existingModels = emptyList(),
          selectedModel = modelItem,
          endpointBaseUrl = discovery.resolvedBaseUrl,
          protocol = discovery.resolvedProtocol,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertFalse(failedSelect.testResult!!.ok)
      assertEquals(AiModelConnectionStatus.FAILED, failedSelect.savedConfig?.status)

      // Real inference response PASSES and marks active + default
      chatResponseJson = """{"choices":[{"message":{"content":"OK from direct model"}}]}"""
      val okSelect =
        service.selectAndVerifyDirectModel(
          existingModels = failedSelect.updatedModels,
          selectedModel = modelItem,
          endpointBaseUrl = discovery.resolvedBaseUrl,
          protocol = discovery.resolvedProtocol,
          authScheme = discovery.resolvedAuthScheme,
          apiLabel = discovery.apiLabel,
        )
      assertTrue(okSelect.testResult!!.ok)
      val saved = okSelect.savedConfig!!
      assertEquals("GPT-4o Mini", saved.effectiveDisplayName)
      assertEquals("gpt-4o-mini", saved.modelName)
      assertEquals(AiModelConnectionStatus.CONNECTED, saved.status)
      assertTrue(saved.isDefault)
      assertTrue(saved.isUsableForInference)

      val genResult =
        service.generateWithConfiguredModel(
          models = okSelect.updatedModels,
          systemPrompt = "Be concise.",
          messages = listOf(AiChatTurn(isUser = true, text = "Hello")),
        )
      assertTrue(genResult.isSuccess)
      assertEquals("OK from direct model", genResult.getOrThrow().text)

      // Disconnect deletes model secret cleanly
      val disconnectedList = service.disconnectModel(okSelect.updatedModels, saved.id)
      assertEquals(AiModelConnectionStatus.DISCONNECTED, disconnectedList.first().status)
      assertNull(secretStore.readSecret(saved.secretAlias()))

      service.clearDirectConnectionKey()
      assertNull(secretStore.readSecret(AiModelService.DIRECT_CONNECTION_SECRET_ALIAS))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun specializedAdapters_enforceAuthHeadersAndValidateActualPayloads() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var voyageResponse = """{"data":[]}"""
    var capturedVoyageAuth: String? = null
    var capturedCohereAuth: String? = null
    var capturedBflKey: String? = null
    var capturedElevenKey: String? = null

    server.createContext("/voyage/v1/embeddings") { exchange ->
      capturedVoyageAuth = exchange.requestHeaders.getFirst("Authorization")
      val bytes = voyageResponse.toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.createContext("/cohere/v2/chat") { exchange ->
      capturedCohereAuth = exchange.requestHeaders.getFirst("Authorization")
      val bytes = """{"message":{"content":[{"type":"text","text":"COHERE OK"}]}}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.createContext("/bfl/v1/get_result") { exchange ->
      capturedBflKey = exchange.requestHeaders.getFirst("x-key")
      val bytes = """{"status":"Task not found"}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.createContext("/eleven/v1/models") { exchange ->
      capturedElevenKey = exchange.requestHeaders.getFirst("xi-api-key")
      val bytes = """[{"model_id":"eleven_multilingual_v2","name":"Eleven v2"}]""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = InMemorySecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      voyageResponse = """{"data":[]}"""
      val voyageEmpty =
        service.saveAndTestModel(
          existingModels = emptyList(),
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "voyage-3.5",
          rawApiKey = "pa-voyage-secret",
          rawBaseUrl = "http://127.0.0.1:$port/voyage/v1",
          apiFormat = AiProtocol.VOYAGE_AI,
          authScheme = AiAuthScheme.BEARER,
        )
      assertFalse(voyageEmpty.testResult!!.ok)

      voyageResponse = """{"data":[{"embedding":[0.12,-0.04,0.33]}]}"""
      val voyageOk =
        service.saveAndTestModel(
          existingModels = voyageEmpty.updatedModels,
          editingModelId = voyageEmpty.savedConfig?.id,
          mode = AiConnectionMode.CUSTOM,
          modelName = "voyage-3.5",
          rawApiKey = "pa-voyage-secret",
          rawBaseUrl = "http://127.0.0.1:$port/voyage/v1",
          apiFormat = AiProtocol.VOYAGE_AI,
          authScheme = AiAuthScheme.BEARER,
        )
      assertTrue(voyageOk.testResult!!.ok)
      assertEquals("Bearer pa-voyage-secret", capturedVoyageAuth)
      assertTrue(voyageOk.savedConfig!!.supports(AiCapability.EMBEDDING))

      val cohereOk =
        service.saveAndTestModel(
          existingModels = voyageOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "command-a-03-2025",
          rawApiKey = "co-secret-1",
          rawBaseUrl = "http://127.0.0.1:$port/cohere/v2",
          apiFormat = AiProtocol.COHERE_CHAT,
        )
      assertTrue(cohereOk.testResult!!.ok)
      assertEquals("Bearer co-secret-1", capturedCohereAuth)

      val bflOk =
        service.saveAndTestModel(
          existingModels = cohereOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "flux-pro-1.1",
          rawApiKey = "bfl-secret-key",
          rawBaseUrl = "http://127.0.0.1:$port/bfl/v1",
          apiFormat = AiProtocol.BFL_FLUX,
        )
      assertTrue(bflOk.testResult!!.ok)
      assertEquals("bfl-secret-key", capturedBflKey)
      assertTrue(bflOk.savedConfig!!.supports(AiCapability.IMAGE))

      val elevenOk =
        service.saveAndTestModel(
          existingModels = bflOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "eleven_multilingual_v2",
          rawApiKey = "xi-secret-99",
          rawBaseUrl = "http://127.0.0.1:$port/eleven/v1",
          apiFormat = AiProtocol.ELEVENLABS,
        )
      assertTrue(elevenOk.testResult!!.ok)
      assertEquals("xi-secret-99", capturedElevenKey)
      assertTrue(elevenOk.savedConfig!!.supports(AiCapability.AUDIO))

      val resolvedImage =
        service.resolveUsableModel(
          models = elevenOk.updatedModels,
          preferredIdOrName = "command-a-03-2025",
          requiredCapability = AiCapability.IMAGE,
          strictCapabilityMatch = true,
        )
      assertTrue(resolvedImage.isSuccess)
      assertEquals("flux-pro-1.1", resolvedImage.getOrThrow().modelName)
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun aiModelsScreen_rendersDirectConnectionAndFetchedModelsWithNameAndId_withoutProvidersList() {
    val fetchedModels =
      listOf(
        AiCatalogModel(
          id = "gpt-4o-mini",
          displayName = "GPT-4o Mini",
          capabilities = setOf(AiCapability.CHAT, AiCapability.VISION),
        ),
        AiCatalogModel(
          id = "o3-mini",
          displayName = "O3 Mini",
          capabilities = setOf(AiCapability.CHAT, AiCapability.CODING),
        ),
      )
    val savedModel =
      AiModelConfig(
        id = "aim_direct_1",
        mode = AiConnectionMode.CUSTOM,
        modelName = "gpt-4o-mini",
        displayName = "GPT-4o Mini",
        baseUrl = "https://api.openai.com/v1",
        resolvedProviderName = "OpenAI API",
        resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
        capabilities = setOf(AiCapability.CHAT, AiCapability.VISION),
        maskedKeyHint = "sk-••••1234",
        hasKey = true,
        isActive = true,
        isDefault = true,
        status = AiModelConnectionStatus.CONNECTED,
        lastResponseTimeMs = 118L,
        lastTestedEpochMs = 1_700_000_000_000L,
      )

    var submittedKey: String? = null
    var refreshed = false
    var selectedCatalogModel: AiCatalogModel? = null

    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiModelsScreen(
          models = listOf(savedModel),
          directApiState =
            DirectApiConnectionUiState(
              apiLabel = "OpenAI API",
              resolvedBaseUrl = "https://api.openai.com/v1",
              resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
              resolvedAuthScheme = AiAuthScheme.BEARER,
              savedKeyHint = "sk-••••1234",
              availableModels = fetchedModels,
            ),
          testingModelId = null,
          testingMode = null,
          onConnectAndFetchModels = { key, _, _, _, _ -> submittedKey = key },
          onRefreshModels = { refreshed = true },
          onSelectAvailableModel = { m -> selectedCatalogModel = m },
          onClearDirectConnection = {},
          onSaveAndTest = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
          onTestModel = {},
          onSetDefaultModel = {},
          onSetModelActive = { _, _ -> },
          onDisconnectModel = {},
          onDeleteModel = {},
          onBack = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("AI Models").assertIsDisplayed()
    composeRule.onNodeWithText("Direct AI API Connection").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_models_total_connected").assertIsDisplayed()

    // Ensure predefined AI providers list UI does NOT exist
    composeRule.onNodeWithTag("ai_all_providers_button").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_section_connect_header").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_provider_category_row").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_provider_card_gemini").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_provider_card_openai").assertDoesNotExist()
    composeRule.onNodeWithTag("ai_provider_card_anthropic").assertDoesNotExist()

    // Enter API Key and click Connect & Fetch Models
    composeRule.onNodeWithTag("ai_direct_key_input").performScrollTo().performTextInput("sk-proj-abc123")
    composeRule.onNodeWithTag("ai_direct_connect_fetch_button").performScrollTo().performClick()
    assertEquals("sk-proj-abc123", submittedKey)

    // Verify Refresh Models works
    composeRule.onNodeWithTag("ai_direct_refresh_button").performScrollTo().performClick()
    assertTrue(refreshed)

    // Verify Available Models section displays both Model Name and Model ID
    composeRule.onNodeWithTag("ai_models_lazy_list").performScrollToNode(hasTestTag("ai_available_model_o3-mini"))
    composeRule.onNodeWithTag("ai_available_model_name_o3-mini").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_available_model_id_o3-mini").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_available_select_o3-mini").performClick()
    assertEquals("o3-mini", selectedCatalogModel?.id)

    // Verify Saved Model card shows Model Name, Model ID, and Edit sheet works
    composeRule.onNodeWithTag("ai_models_lazy_list").performScrollToNode(hasTestTag("ai_model_edit_aim_direct_1"))
    composeRule.onNodeWithTag("ai_model_edit_aim_direct_1").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_edit_model_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_edit_save_test_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun aiModelsScreen_displaysAccurateErrorBanner_andHidesAvailableListWhenEmpty() {
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiModelsScreen(
          models = emptyList(),
          directApiState =
            DirectApiConnectionUiState(
              availableModels = emptyList(),
              errorMessage = "Authentication failed (HTTP 401): Invalid API key.",
            ),
          testingModelId = null,
          testingMode = null,
          onConnectAndFetchModels = { _, _, _, _, _ -> },
          onRefreshModels = {},
          onSelectAvailableModel = {},
          onClearDirectConnection = {},
          onSaveAndTest = { _, _, _, _, _, _, _, _, _, _, _, _ -> },
          onTestModel = {},
          onSetDefaultModel = {},
          onSetModelActive = { _, _ -> },
          onDisconnectModel = {},
          onDeleteModel = {},
          onBack = {},
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_direct_connection_error").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithText("Authentication failed (HTTP 401): Invalid API key.").performScrollTo().assertIsDisplayed()
    assertTrue(composeRule.onAllNodesWithTag("ai_available_models_count").fetchSemanticsNodes().isEmpty())
  }
}
