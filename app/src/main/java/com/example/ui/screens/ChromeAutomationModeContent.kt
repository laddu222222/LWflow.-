package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.webkit.WebView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.BrowserTabState
import com.example.domain.model.BrowserTaskPlan
import com.example.domain.model.BrowserTaskStep
import com.example.domain.model.CHROME_HOME_URL
import com.example.domain.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.JsonCodeBlock
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.viewmodel.HttpTestUiState
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot
import org.json.JSONObject

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ChromeAutomationModeContent(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  httpTestState: HttpTestUiState,
  activeTab: BrowserTabState,
  webViewRef: WebView?,
  browserTaskPlan: BrowserTaskPlan?,
  isSavingRelay: Boolean,
  onGenerateTaskPlan: (goal: String, targetUrl: String) -> Unit,
  onTogglePauseTaskPlan: () -> Unit,
  onStopTaskPlan: () -> Unit,
  onMarkTaskStepDone: (String) -> Unit,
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
  onDeleteRelayConnector: (String) -> Unit,
  onCopied: () -> Unit,
  onNavigateTargetUrl: (String) -> Unit = {},
  onDispatchCloudBrowserPlan: () -> Unit = {},
  onNotifyUser: (String) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val isHomePage = activeTab.url == CHROME_HOME_URL
  var extractedDomJson by remember { mutableStateOf<String?>(null) }
  var capturedBitmap by remember { mutableStateOf<Bitmap?>(null) }
  var taskGoalInput by remember { mutableStateOf("") }
  var pendingGuardrailStep by remember { mutableStateOf<BrowserTaskStep?>(null) }
  var browserAutomationApproved by remember(activeTab.url) { mutableStateOf(false) }
  var pendingAutomationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

  var relayName by remember { mutableStateOf("Chrome Extension Relay") }
  var relayUrl by remember { mutableStateOf("https://httpbin.org/post") }
  var targetUrl by remember(activeTab.url) {
    mutableStateOf(if (isHomePage) "https://example.com" else activeTab.url)
  }
  var selectedAction by remember { mutableStateOf("extract_dom") }
  var bearerToken by remember { mutableStateOf("") }
  var showRelayConfirmDialog by remember { mutableStateOf(false) }

  val relayPayload =
    remember(selectedAction, targetUrl) {
      JSONObject()
        .put("source", "lwflow_chrome_relay")
        .put("action", selectedAction)
        .put("targetUrl", targetUrl.trim())
        .put("captureMetadata", true)
        .toString(2)
    }

  when (dashboardState) {
    is UiState.Loading -> {
      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
    }
    is UiState.Error -> {
      Box(modifier = modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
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

      Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
          modifier = Modifier.widthIn(max = 880.dp).fillMaxSize(),
          contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 136.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          item {
            LwflowGlassCard(highlightBorder = browserTaskPlan != null, modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text("Browser Task Planner", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                OutlinedTextField(
                  value = taskGoalInput,
                  onValueChange = { taskGoalInput = it },
                  label = { Text("Describe browser task (e.g. Extract pricing table & capture snapshot)") },
                  minLines = 2,
                  maxLines = 4,
                  modifier = Modifier.fillMaxWidth().testTag("browser_task_goal_input"),
                )
                PrimaryGradientButton(
                  onClick = { onGenerateTaskPlan(taskGoalInput, targetUrl) },
                  enabled = taskGoalInput.isNotBlank(),
                  modifier = Modifier.fillMaxWidth().testTag("browser_plan_button"),
                ) {
                  Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Build Supervised Browser Plan", fontWeight = FontWeight.Bold)
                }

                browserTaskPlan?.let { plan ->
                  HorizontalDivider()
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text("Plan: ${plan.goal}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                      Text("Target: ${plan.targetUrl}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                      OutlinedButton(
                        onClick = onTogglePauseTaskPlan,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) {
                        Icon(if (plan.isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (plan.isPaused) "Resume" else "Pause")
                      }
                      OutlinedButton(
                        onClick = onStopTaskPlan,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) {
                        Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Stop")
                      }
                    }
                  }

                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    StatusPill(
                      label = if (browserAutomationApproved) "Automation Permitted" else "Permission Required",
                      tone = if (browserAutomationApproved) PillTone.SUCCESS else PillTone.WARNING,
                    )
                    if (browserAutomationApproved) {
                      TextButton(
                        onClick = { browserAutomationApproved = false },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chrome_revoke_automation_button"),
                      ) {
                        Text("Revoke Permission")
                      }
                    }
                  }

                  OutlinedButton(
                    onClick = {
                      if (browserAutomationApproved) {
                        onDispatchCloudBrowserPlan()
                      } else {
                        pendingAutomationAction = { onDispatchCloudBrowserPlan() }
                      }
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("chrome_dispatch_cloud_plan_button"),
                  ) {
                    Icon(Icons.Default.Webhook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Run Plan on Cloud Playwright Server")
                  }

                  fun executeLocalBrowserStep(step: BrowserTaskStep) {
                    val wv = webViewRef
                    when {
                      step.id == "step_nav" || step.action.contains("Navigate", ignoreCase = true) -> {
                        onNavigateTargetUrl(plan.targetUrl)
                        wv?.loadUrl(plan.targetUrl)
                        onMarkTaskStepDone(step.id)
                      }
                      step.id == "step_dom" || step.action.contains("Inspect", ignoreCase = true) || step.action.contains("Extract", ignoreCase = true) -> {
                        if (wv != null && !isHomePage) {
                          wv.evaluateJavascript(
                            """
                            (function(){
                              return JSON.stringify({
                                title: document.title || '',
                                url: window.location.href || '',
                                linksCount: document.querySelectorAll('a').length,
                                headings: Array.from(document.querySelectorAll('h1,h2')).slice(0,5).map(function(h){return h.innerText;})
                              });
                            })();
                            """.trimIndent()
                          ) { raw ->
                            extractedDomJson = raw ?: "{\"status\":\"evaluated\"}"
                          }
                          onMarkTaskStepDone(step.id)
                        } else {
                          onNotifyUser("Load '${plan.targetUrl}' in Browser mode first, or run this plan on Cloud Playwright Server.")
                        }
                      }
                      step.id == "step_snap" || step.action.contains("Snapshot", ignoreCase = true) -> {
                        if (wv != null && wv.width > 0 && wv.height > 0 && !isHomePage) {
                          val bmp = Bitmap.createBitmap(wv.width.coerceAtMost(1080), wv.height.coerceAtMost(1440), Bitmap.Config.ARGB_8888)
                          wv.draw(Canvas(bmp))
                          capturedBitmap = bmp
                          onMarkTaskStepDone(step.id)
                        } else {
                          onNotifyUser("Open a live webpage in Browser mode before capturing a snapshot.")
                        }
                      }
                      else -> {
                        if (wv != null && !isHomePage) {
                          wv.evaluateJavascript(
                            """
                            (function(){
                              return JSON.stringify({
                                title: document.title || '',
                                url: window.location.href || '',
                                headingsCount: document.querySelectorAll('h1,h2,h3').length,
                                interactiveCount: document.querySelectorAll('button,a,input,form').length
                              });
                            })();
                            """.trimIndent()
                          ) { raw ->
                            extractedDomJson = raw ?: "{\"status\":\"inspected\"}"
                          }
                          onMarkTaskStepDone(step.id)
                        } else {
                          onNotifyUser("Open a live webpage in Browser mode first (or run on Cloud Playwright Server).")
                        }
                      }
                    }
                  }

                  plan.steps.forEach { step ->
                    val isDone = step.status == "completed"
                    Surface(
                      shape = RoundedCornerShape(12.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                          Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(step.action, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (step.requiresConfirmation) {
                              StatusPill(label = "Confirm Required", tone = PillTone.WARNING)
                            }
                          }
                          Text(step.targetDescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (isDone) {
                          Icon(Icons.Default.CheckCircle, contentDescription = "Completed", tint = MaterialTheme.colorScheme.secondary)
                        } else {
                          Button(
                            onClick = {
                              val triggerStep: () -> Unit = {
                                if (step.requiresConfirmation) {
                                  pendingGuardrailStep = step
                                } else {
                                  executeLocalBrowserStep(step)
                                }
                              }
                              if (browserAutomationApproved) {
                                triggerStep()
                              } else {
                                pendingAutomationAction = triggerStep
                              }
                            },
                            enabled = !plan.isPaused,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                          ) { Text("Run") }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          item {
            LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Default.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Spacer(Modifier.width(8.dp))
                  Column(modifier = Modifier.weight(1f)) {
                    Text("Active Browser Session Inspector", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("Current tab: ${activeTab.title} (${activeTab.url})", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                  }
                }

                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Button(
                    onClick = {
                      val wv = webViewRef
                      if (wv != null && !isHomePage) {
                        wv.evaluateJavascript(
                          """
                          (function(){
                            return JSON.stringify({
                              title: document.title || '',
                              url: window.location.href || '',
                              linksCount: document.querySelectorAll('a').length,
                              headingsCount: document.querySelectorAll('h1,h2,h3').length,
                              formsCount: document.querySelectorAll('form').length,
                              textPreview: (document.body && document.body.innerText ? document.body.innerText : '').slice(0, 400)
                            });
                          })();
                          """.trimIndent()
                        ) { raw ->
                          extractedDomJson = raw ?: "{\"status\":\"no_dom_response\"}"
                        }
                      } else {
                        extractedDomJson =
                          JSONObject()
                            .put("status", "no_webpage_loaded")
                            .put("note", "Open a URL in Browser mode first, then inspect its DOM.")
                            .toString(2)
                      }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chrome_extract_dom_button"),
                  ) {
                    Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Inspect DOM")
                  }

                  OutlinedButton(
                    onClick = {
                      val wv = webViewRef
                      if (wv != null && wv.width > 0 && wv.height > 0 && !isHomePage) {
                        val bmp = Bitmap.createBitmap(wv.width.coerceAtMost(1080), wv.height.coerceAtMost(1440), Bitmap.Config.ARGB_8888)
                        val canvas = Canvas(bmp)
                        wv.draw(canvas)
                        capturedBitmap = bmp
                      }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chrome_capture_snapshot_button"),
                  ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Capture Snapshot")
                  }
                }

                extractedDomJson?.let { dom ->
                  JsonCodeBlock(title = "EXTRACTED DOM METADATA", code = dom, onCopied = onCopied)
                }

                capturedBitmap?.let { bmp ->
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Image(
                      bitmap = bmp.asImageBitmap(),
                      contentDescription = "Captured WebView snapshot",
                      contentScale = ContentScale.Crop,
                      modifier = Modifier.fillMaxWidth().height(180.dp),
                    )
                  }
                }
              }
            }
          }

          item {
            LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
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
                    onClick = { showRelayConfirmDialog = true },
                    enabled = !httpTestState.isRunning && relayUrl.isNotBlank(),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("chrome_test_relay_button"),
                  ) {
                    if (httpTestState.isRunning) {
                      CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                      Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(6.dp))
                    Text("Run Relay")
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
              LwflowGlassCard(highlightBorder = preview.succeeded, modifier = Modifier.fillMaxWidth()) {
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
              LwflowGlassCard(
                onClick = {
                  relayName = item.name
                  relayUrl = item.baseUrl
                },
                modifier = Modifier.fillMaxWidth(),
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

  pendingGuardrailStep?.let { step ->
    AlertDialog(
      onDismissRequest = { pendingGuardrailStep = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.error)
          Text("Approve Browser Step?")
        }
      },
      text = {
        Text("Step '${step.action}' involves a mutating or form action (${step.targetDescription}). Confirm you want to proceed.")
      },
      confirmButton = {
        Button(
          onClick = {
            val wv = webViewRef
            if (wv != null && !isHomePage) {
              wv.evaluateJavascript(
                """
                (function(){
                  return JSON.stringify({
                    approvedStep: ${JSONObject.quote(step.action)},
                    url: window.location.href || '',
                    title: document.title || '',
                    formsCount: document.querySelectorAll('form').length,
                    buttonsCount: document.querySelectorAll('button,input[type="submit"]').length
                  });
                })();
                """.trimIndent()
              ) { raw ->
                extractedDomJson = raw ?: "{\"approvedStep\":${JSONObject.quote(step.action)}}"
              }
              onMarkTaskStepDone(step.id)
            } else {
              onNotifyUser("Load a live webpage in Browser mode before approving page actions, or use Cloud Playwright Server.")
            }
            pendingGuardrailStep = null
          }
        ) { Text("Approve Step") }
      },
      dismissButton = {
        TextButton(onClick = { pendingGuardrailStep = null }) { Text("Cancel") }
      },
    )
  }

  if (showRelayConfirmDialog) {
    AlertDialog(
      onDismissRequest = { showRelayConfirmDialog = false },
      title = { Text("Dispatch Browser Relay Action?") },
      text = { Text("Send '$selectedAction' command for '${targetUrl.trim()}' to HTTPS endpoint '${relayUrl.trim()}'?") },
      confirmButton = {
        Button(
          onClick = {
            showRelayConfirmDialog = false
            onRunHttpTest(
              relayUrl,
              "POST",
              "Content-Type: application/json",
              relayPayload,
              if (bearerToken.isNotBlank()) "bearer" else "none",
              bearerToken,
            )
          }
        ) { Text("Confirm & Send") }
      },
      dismissButton = {
        TextButton(onClick = { showRelayConfirmDialog = false }) { Text("Cancel") }
      },
    )
  }

  pendingAutomationAction?.let { action ->
    val targetDomain =
      runCatching { java.net.URI(targetUrl.trim()).host ?: targetUrl.trim() }.getOrDefault(targetUrl.trim())
    val isNonHttpsRemote =
      targetUrl.trim().startsWith("http://", ignoreCase = true) &&
        !targetDomain.equals("localhost", ignoreCase = true) &&
        targetDomain != "127.0.0.1" &&
        targetDomain != "10.0.2.2"
    AlertDialog(
      onDismissRequest = { pendingAutomationAction = null },
      title = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
          Text("Allow AI Browser Automation?")
        }
      },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            "Allow LWflow to inspect DOM structure, capture snapshots, or run the planned automation steps on '$targetDomain' for this tab session?",
            style = MaterialTheme.typography.bodyMedium,
          )
          if (isNonHttpsRemote) {
            Text(
              "Security Notice: This URL uses cleartext HTTP instead of HTTPS. Only proceed if you trust this endpoint.",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.error,
              fontWeight = FontWeight.SemiBold,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            browserAutomationApproved = true
            val run = action
            pendingAutomationAction = null
            run()
          },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("chrome_approve_automation_button"),
        ) { Text("Allow for Tab") }
      },
      dismissButton = {
        TextButton(onClick = { pendingAutomationAction = null }) { Text("Deny") }
      },
    )
  }
}
