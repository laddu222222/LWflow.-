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
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AiModelService
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.AiSecretStore
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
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
  fun providerRegistry_includesAllRequiredPopularAndExtendedProviders() {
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
    assertEquals(expectedPopularIds, popularIds)

    val allIds = AiProviderRegistry.allProviders.map { it.id }
    assertEquals(allIds.distinct().size, allIds.size)
    assertTrue(allIds.size >= 20)
    assertTrue(allIds.contains("together"))
    assertTrue(allIds.contains("fireworks"))
    assertTrue(allIds.contains("cerebras"))

    AiProviderRegistry.allProviders.forEach { provider ->
      assertTrue("Missing name for ${provider.id}", provider.name.isNotBlank())
      assertTrue("Missing description for ${provider.id}", provider.shortDescription.isNotBlank())
      assertTrue("Missing default model for ${provider.id}", provider.defaultModelName.isNotBlank())
      assertTrue("Missing base URL for ${provider.id}", provider.defaultBaseUrl.isNotBlank())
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
  fun connectionValidation_neverMarksConnectedFromHttp200Alone_andValidatesRealInference() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    var responseJson = """{"choices":[]}"""
    var capturedCustomHeader: String? = null
    var capturedAuth: String? = null

    server.createContext("/v1/models") { exchange ->
      // Even if GET /models returns HTTP 200, adapter must NOT rely on it!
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
  fun aiModelsScreen_displaysConnectGrid_allProvidersSearch_andManualSheetWithHeaders() {
    val sampleModel =
      AiModelConfig(
        id = "aim_openai_1",
        mode = AiConnectionMode.DIRECT_API,
        providerId = "openai",
        modelName = "gpt-4o-mini",
        baseUrl = "https://api.openai.com/v1",
        resolvedProviderName = "OpenAI",
        resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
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
        )
      }
    }

    composeRule.waitForIdle()
    composeRule.onNodeWithText("AI Models").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_section_connect_header").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_all_providers_button").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_gemini").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_openai").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_anthropic").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_provider_card_github_copilot").assertIsDisplayed()

    // Tap OpenAI provider card -> opens provider connect bottom sheet
    composeRule.onNodeWithTag("ai_provider_card_openai").performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("ai_provider_connect_sheet").assertIsDisplayed()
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
  fun aiModelsScreen_manualSheetSupportsAllThreeFormatsAndCustomHeaders() {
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
    composeRule.onNodeWithTag("ai_manual_format_openai_compatible").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_format_anthropic_messages").assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_format_custom_rest").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_model_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_url_input").performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("ai_manual_key_input").performScrollTo().assertIsDisplayed()

    composeRule.onNodeWithTag("ai_manual_add_header_button").performScrollTo().performClick()
    composeRule.waitForIdle()
    assertTrue(composeRule.onAllNodesWithTag("ai_manual_header_key_0").fetchSemanticsNodes().isNotEmpty())
  }
}
