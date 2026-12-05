package com.example

import com.example.data.remote.LwflowBackendClient
import com.example.data.remote.ai.AiAttachmentPayload
import com.example.data.remote.ai.AiChatTurn
import com.example.data.remote.ai.AnthropicMessagesAdapter
import com.example.data.remote.ai.GoogleGeminiRestAdapter
import com.example.data.remote.ai.OpenAiCompatibleAdapter
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.model.AiConnectionMode
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.domain.model.ChromeDownloadItem
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.nio.charset.StandardCharsets
import java.util.Base64

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MultimodalAndWorkflowEditTest {

  @Test
  fun parseEditedWorkflowJson_preservesTriggerFiltersInvalidEdgesAndAutoLayouts() {
    val existing =
      listOf(
        WorkflowNode(
          id = "n1",
          type = WorkflowNodeType.TRIGGER_WEBHOOK,
          label = "Webhook",
        ),
        WorkflowNode(
          id = "n2",
          type = WorkflowNodeType.ACTION_HTTP,
          label = "Fetch",
        ),
      )

    val aiResponse =
      """
      Here is the updated workflow:
      ```json
      {
        "summary": "Added Error Handler and notification step",
        "nodes": [
          {"id": "n1", "nodeType": "action_http", "label": "Should stay trigger", "endpointOrExpression": "https://hooks.lwflow.dev/in"},
          {"id": "n2", "nodeType": "action_http", "label": "Fetch CRM", "endpointOrExpression": "https://api.example.com/crm"},
          {"id": "n3", "nodeType": "control_error_handler", "label": "Error Handler", "configSummary": "retry=2"}
        ],
        "connections": [
          {"id": "e1", "sourceId": "n1", "targetId": "n2"},
          {"id": "e_self", "sourceId": "n2", "targetId": "n2"},
          {"id": "e_missing", "sourceId": "n2", "targetId": "n999"},
          {"id": "e2", "sourceId": "n2", "targetId": "n3", "branchLabel": "onError"}
        ]
      }
      ```
      """.trimIndent()

    val result = AiWorkflowGenerator.parseEditedWorkflowJson(aiResponse, "gemini-2.5-flash", existing)
    assertEquals("Added Error Handler and notification step", result.summary)
    assertEquals(3, result.nodes.size)
    // First node must remain a trigger node
    assertTrue(result.nodes.first().type.isTrigger)
    // Invalid self-edge and dangling target edge filtered out
    assertEquals(2, result.connections.size)
    assertEquals(listOf("n1->n2", "n2->n3"), result.connections.map { "${it.sourceId}->${it.targetId}" })
    assertEquals("onError", result.connections[1].branchLabel)
    assertTrue(result.validation.passed)
  }

  @Test
  fun multimodalChatAdapters_encodeImageAndDocumentPayloadsForOpenAiAnthropicAndGemini() = runTest {
    var openAiBody = ""
    var anthropicBody = ""
    var geminiBody = ""
    var imagenCalled = false

    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/openai/v1/chat/completions") { ex ->
      openAiBody = ex.requestBody.bufferedReader(StandardCharsets.UTF_8).readText()
      val bytes = """{"choices":[{"message":{"content":"Seen image + doc in OpenAI"}}]}""".toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, bytes.size.toLong())
      ex.responseBody.use { it.write(bytes) }
    }
    server.createContext("/openai/v1/images/generations") { ex ->
      imagenCalled = true
      val pngB64 = Base64.getEncoder().encodeToString(byteArrayOf(1, 2, 3, 4))
      val bytes = """{"data":[{"b64_json":"$pngB64"}]}""".toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, bytes.size.toLong())
      ex.responseBody.use { it.write(bytes) }
    }
    server.createContext("/anthropic/v1/messages") { ex ->
      anthropicBody = ex.requestBody.bufferedReader(StandardCharsets.UTF_8).readText()
      val bytes = """{"content":[{"type":"text","text":"Seen image + PDF in Claude"}]}""".toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, bytes.size.toLong())
      ex.responseBody.use { it.write(bytes) }
    }
    server.createContext("/gemini/v1beta/models/gemini-2.5-flash:generateContent") { ex ->
      geminiBody = ex.requestBody.bufferedReader(StandardCharsets.UTF_8).readText()
      val bytes =
        """{"candidates":[{"content":{"parts":[{"text":"Seen image + video + pdf in Gemini"}]}}]}"""
          .toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, bytes.size.toLong())
      ex.responseBody.use { it.write(bytes) }
    }
    server.start()

    try {
      val port = server.address.port
      val client = OkHttpClient()
      val imageAttachment =
        AiAttachmentPayload(
          filename = "diagram.png",
          mimeType = "image/png",
          dataBase64 = Base64.getEncoder().encodeToString("fake-png".toByteArray()),
        )
      val pdfAttachment =
        AiAttachmentPayload(
          filename = "spec.pdf",
          mimeType = "application/pdf",
          dataBase64 = Base64.getEncoder().encodeToString("%PDF-1.4".toByteArray()),
        )
      val textAttachment =
        AiAttachmentPayload(
          filename = "notes.txt",
          mimeType = "text/plain",
          textContent = "Retry backoff = 2s",
        )
      val videoAttachment =
        AiAttachmentPayload(
          filename = "demo.mp4",
          mimeType = "video/mp4",
          dataBase64 = Base64.getEncoder().encodeToString("mp4data".toByteArray()),
        )

      val openAiConfig =
        AiModelConfig(
          id = "m_openai",
          mode = AiConnectionMode.CUSTOM,
          providerId = "openai",
          modelName = "gpt-4o",
          baseUrl = "http://127.0.0.1:$port/openai/v1",
          resolvedProtocol = AiProtocol.OPENAI_COMPATIBLE,
        )
      val openAiAdapter = OpenAiCompatibleAdapter(client)
      val openAiRes =
        openAiAdapter.generateText(
          config = openAiConfig,
          endpointBaseUrl = "http://127.0.0.1:$port/openai/v1",
          apiKey = "sk-test",
          systemPrompt = "Be helpful",
          messages = listOf(AiChatTurn(isUser = true, text = "Inspect diagram", attachments = listOf(imageAttachment, textAttachment))),
        )
      assertTrue(openAiRes.isSuccess)
      assertTrue(openAiBody.contains("image_url"))
      assertTrue(openAiBody.contains("Retry backoff = 2s"))

      val imgRes =
        openAiAdapter.generateImage(
          config = openAiConfig,
          endpointBaseUrl = "http://127.0.0.1:$port/openai/v1",
          apiKey = "sk-test",
          modelName = "dall-e-3",
          prompt = "Neon cyberpunk automation graph",
          size = "1024x1024",
        )
      assertTrue(imgRes.isSuccess)
      assertTrue(imagenCalled)
      assertEquals("image/png", imgRes.getOrNull()?.mimeType)

      val anthropicConfig =
        AiModelConfig(
          id = "m_ant",
          mode = AiConnectionMode.CUSTOM,
          providerId = "anthropic",
          modelName = "claude-sonnet-4",
          baseUrl = "http://127.0.0.1:$port/anthropic/v1",
          resolvedProtocol = AiProtocol.ANTHROPIC_MESSAGES,
        )
      val anthropicAdapter = AnthropicMessagesAdapter(client)
      val antRes =
        anthropicAdapter.generateText(
          config = anthropicConfig,
          endpointBaseUrl = "http://127.0.0.1:$port/anthropic/v1",
          apiKey = "ant-test",
          systemPrompt = "Be helpful",
          messages = listOf(AiChatTurn(isUser = true, text = "Check PDF", attachments = listOf(imageAttachment, pdfAttachment))),
        )
      assertTrue(antRes.isSuccess)
      assertTrue(anthropicBody.contains("\"type\":\"image\""))
      assertTrue(anthropicBody.contains("\"type\":\"document\""))

      val geminiConfig =
        AiModelConfig(
          id = "m_gem",
          mode = AiConnectionMode.CUSTOM,
          providerId = "google_gemini",
          modelName = "gemini-2.5-flash",
          baseUrl = "http://127.0.0.1:$port/gemini/v1beta",
          resolvedProtocol = AiProtocol.GOOGLE_GEMINI,
        )
      val geminiAdapter = GoogleGeminiRestAdapter(client)
      val gemRes =
        geminiAdapter.generateText(
          config = geminiConfig,
          endpointBaseUrl = "http://127.0.0.1:$port/gemini/v1beta",
          apiKey = "AIza-test",
          systemPrompt = "Be helpful",
          messages = listOf(AiChatTurn(isUser = true, text = "Check clip and PDF", attachments = listOf(imageAttachment, videoAttachment, pdfAttachment))),
        )
      assertTrue(gemRes.isSuccess)
      val normalizedGemini = geminiBody.replace("\\/", "/")
      assertTrue(normalizedGemini.contains("inlineData"))
      assertTrue(normalizedGemini.contains("video/mp4"))
      assertTrue(normalizedGemini.contains("application/pdf"))
    } finally {
      server.stop(0)
    }
  }

  @Test
  fun chromeDownloadsSerialization_roundTripsCleanly() {
    val items =
      listOf(
        ChromeDownloadItem(
          id = "dl_1",
          downloadManagerId = 77L,
          fileName = "invoice.pdf",
          url = "https://example.com/invoice.pdf",
          mimeType = "application/pdf",
          contentLengthBytes = 42_500L,
          status = "Queued",
        ),
        ChromeDownloadItem(
          id = "dl_2",
          downloadManagerId = -1L,
          fileName = "report.csv",
          url = "https://example.com/report.csv",
          mimeType = "text/csv",
          contentLengthBytes = 1_200L,
          status = "Queued",
        ),
      )
    val serialized = ChromeDownloadItem.serializeList(items)
    val restored = ChromeDownloadItem.parseList(serialized)
    assertEquals(2, restored.size)
    assertEquals("invoice.pdf", restored[0].fileName)
    assertEquals(77L, restored[0].downloadManagerId)
    assertEquals("report.csv", restored[1].fileName)
  }

  @Test
  fun backendClient_loginAndTerminalInfo_roundTripsWithLocalServer() = runTest {
    val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
    server.createContext("/api/v1/auth/login") { ex ->
      val body =
        """{"data":{"accessToken":"jwt-123","refreshToken":"ref-456","user":{"email":"dev@lwflow.local"},"workspaces":[{"id":"ws_1"}]}}"""
          .toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, body.size.toLong())
      ex.responseBody.use { it.write(body) }
    }
    server.createContext("/api/v1/terminal/info") { ex ->
      val auth = ex.requestHeaders.getFirst("Authorization")
      val ws = ex.requestHeaders.getFirst("X-Workspace-Id")
      assertEquals("Bearer jwt-123", auth)
      assertEquals("ws_1", ws)
      val body =
        """{"data":{"gitBranch":"main","allowedBinaries":["ls","pwd","git","node"]}}"""
          .toByteArray(StandardCharsets.UTF_8)
      ex.sendResponseHeaders(200, body.size.toLong())
      ex.responseBody.use { it.write(body) }
    }
    server.start()

    try {
      val base = "http://127.0.0.1:${server.address.port}"
      val client = LwflowBackendClient()
      val loginRes = client.login(base, "dev@lwflow.local", "StrongPass123!")
      assertTrue(loginRes.ok)
      assertEquals("jwt-123", loginRes.payload?.getJSONObject("data")?.getString("accessToken"))

      val infoRes = client.getTerminalInfo(base, "jwt-123", "ws_1")
      assertTrue(infoRes.ok)
      assertEquals("main", infoRes.payload?.getJSONObject("data")?.getString("gitBranch"))
    } finally {
      server.stop(0)
    }
  }
}
