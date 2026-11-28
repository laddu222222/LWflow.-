package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChromeAutomationScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  httpTestState: HttpTestUiState,
  isSavingRelay: Boolean = false,
  onRunHttpTest: (
    url: String,
    method: String,
    headersRaw: String,
    bodyPayload: String,
    authType: String,
    secretValue: String,
  ) -> Unit,
  onSaveRelayConnector: (
    workspaceId: String,
    name: String,
    description: String,
    connectorType: String,
    baseUrl: String,
    httpMethod: String,
    authType: String,
    headersSummary: String,
    samplePayload: String,
    published: Boolean,
    secretToken: String,
    onSaved: () -> Unit,
  ) -> Unit,
  onDeleteRelayConnector: (String) -> Unit = {},
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var relayName by remember { mutableStateOf("Chrome Extension Relay") }
  var relayUrl by remember { mutableStateOf("https://httpbin.org/post") }
  var targetUrl by remember { mutableStateOf("https://example.com") }
  var selectedAction by remember { mutableStateOf("extract_dom") }
  var bearerToken by remember { mutableStateOf("") }

  val relayPayload =
    remember(selectedAction, targetUrl) {
      JSONObject()
        .put("source", "lwflow_chrome_relay")
        .put("action", selectedAction)
        .put("targetUrl", targetUrl.trim())
        .put("captureMetadata", true)
        .toString(2)
    }

  Column(modifier = modifier.fillMaxSize()) {
    TopAppBar(
      title = { Text("Chrome Automation Relay", fontWeight = FontWeight.Bold) },
    )

    when (dashboardState) {
      is UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
          ErrorStateCard(message = dashboardState.message)
        }
      }
      is UiState.Success -> {
        val data = dashboardState.data
        val chromeRelays =
          remember(data.customIntegrations) {
            data.customIntegrations.filter {
              it.name.contains("chrome", ignoreCase = true) ||
                it.connectorType.contains("browser", ignoreCase = true) ||
                it.connectorType.contains("webhook", ignoreCase = true)
            }
          }

        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
          LazyColumn(
            modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Chrome Companion & Webhook Bridge", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  }
                  Text(
                    text = "Dispatch HTTPS commands to your desktop Chrome Extension or remote Playwright/Puppeteer relay. Desktop browser sessions run on your remote host; Android triggers and audits them over HTTPS.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Configure Chrome Relay Endpoint", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  OutlinedTextField(
                    value = relayName,
                    onValueChange = { relayName = it },
                    label = { Text("Relay Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chrome_relay_name_input"),
                  )
                  OutlinedTextField(
                    value = relayUrl,
                    onValueChange = { relayUrl = it },
                    label = { Text("HTTPS Relay Webhook URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chrome_relay_url_input"),
                  )
                  OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("Target Browser Tab URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("chrome_target_url_input"),
                  )
                  LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf("extract_dom", "capture_screenshot", "fill_form", "run_macro")) { action ->
                      FilterChip(
                        selected = selectedAction == action,
                        onClick = { selectedAction = action },
                        label = { Text(action) },
                      )
                    }
                  }
                  OutlinedTextField(
                    value = bearerToken,
                    onValueChange = { bearerToken = it },
                    label = { Text("Optional Relay Bearer Token (Keystore encrypted)") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                  )
                  JsonCodeBlock(
                    title = "CHROME RELAY COMMAND PAYLOAD",
                    code = relayPayload,
                    onCopied = onCopied,
                  )
                  Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                      onClick = {
                        onRunHttpTest(
                          relayUrl,
                          "POST",
                          "Content-Type: application/json",
                          relayPayload,
                          if (bearerToken.isNotBlank()) "bearer" else "none",
                          bearerToken,
                        )
                      },
                      enabled = !httpTestState.isRunning && relayUrl.isNotBlank(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chrome_test_relay_button"),
                    ) {
                      if (httpTestState.isRunning) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                      } else {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                      }
                      Spacer(Modifier.width(6.dp))
                      Text("Test Relay")
                    }
                    Button(
                      onClick = {
                        onSaveRelayConnector(
                          data.activeWorkspace.workspaceId,
                          relayName,
                          "Chrome browser relay action: $selectedAction",
                          "browser_relay",
                          relayUrl,
                          "POST",
                          if (bearerToken.isNotBlank()) "bearer" else "none",
                          "Content-Type: application/json",
                          relayPayload,
                          false,
                          bearerToken,
                        ) { bearerToken = "" }
                      },
                      enabled = !isSavingRelay && relayName.isNotBlank() && relayUrl.isNotBlank(),
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chrome_save_relay_button"),
                    ) {
                      if (isSavingRelay) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                      } else {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                      }
                      Spacer(Modifier.width(6.dp))
                      Text(if (isSavingRelay) "Saving..." else "Save Relay")
                    }
                  }
                }
              }
            }

            httpTestState.preview?.let { preview ->
              item {
                Card(
                  modifier = Modifier.fillMaxWidth(),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text("Last Chrome Relay Test", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                      StatusPill(
                        label = if (preview.succeeded) "HTTP ${preview.statusCode} • ${preview.durationMs}ms" else "Failed",
                        tone = if (preview.succeeded) PillTone.SUCCESS else PillTone.ERROR,
                      )
                    }
                    JsonCodeBlock(
                      title = "RELAY RESPONSE",
                      code = preview.responseBody.ifBlank { preview.errorMessage.orEmpty() },
                      onCopied = onCopied,
                    )
                  }
                }
              }
            }

            item {
              Text(
                text = "Saved Browser & Webhook Relays (${chromeRelays.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
              )
            }

            if (chromeRelays.isEmpty()) {
              item {
                EmptyStateCard(
                  icon = Icons.Default.Webhook,
                  title = "No Chrome relays saved yet",
                  message = "Save a Chrome extension or headless browser webhook above to reuse it across workflows.",
                )
              }
            } else {
              items(chromeRelays, key = { it.customId }) { item ->
                Card(
                  onClick = {
                    relayName = item.name
                    relayUrl = item.baseUrl
                  },
                  modifier = Modifier.fillMaxWidth(),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        StatusPill(label = item.httpMethod, tone = PillTone.PRIMARY)
                      }
                      Text(item.baseUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                      if (item.description.isNotBlank()) {
                        Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                      }
                    }
                    IconButton(onClick = { onDeleteRelayConnector(item.customId) }) {
                      Icon(Icons.Default.DeleteOutline, contentDescription = "Delete relay")
                    }
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
