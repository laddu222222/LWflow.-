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
  fun detectProtocolFromUrl_huggingFaceRouterIsOpenAiCompatible() {
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://api-inference.huggingface.co/models/Qwen/Qwen2.5-1.5B-Instruct")
    )
    assertEquals(
      AiProtocol.OPENAI_COMPATIBLE,
      AiProviderRegistry.detectProtocolFromUrl("https://router.huggingface.co/v1")
    )
  }

  @Test
  fun detectProtocolFromUrl_doesNotMistakeHfForOtherProviders() {
    val hfUrl = "https://api-inference.huggingface.co/models/Qwen/Qwen2.5-1.5B-Instruct"
    assertNotEquals(AiProtocol.GOOGLE_GEMINI, AiProviderRegistry.detectProtocolFromUrl(hfUrl))
    assertNotEquals(AiProtocol.ANTHROPIC_MESSAGES, AiProviderRegistry.detectProtocolFromUrl(hfUrl))
  }

  private fun assertNotEquals(expected: AiProtocol, actual: AiProtocol) {
    org.junit.Assert.assertNotEquals(expected, actual)
  }
}
