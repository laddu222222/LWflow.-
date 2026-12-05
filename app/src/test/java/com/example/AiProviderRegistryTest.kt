package com.example

import com.example.data.remote.ai.AiProviderRegistry
import com.example.domain.model.AiProtocol
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderRegistryTest {

  @Test
  fun resolveDirectConnection_acceptsCustomOpenAiCompatibleEndpoint() {
    val result = AiProviderRegistry.resolveDirectConnection(
      rawApiKey = "test-key",
      rawBaseUrl = "https://api.example.com/v1",
      formatOverride = AiProtocol.OPENAI_COMPATIBLE,
    )

    assertTrue(result.isSuccess)
    assertEquals(AiProtocol.OPENAI_COMPATIBLE, result.getOrThrow().protocol)
    assertEquals("https://api.example.com/v1", result.getOrThrow().baseUrl)
  }

  @Test
  fun resolveDirectConnection_preservesExplicitProviderProtocol() {
    val result = AiProviderRegistry.resolveDirectConnection(
      rawApiKey = "test-key",
      rawBaseUrl = "https://api.example.com/v1",
      formatOverride = AiProtocol.ANTHROPIC_MESSAGES,
    )

    assertTrue(result.isSuccess)
    assertEquals(AiProtocol.ANTHROPIC_MESSAGES, result.getOrThrow().protocol)
  }

  @Test
  fun resolveDirectConnection_rejectsInvalidEndpoint() {
    val result = AiProviderRegistry.resolveDirectConnection(
      rawApiKey = "test-key",
      rawBaseUrl = "not a url",
      formatOverride = AiProtocol.OPENAI_COMPATIBLE,
    )

    assertTrue(result.isFailure)
  }

  @Test
  fun sanitizeErrorForUi_redactsApiKeys() {
    val result = AiProviderRegistry.sanitizeErrorForUi("Request failed: api_key=secret-value")

    assertTrue(result.contains("[REDACTED]"))
    assertTrue(!result.contains("secret-value"))
  }
}
