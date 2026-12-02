package com.example

import com.example.data.remote.ai.AiProviderRegistry
import com.example.domain.model.AiProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderRegistryTest {

  @Test
  fun detectProtocolFromUrl_identifiesGeminiEndpoint() {
    assertEquals(
      AiProtocol.GOOGLE_GEMINI,
      AiProviderRegistry.detectProtocolFromUrl("https://generativelanguage.googleapis.com/v1beta")
    )
    assertEquals(
      AiProtocol.GOOGLE_GEMINI,
      AiProviderRegistry.detectProtocolFromUrl("https://generativelanguage.googleapis.com/v1beta/models/gemini-pro")
    )
  }

  @Test
  fun detectProtocolFromUrl_identifiesOpenAIEndpoint() {
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://api.openai.com/v1")
    )
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://api.openai.com/v1/chat/completions")
    )
  }

  @Test
  fun detectProtocolFromUrl_identifiesAnthropicEndpoint() {
    assertEquals(
      AiProtocol.ANTHROPIC_MESSAGES,
      AiProviderRegistry.detectProtocolFromUrl("https://api.anthropic.com/v1")
    )
    assertEquals(
      AiProtocol.ANTHROPIC_MESSAGES,
      AiProviderRegistry.detectProtocolFromUrl("https://api.anthropic.com/v1/messages")
    )
  }

  @Test
  fun detectProtocolFromUrl_defaultsToOpenAICompatible() {
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://api.example.com/v1")
    )
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://localhost:8080/v1")
    )
  }

  @Test
  fun isKnownWebUiUrl_identifiesGoogleAIStudio() {
    assertTrue(
      AiProviderRegistry.isKnownWebUiUrl("https://aistudio.google.com/")
    )
    assertTrue(
      AiProviderRegistry.isKnownWebUiUrl("https://aistudio.google.com")
    )
    assertTrue(
      AiProviderRegistry.isKnownWebUiUrl("https://studio.google.com")
    )
  }

  @Test
  fun isKnownWebUiUrl_identifiesOtherProviderWebUIs() {
    assertTrue(
      AiProviderRegistry.isKnownWebUiUrl("https://platform.openai.com")
    )
    assertTrue(
      AiProviderRegistry.isKnownWebUiUrl("https://console.anthropic.com")
    )
  }

  @Test
  fun isKnownWebUiUrl_rejectsActualAPIEndpoints() {
    assertFalse(
      AiProviderRegistry.isKnownWebUiUrl("https://generativelanguage.googleapis.com/v1beta")
    )
    assertFalse(
      AiProviderRegistry.isKnownWebUiUrl("https://api.openai.com/v1")
    )
    assertFalse(
      AiProviderRegistry.isKnownWebUiUrl("https://api.anthropic.com/v1")
    )
    assertFalse(
      AiProviderRegistry.isKnownWebUiUrl("https://api.example.com/v1")
    )
  }

  @Test
  fun detectProtocolFromUrl_identifiesHuggingFaceEndpoint() {
    assertEquals(
      AiProtocol.HUGGING_FACE,
      AiProviderRegistry.detectProtocolFromUrl("https://api-inference.huggingface.co/models/Qwen/Qwen2.5-1.5B-Instruct")
    )
    assertEquals(
      AiProtocol.HUGGING_FACE,
      AiProviderRegistry.detectProtocolFromUrl("https://api-inference.huggingface.co/models/meta-llama/Llama-3.1-8B-Instruct")
    )
  }

  @Test
  fun detectProtocolFromUrl_doesNotMistakeHfForOtherProviders() {
    assertNotEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://api-inference.huggingface.co/models/Qwen/Qwen2.5-1.5B-Instruct")
    )
  }

  private fun assertNotEquals(expected: AiProtocol, actual: AiProtocol) {
    org.junit.Assert.assertNotEquals(expected, actual)
  }
}
