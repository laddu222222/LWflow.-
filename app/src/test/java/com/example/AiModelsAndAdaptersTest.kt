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
import com.example.domain.model.AiProviderCategory
import com.example.ui.screens.AiModelsScreen
import com.example.ui.theme.LWflowTheme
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
@Config(sdk = [34])
class AiModelsAndAdaptersTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun providerRegistry_includes40ProvidersAcross7CategoriesAndGoogleAiStudio() {
    val expectedPopularIds =
      listOf(
        "gemini",
        "openai",
        "anthropic",
        "github_copilot",
        "groq",
        "openrouter",
        "huggingface",
        "nvidia",
        "mistral",
        "cohere",
        "ollama",
        "deepseek",
        "xai",
        "perplexity",
      )
    val popularIds = AiProviderRegistry.popularProviders.map { it.id }
    assertEquals(expectedPopularIds.size, popularIds.size)
    assertEquals(expectedPopularIds.toSet(), popularIds.toSet())

    val allProviders = AiProviderRegistry.allProviders
    val allIds = allProviders.map { it.id }
    assertEquals(40, allProviders.size)
    assertEquals(allIds.distinct().size, allIds.size)

    // Verify all 7 categories are present and populated
    assertEquals(7, AiProviderCategory.entries.size)
    AiProviderCategory.entries.forEach { category ->
      val catProviders = AiProviderRegistry.providersByCategory(category)
      assertTrue("Expected providers in category ${category.displayLabel}", catProviders.size >= 3)
    }

    // Verify Google has both Google Gemini and separate Google AI Studio option
    val googleProviders = AiProviderRegistry.googleProviders
    assertEquals(2, googleProviders.size)
    assertTrue(googleProviders.any { it.id == "gemini" && it.name == "Google Gemini" })
    assertTrue(googleProviders.any { it.id == "google_ai_studio" && it.name == "Google AI Studio" })

    // Verify no deprecated / unverified placeholder models exist in any provider
    val forbiddenDeprecated =
      setOf(
        "claude-3-5-sonnet-latest",
        "claude-3-7-sonnet-latest",
        "gemini-3.8-flash",
        "gemini-3.5-flash-lite",
        "gemini-4-argon",
        "dall-e-3",
      )

    allProviders.forEach { provider ->
      assertTrue("Missing name for ${provider.id}", provider.name.isNotBlank())
      assertTrue("Missing description for ${provider.id}", provider.shortDescription.isNotBlank())
      assertTrue("Missing default model for ${provider.id}", provider.defaultModelName.isNotBlank())
      assertTrue("Missing base URL for ${provider.id}", provider.defaultBaseUrl.isNotBlank())
      assertTrue("Expected verified models for ${provider.id}", provider.verifiedModels.isNotEmpty())
      val modelIds = provider.verifiedModels.map { it.id }
      assertEquals("Duplicate models in ${provider.id}", modelIds.distinct().size, modelIds.size)
      modelIds.forEach { modelId ->
        assertFalse("Deprecated/unverified model '$modelId' found in ${provider.id}", modelId.lowercase() in forbiddenDeprecated)
      }
    }
  }

  @Test
  fun urlAndHeaderValidation_enforcesHttpsAndRejectsInvalidHeaders() {
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("http://api.example.com/v1").isFailure)
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("https://user:pass@api.example.com/v1").isFailure)
    assertTrue(AiProviderRegistry.validateCustomEndpointUrl("https://api.example.com/v1?foo=bar").isFailure)

    val validRemote = AiProviderRegistry.validateCustomEndpointUrl("https://api.example.com/v1/chat/completions")
    assertTrue(validRemote.isSuccess)
    assertEquals("https://api.example.com/v1", validRemote.getOrThrow())

    // Ollama local HTTP URL is explicitly permitted
    val ollamaLocal =
      AiProviderRegistry.validateCustomEndpointUrl(
        rawUrl = "http://10.0.2.2:11434/v1",
        allowLocalHttp = true,
      )
    assertTrue(ollamaLocal.isSuccess)

    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("" to "val")).isFailure)
    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("Bad Header" to "val")).isFailure)
    assertTrue(AiProviderRegistry.validateCustomHeaders(mapOf("X-Test" to "a\nb")).isFailure)

    val cleanHeaders = AiProviderRegistry.validateCustomHeaders(mapOf(" X-Org " to " lwflow "))
    assertTrue(cleanHeaders.isSuccess)
    assertEquals(mapOf("X-Org" to "lwflow"), cleanHeaders.getOrThrow())
  }

  @Test
  fun modelDiscovery_queriesOfficialApisAndDetectsCapabilities() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var capturedAnthropicKey: String? = null
    var capturedGoogleKey: String? = null
    var capturedElevenKey: String? = null

    server.createContext("/openai/v1/models") { exchange ->
      val body =
        """
        {
          "data": [
            {"id": "gpt-4o"},
            {"id": "gpt-image-1"},
            {"id": "text-embedding-3-large"},
            {"id": "whisper-1"},
            {"id": "dall-e-3"}
          ]
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/anthropic/v1/models") { exchange ->
      capturedAnthropicKey = exchange.requestHeaders.getFirst("x-api-key")
      val body =
        """
        {
          "data": [
            {"id": "claude-sonnet-4-20250514", "display_name": "Claude Sonnet 4"},
            {"id": "claude-3-5-sonnet-latest"}
          ]
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/gemini/v1beta/models") { exchange ->
      capturedGoogleKey = exchange.requestHeaders.getFirst("x-goog-api-key")
      val body =
        """
        {
          "models": [
            {"name": "models/gemini-2.5-flash", "displayName": "Gemini 2.5 Flash", "supportedGenerationMethods": ["generateContent"]},
            {"name": "models/text-embedding-004", "displayName": "Text Embedding 004", "supportedGenerationMethods": ["embedContent"]}
          ]
        }
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.createContext("/eleven/v1/models") { exchange ->
      capturedElevenKey = exchange.requestHeaders.getFirst("xi-api-key")
      val body =
        """
        [
          {"model_id": "eleven_multilingual_v2", "name": "Eleven Multilingual v2", "can_do_text_to_speech": true}
        ]
        """.trimIndent().toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, body.size.toLong())
      exchange.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val port = server.address.port
      val service = AiModelService(InMemorySecretStore(), AiAdapterRouter())

      val openaiRes =
        service.fetchProviderModels(
          providerId = "openai",
          rawBaseUrl = "http://127.0.0.1:$port/openai/v1",
          rawApiKey = "sk-test-openai",
        )
      assertTrue(openaiRes.usedLiveApi)
      assertNull(openaiRes.errorMessage)
      assertFalse(openaiRes.models.any { it.id == "dall-e-3" })
      assertTrue(openaiRes.models.first { it.id == "gpt-image-1" }.capabilities.contains(AiCapability.IMAGE))
      assertTrue(openaiRes.models.first { it.id == "text-embedding-3-large" }.capabilities.contains(AiCapability.EMBEDDING))

      val anthropicRes =
        service.fetchProviderModels(
          providerId = "anthropic",
          rawBaseUrl = "http://127.0.0.1:$port/anthropic/v1",
          rawApiKey = "sk-ant-key-123",
        )
      assertEquals("sk-ant-key-123", capturedAnthropicKey)
      assertTrue(anthropicRes.usedLiveApi)
      assertTrue(anthropicRes.models.any { it.id == "claude-sonnet-4-20250514" })
      assertFalse(anthropicRes.models.any { it.id == "claude-3-5-sonnet-latest" })

      val googleRes =
        service.fetchProviderModels(
          providerId = "google_ai_studio",
          rawBaseUrl = "http://127.0.0.1:$port/gemini/v1beta",
          rawApiKey = "AIza-studio-test",
        )
      assertEquals("AIza-studio-test", capturedGoogleKey)
      assertTrue(googleRes.usedLiveApi)
      assertTrue(googleRes.models.first { it.id == "gemini-2.5-flash" }.capabilities.contains(AiCapability.CHAT))
      assertTrue(googleRes.models.first { it.id == "text-embedding-004" }.capabilities.contains(AiCapability.EMBEDDING))

      val elevenRes =
        service.fetchProviderModels(
          providerId = "elevenlabs",
          rawBaseUrl = "http://127.0.0.1:$port/eleven/v1",
          rawApiKey = "xi-test-key",
        )
      assertEquals("xi-test-key", capturedElevenKey)
      assertTrue(elevenRes.usedLiveApi)
      assertTrue(elevenRes.models.first { it.id == "eleven_multilingual_v2" }.capabilities.contains(AiCapability.AUDIO))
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

      // Voyage HTTP 200 with empty embeddings MUST fail
      voyageResponse = """{"data":[]}"""
      val voyageEmpty =
        service.saveAndTestModel(
          existingModels = emptyList(),
          editingModelId = null,
          mode = AiConnectionMode.DIRECT_API,
          modelName = "voyage-3.5",
          rawApiKey = "pa-voyage-secret",
          rawBaseUrl = "http://127.0.0.1:$port/voyage/v1",
          providerId = "voyage",
          authScheme = AiAuthScheme.BEARER,
        )
      assertFalse(voyageEmpty.testResult!!.ok)

      // Voyage valid embedding vector MUST succeed
      voyageResponse = """{"data":[{"embedding":[0.12,-0.04,0.33]}]}"""
      val voyageOk =
        service.saveAndTestModel(
          existingModels = voyageEmpty.updatedModels,
          editingModelId = voyageEmpty.savedConfig?.id,
          mode = AiConnectionMode.DIRECT_API,
          modelName = "voyage-3.5",
          rawApiKey = "pa-voyage-secret",
          rawBaseUrl = "http://127.0.0.1:$port/voyage/v1",
          providerId = "voyage",
          authScheme = AiAuthScheme.BEARER,
        )
      assertTrue(voyageOk.testResult!!.ok)
      assertEquals("Bearer pa-voyage-secret", capturedVoyageAuth)
      assertTrue(voyageOk.savedConfig!!.supports(AiCapability.EMBEDDING))

      // Cohere v2 chat adapter
      val cohereOk =
        service.saveAndTestModel(
          existingModels = voyageOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.DIRECT_API,
          modelName = "command-a-03-2025",
          rawApiKey = "co-secret-1",
          rawBaseUrl = "http://127.0.0.1:$port/cohere/v2",
          providerId = "cohere",
        )
      assertTrue(cohereOk.testResult!!.ok)
      assertEquals("Bearer co-secret-1", capturedCohereAuth)

      // BFL FLUX uses x-key header
      val bflOk =
        service.saveAndTestModel(
          existingModels = cohereOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.DIRECT_API,
          modelName = "flux-pro-1.1",
          rawApiKey = "bfl-secret-key",
          rawBaseUrl = "http://127.0.0.1:$port/bfl/v1",
          providerId = "bfl",
        )
      assertTrue(bflOk.testResult!!.ok)
      assertEquals("bfl-secret-key", capturedBflKey)
      assertTrue(bflOk.savedConfig!!.supports(AiCapability.IMAGE))

      // ElevenLabs uses xi-api-key header
      val elevenOk =
        service.saveAndTestModel(
          existingModels = bflOk.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.DIRECT_API,
          modelName = "eleven_multilingual_v2",
          rawApiKey = "xi-secret-99",
          rawBaseUrl = "http://127.0.0.1:$port/eleven/v1",
          providerId = "elevenlabs",
        )
      assertTrue(elevenOk.testResult!!.ok)
      assertEquals("xi-secret-99", capturedElevenKey)
      assertTrue(elevenOk.savedConfig!!.supports(AiCapability.AUDIO))

      // Capability-strict image model resolution skips Voyage/Cohere and picks BFL FLUX even if preferredIdOrName is Cohere!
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
  fun connectionValidation_neverMarksConnectedFromHttp200Alone_andValidatesRealInference() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var responseJson = """{"choices":[]}"""
    var capturedCustomHeader: String? = null
    var capturedAuth: String? = null

    server.createContext("/v1/models") { exchange ->
      // Even if GET /models returns HTTP 200, connection test must NOT rely on it!
      val bytes = """{"id":"gpt-test","object":"model"}""".toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.createContext("/v1/chat/completions") { exchange ->
      capturedCustomHeader = exchange.requestHeaders.getFirst("X-Workspace-Id")
      capturedAuth = exchange.requestHeaders.getFirst("Authorization")
      val bytes = responseJson.toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.createContext("/custom-infer") { exchange ->
      capturedCustomHeader = exchange.requestHeaders.getFirst("X-Custom-Token")
      val bytes = responseJson.toByteArray(StandardCharsets.UTF_8)
      exchange.sendResponseHeaders(200, bytes.size.toLong())
      exchange.responseBody.use { it.write(bytes) }
    }
    server.start()

    try {
      val port = server.address.port
      val secretStore = InMemorySecretStore()
      val service = AiModelService(secretStore, AiAdapterRouter())

      // 1. HTTP 200 with empty choices MUST fail
      responseJson = """{"choices":[]}"""
      val emptyChoicesOutcome =
        service.saveAndTestModel(
          existingModels = emptyList(),
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "local-llm",
          rawApiKey = "sk-test-secret-9999",
          rawBaseUrl = "http://127.0.0.1:$port/v1",
          apiFormat = AiProtocol.OPENAI_COMPATIBLE,
          customHeaders = mapOf("X-Workspace-Id" to "ws_abc"),
        )
      assertNull(emptyChoicesOutcome.validationError)
      assertNotNull(emptyChoicesOutcome.testResult)
      assertFalse(emptyChoicesOutcome.testResult!!.ok)
      assertEquals(AiModelConnectionStatus.FAILED, emptyChoicesOutcome.savedConfig?.status)
      assertFalse(emptyChoicesOutcome.savedConfig?.isUsableForInference == true)

      // 2. HTTP 200 with embedded JSON error MUST fail and redact secret
      responseJson = """{"error":{"message":"Rejected key sk-test-secret-9999"}}"""
      val embeddedErrOutcome =
        service.saveAndTestModel(
          existingModels = emptyChoicesOutcome.updatedModels,
          editingModelId = emptyChoicesOutcome.savedConfig?.id,
          mode = AiConnectionMode.CUSTOM,
          modelName = "local-llm",
          rawApiKey = "sk-test-secret-9999",
          rawBaseUrl = "http://127.0.0.1:$port/v1",
          apiFormat = AiProtocol.OPENAI_COMPATIBLE,
          customHeaders = mapOf("X-Workspace-Id" to "ws_abc"),
        )
      assertFalse(embeddedErrOutcome.testResult!!.ok)
      assertFalse(embeddedErrOutcome.testResult.errorMessage.orEmpty().contains("sk-test-secret-9999"))

      // 3. Real model inference content PASSES and verifies headers + generation
      responseJson = """{"choices":[{"message":{"content":"OK from local LLM"}}]}"""
      val successOutcome =
        service.saveAndTestModel(
          existingModels = embeddedErrOutcome.updatedModels,
          editingModelId = embeddedErrOutcome.savedConfig?.id,
          mode = AiConnectionMode.CUSTOM,
          modelName = "local-llm",
          rawApiKey = "sk-test-secret-9999",
          rawBaseUrl = "http://127.0.0.1:$port/v1",
          apiFormat = AiProtocol.OPENAI_COMPATIBLE,
          customHeaders = mapOf("X-Workspace-Id" to "ws_abc"),
        )
      assertTrue(successOutcome.testResult!!.ok)
      assertEquals("ws_abc", capturedCustomHeader)
      assertEquals("Bearer sk-test-secret-9999", capturedAuth)
      val saved = successOutcome.savedConfig!!
      assertEquals(AiModelConnectionStatus.CONNECTED, saved.status)
      assertTrue(saved.isVerifiedConnected)
      assertTrue(saved.isDefault)
      assertTrue((saved.lastResponseTimeMs ?: 0L) >= 1L)

      val genResult =
        service.generateWithConfiguredModel(
          models = successOutcome.updatedModels,
          systemPrompt = "Be concise.",
          messages = listOf(AiChatTurn(isUser = true, text = "Hello")),
        )
      assertTrue(genResult.isSuccess)
      assertEquals("OK from local LLM", genResult.getOrThrow().text)

      // 4. Custom REST format works with custom endpoint & custom header
      responseJson = """{"output":"Custom REST verified"}"""
      val customRestOutcome =
        service.saveAndTestModel(
          existingModels = successOutcome.updatedModels,
          editingModelId = null,
          mode = AiConnectionMode.CUSTOM,
          modelName = "custom-rest-v1",
          rawApiKey = "custom-secret-key",
          rawBaseUrl = "http://127.0.0.1:$port/custom-infer",
          apiFormat = AiProtocol.CUSTOM_REST,
          customHeaders = mapOf("X-Custom-Token" to "hdr-987"),
        )
      assertTrue(customRestOutcome.testResult!!.ok)
      assertEquals("hdr-987", capturedCustomHeader)
      assertEquals(AiProtocol.CUSTOM_REST, customRestOutcome.savedConfig?.resolvedProtocol)

      // 5. Disconnect purges key from secretStore and marks DISCONNECTED
      val afterDisconnect = service.disconnectModel(customRestOutcome.updatedModels, saved.id)
      val disconnectedTarget = afterDisconnect.first { it.id == saved.id }
      assertEquals(AiModelConnectionStatus.DISCONNECTED, disconnectedTarget.status)
      assertFalse(disconnectedTarget.hasKey)
      assertNull(secretStore.readSecret(saved.secretAlias()))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun aiModelsScreen_displaysGoogleGeminiGoogleAiStudioAndCategoryFilters() {
    val sampleModel =
      AiModelConfig(
        id = "aim_openai_1",
        mode = AiConnectionMode.DIRECT_API,
        providerId = "openai",
        modelName = "gpt-4o-mini",
        baseUrl = "https://api.openai.com/v1",
        resolvedProviderName = "OpenAI",
        resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
        capabilities = setOf(AiCapability.CHAT, AiCapability.CODING),
        maskedKeyHint = "sk-••••1234",
        hasKey = true,
        isActive = true,
        isDefault = true,
        status = AiModelConnectionStatus.CONNECTED,
        lastResponseTimeMs = 142L,
        lastTestedEpochMs = 1_700_000_000_000L,
      )

    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiModelsScreen(
          models = listOf(sampleModel),
          testingModelId = null,
          testingMode = null,
          onSaveAndTest = { _, _, _, _, _, _, _, _, _ -> },
          onTestModel = {},
          onSetDefaultModel = {},
          onSetModelActive = { _, _ -> },
          onDisconnectModel = {},
          onDeleteModel = {},
          onBack = {},
          discoveredModelsByProvider =
            mapOf(
              "google_ai_studio" to
                listOf(
                  AiCatalogModel(
                    id = "gemini-2.5-flash",
                    capabilities = setOf(AiCapability.CHAT, AiCapability.CODING),
                    isFromLiveDiscovery = true,
                  )
                )
            ),
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("AI Models").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_section_connect_header").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_all_providers_button").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_gemini").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_google_ai_studio").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_openai").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_anthropic").assertIsDisplayed()

    // Filter by Image Generation category -> shows Black Forest Labs FLUX
    composeRule.onNodeWithTag("ai_category_chip_image_generation").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_provider_card_bfl").assertIsDisplayed()

    // Switch back to Popular and tap Google AI Studio -> shows live discovery + verified models sheet
    composeRule.onNodeWithTag("ai_category_chip_popular").performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_provider_card_google_ai_studio").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_provider_connect_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("Connect Google AI Studio").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_fetch_models_button").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_model_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_key_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_save_test_button").performScrollTo().assertIsDisplayed()
  }

  @Test
  fun aiModelsScreen_allProvidersSearchAndManualSheetWork() {
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiModelsScreen(
          models = emptyList(),
          testingModelId = null,
          testingMode = null,
          onSaveAndTest = { _, _, _, _, _, _, _, _, _ -> },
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

    // Open All AI Providers and search for Together
    composeRule.onNodeWithTag("ai_all_providers_button").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_all_providers_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_all_providers_search_input").performTextInput("Together")
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_all_provider_item_together").assertIsDisplayed().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_provider_connect_sheet").assertIsDisplayed()
    composeRule.onNodeWithText("Connect Together AI").assertIsDisplayed()
  }

  @Test
  fun aiModelsScreen_manualSheetSupportsAllThreeFormatsAuthAndCustomHeaders() {
    composeRule.setContent {
      LWflowTheme(darkTheme = true) {
        AiModelsScreen(
          models = emptyList(),
          testingModelId = null,
          testingMode = null,
          onSaveAndTest = { _, _, _, _, _, _, _, _, _ -> },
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
    composeRule.onNodeWithTag("ai_models_lazy_list").performScrollToNode(hasTestTag("ai_add_manually_button"))
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_add_manually_button").performClick()
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("ai_manual_sheet").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_provider_name_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_format_openai_compatible").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_format_anthropic_messages").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_format_custom_rest").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_model_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_url_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_key_input").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("ai_manual_add_header_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("ai_manual_header_key_0").fetchSemanticsNodes().isNotEmpty())
  }
}
