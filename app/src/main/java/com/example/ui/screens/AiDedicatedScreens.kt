package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.InputChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.EnhancedPromptResult
import com.example.domain.model.AiPreferencesState
import com.example.domain.model.AiProviderConnection
import com.example.domain.model.AiUsageStats
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.pillTone
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiChatScreen(
  messages: List<AiConversationMessage>,
  isSending: Boolean,
  defaultModelId: String,
  onSendMessage: (String, String) -> Unit,
  onClearChat: () -> Unit,
  onOpenModels: () -> Unit = {},
  onOpenWorkflows: () -> Unit = {},
  providers: List<AiProviderConnection> = emptyList(),
  onSelectModel: ((String) -> Unit)? = null,
  onRetryMessage: ((AiConversationMessage) -> Unit)? = null,
  isPrimaryTab: Boolean = false,
  onBack: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  val context = LocalContext.current
  var input by remember { mutableStateOf("") }
  var showAttachMenu by remember { mutableStateOf(false) }
  var showModelMenu by remember { mutableStateOf(false) }
  var attachedNames by remember { mutableStateOf<List<String>>(emptyList()) }
  var composerNotice by remember { mutableStateOf<String?>(null) }
  val listState = rememberLazyListState()

  val selectableModels =
    remember(providers, defaultModelId) {
      val geminiDefaults = listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-argon")
      val configuredExternal =
        providers
          .filter { it.providerId != "gemini" && (it.verified || it.hasKey) }
          .flatMap { listOf(it.selectedModel) + it.availableModels }
          .map { it.trim() }
          .filter { it.isNotBlank() }
      (listOf(defaultModelId.trim()) + geminiDefaults + configuredExternal)
        .filter { it.isNotBlank() }
        .distinct()
    }

  val docPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        var name = "attachment"
        var sizeBytes = 0L
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (cursor.moveToFirst()) {
            if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
            if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
          }
        }
        if (sizeBytes > 5 * 1024 * 1024) {
          composerNotice = "File exceeds 5 MB limit."
        } else {
          attachedNames = (attachedNames + name).distinct()
          composerNotice = null
        }
      }
    }

  val voiceLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK) {
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        if (!spoken.isNullOrEmpty()) {
          input = if (input.isBlank()) spoken else "${input.trimEnd()} $spoken"
          composerNotice = null
        }
      }
    }

  val showThinkingRow = isSending && messages.none { it.isStreaming }
  val totalScrollItems = messages.size + if (showThinkingRow) 1 else 0
  LaunchedEffect(totalScrollItems, messages.lastOrNull()?.text?.length) {
    if (totalScrollItems > 0) {
      listState.animateScrollToItem(totalScrollItems - 1)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Chat", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          if (onBack != null) {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          }
        },
        actions = {
          IconButton(onClick = onClearChat, modifier = Modifier.testTag("ai_chat_clear_button")) {
            Icon(Icons.Default.DeleteSweep, contentDescription = "Clear AI Chat")
          }
        },
      )
    },
  ) { innerPadding ->
    val imeVisible = WindowInsets.isImeVisible
    val isDark = isDarkSurfaceTheme()
    Column(
      modifier =
        Modifier.fillMaxSize()
          .padding(innerPadding)
          .consumeWindowInsets(innerPadding)
          .imePadding(),
    ) {
      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("ai_chat_welcome_banner"),
        shape = RoundedCornerShape(16.dp),
        color =
          if (isDark) GlassPanelTranslucentDark
          else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border =
          BorderStroke(
            1.dp,
            if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant,
          ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Default.AutoAwesome,
            contentDescription = null,
            tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = "Started a fresh AI Chat thread. Ask about workflow logic, nodes, or debugging.",
            style = MaterialTheme.typography.bodySmall,
            color =
              if (isDark) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        items(messages, key = { it.id }) { msg ->
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart,
          ) {
            Card(
              shape = RoundedCornerShape(16.dp),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    when {
                      msg.isError -> MaterialTheme.colorScheme.errorContainer
                      msg.isUser -> MaterialTheme.colorScheme.primary
                      isDark -> GlassPanelTranslucentDark
                      else -> MaterialTheme.colorScheme.surfaceVariant
                    }
                ),
              border =
                when {
                  msg.isError -> BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                  !msg.isUser && isDark -> BorderStroke(1.dp, GlassBorderSubtle)
                  else -> null
                },
              modifier = Modifier.widthIn(max = 520.dp),
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (msg.isError) {
                  Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                  ) {
                    Icon(
                      imageVector = Icons.Default.ErrorOutline,
                      contentDescription = "Error",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                    Text(
                      text = msg.text,
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onErrorContainer,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (onRetryMessage != null && !msg.failedPrompt.isNullOrBlank()) {
                    OutlinedButton(
                      onClick = { onRetryMessage(msg) },
                      enabled = !isSending,
                      contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                      colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onErrorContainer),
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_chat_retry_button"),
                    ) {
                      Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Retry")
                    }
                  }
                } else {
                  Text(
                    text = msg.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                      when {
                        msg.isUser -> MaterialTheme.colorScheme.onPrimary
                        isDark -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                      },
                  )
                  if (msg.isStreaming) {
                    Row(
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.5.dp)
                      Text(
                        text = "Generating ($defaultModelId)...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                      )
                    }
                  } else if (
                    !msg.isUser &&
                      msg.text.contains("workflow", ignoreCase = true) &&
                      (msg.text.contains("node", ignoreCase = true) ||
                        msg.text.contains("trigger", ignoreCase = true) ||
                        msg.text.contains("lwflow", ignoreCase = true))
                  ) {
                    TextButton(
                      onClick = onOpenWorkflows,
                      contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    ) {
                      Icon(Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text("Open Workflows")
                    }
                  }
                }
              }
            }
          }
        }
        if (showThinkingRow) {
          item(key = "ai_chat_thinking_row") {
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant,
              border =
                BorderStroke(
                  1.dp,
                  if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                  text = "Thinking ($defaultModelId)...",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      val composerSurface =
        if (isDark) GlassPanelTranslucentDark
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
      val composerBorder =
        if (isDark) MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
        else MaterialTheme.colorScheme.outlineVariant

      Surface(
        modifier =
          Modifier.fillMaxWidth()
            .padding(
              start = 12.dp,
              end = 12.dp,
              top = 4.dp,
              bottom = if (isPrimaryTab && !imeVisible) 84.dp else 8.dp,
            ),
        shape = RoundedCornerShape(22.dp),
        color = composerSurface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, composerBorder),
        tonalElevation = 4.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!composerNotice.isNullOrBlank()) {
            Text(
              text = composerNotice.orEmpty(),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.error,
              modifier = Modifier.padding(horizontal = 4.dp),
            )
          }
          if (attachedNames.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
              items(attachedNames, key = { it }) { fileName ->
                InputChip(
                  selected = true,
                  onClick = { attachedNames = attachedNames - fileName },
                  label = { Text(fileName, maxLines = 1) },
                  trailingIcon = {
                    Icon(
                      Icons.Default.Close,
                      contentDescription = "Remove $fileName",
                      modifier = Modifier.size(14.dp),
                    )
                  },
                )
              }
            }
          }
          OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            placeholder = { Text("Ask anything or describe a workflow") },
            minLines = 1,
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_chat_input"),
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(
              modifier = Modifier.weight(1f),
              horizontalArrangement = Arrangement.spacedBy(2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box {
                IconButton(
                  onClick = { showAttachMenu = true },
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_attach_button"),
                ) {
                  Icon(
                    Icons.Default.Add,
                    contentDescription = "Attach file",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                DropdownMenu(expanded = showAttachMenu, onDismissRequest = { showAttachMenu = false }) {
                  DropdownMenuItem(
                    text = { Text("Image") },
                    onClick = {
                      showAttachMenu = false
                      docPickerLauncher.launch(arrayOf("image/*"))
                    },
                  )
                  DropdownMenuItem(
                    text = { Text("Document / JSON / Text") },
                    onClick = {
                      showAttachMenu = false
                      docPickerLauncher.launch(arrayOf("application/json", "text/*", "application/pdf"))
                    },
                  )
                }
              }
              IconButton(
                onClick = {
                  val raw = input.trim()
                  if (raw.isEmpty()) {
                    composerNotice = "Enter a task description first to enhance it."
                  } else {
                    input = "Automate: $raw\n• Trigger: specify schedule or event\n• Actions & destination: confirm target app/channel\n• Approval: require confirmation before external writes"
                    composerNotice = null
                  }
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_enhance_button"),
              ) {
                Icon(
                  Icons.Default.AutoAwesome,
                  contentDescription = "Enhance prompt",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
              IconButton(
                onClick = {
                  try {
                    val intent =
                      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your message")
                      }
                    voiceLauncher.launch(intent)
                  } catch (_: Exception) {
                    composerNotice = "Speech recognition is unavailable on this device."
                  }
                },
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_mic_button"),
              ) {
                Icon(
                  Icons.Default.Mic,
                  contentDescription = "Voice input",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Box {
                TextButton(
                  onClick = {
                    if (onSelectModel != null) showModelMenu = true else onOpenModels()
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_chat_model_selector"),
                ) {
                  Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = defaultModelId,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                if (onSelectModel != null) {
                  DropdownMenu(
                    expanded = showModelMenu,
                    onDismissRequest = { showModelMenu = false },
                  ) {
                    selectableModels.forEach { modelId ->
                      DropdownMenuItem(
                        text = { Text(modelId, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                          if (modelId == defaultModelId) {
                            Icon(
                              Icons.Default.Check,
                              contentDescription = "Selected",
                              modifier = Modifier.size(16.dp),
                              tint = MaterialTheme.colorScheme.primary,
                            )
                          }
                        },
                        onClick = {
                          showModelMenu = false
                          onSelectModel(modelId)
                        },
                      )
                    }
                    DropdownMenuItem(
                      text = { Text("Configure AI Providers...") },
                      leadingIcon = {
                        Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(16.dp))
                      },
                      onClick = {
                        showModelMenu = false
                        onOpenModels()
                      },
                    )
                  }
                }
              }
            }
            Button(
              onClick = {
                val text = input.trim()
                if (text.isNotEmpty()) {
                  val withAttachments =
                    if (attachedNames.isEmpty()) text
                    else "$text\n[Attached: ${attachedNames.joinToString(", ")}]"
                  input = ""
                  attachedNames = emptyList()
                  composerNotice = null
                  onSendMessage(withAttachments, defaultModelId)
                }
              },
              enabled = input.isNotBlank() && !isSending,
              contentPadding = PaddingValues(horizontal = 14.dp),
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_send_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PromptEnhancerScreen(
  enhancedPrompt: EnhancedPromptResult?,
  isEnhancing: Boolean,
  defaultModelId: String,
  onEnhancePrompt: (String, String) -> Unit,
  onClearEnhanced: () -> Unit,
  onOpenInCreator: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draftInput by remember { mutableStateOf("") }
  var editedSpec by remember(enhancedPrompt) { mutableStateOf(enhancedPrompt?.structuredPrompt.orEmpty()) }
  val clipboard = LocalClipboardManager.current

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Prompt Enhancer", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Raw Automation Idea", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            OutlinedTextField(
              value = draftInput,
              onValueChange = { draftInput = it },
              label = { Text("Describe rough workflow idea") },
              minLines = 3,
              maxLines = 6,
              modifier = Modifier.fillMaxWidth().testTag("enhancer_raw_input"),
            )
            PrimaryGradientButton(
              onClick = { onEnhancePrompt(draftInput, defaultModelId) },
              enabled = draftInput.isNotBlank() && !isEnhancing,
              modifier = Modifier.fillMaxWidth().testTag("enhancer_run_button"),
            ) {
              if (isEnhancing) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                Spacer(Modifier.width(8.dp))
                Text("Enhancing Specification...")
              } else {
                Icon(Icons.Default.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Enhance with AI", fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }

      enhancedPrompt?.let { res ->
        item {
          LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Structured Specification", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill(label = res.sourceNote, tone = PillTone.PRIMARY)
              }
              OutlinedTextField(
                value = editedSpec,
                onValueChange = { editedSpec = it },
                label = { Text("Editable Enhanced Prompt") },
                minLines = 3,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
              )
              Text("Trigger: ${res.triggerSummary}", style = MaterialTheme.typography.bodySmall)
              Text("Pipeline: ${res.actionsSummary}", style = MaterialTheme.typography.bodySmall)
              if (res.assumptions.isNotEmpty()) {
                Text("Prerequisites: ${res.assumptions.joinToString("; ")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                  onClick = {
                    val chosen = editedSpec.ifBlank { res.structuredPrompt }
                    onClearEnhanced()
                    onOpenInCreator(chosen)
                  },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Build in Creator")
                }
                OutlinedButton(
                  onClick = { clipboard.setText(AnnotatedString(editedSpec.ifBlank { res.structuredPrompt })) },
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                  Text("Copy Spec")
                }
                TextButton(onClick = onClearEnhanced, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                  Text("Clear")
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiExecutionAssistantScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  diagnosis: AiErrorDiagnosis?,
  isDiagnosing: Boolean,
  onDiagnose: (String) -> Unit,
  onApplyFixDraft: (AiErrorDiagnosis) -> Unit,
  onDismissDiagnosis: () -> Unit,
  onOpenExecutionDetail: (String) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Execution Assistant", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
      is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) { ErrorStateCard(dashboardState.message) }
      is UiState.Success -> {
        val runs =
          remember(dashboardState.data.executions) {
            dashboardState.data.executions.filter {
              it.parsedStatus() == ExecutionStatus.FAILED ||
                it.parsedStatus() == ExecutionStatus.WAITING ||
                !it.errorSummary.isNullOrBlank()
            }
          }
        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          diagnosis?.let { diag ->
            item {
              LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(diag.errorCategory, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismissDiagnosis) { Icon(Icons.Default.Close, contentDescription = "Close diagnosis") }
                  }
                  Text(diag.plainLanguageSummary, style = MaterialTheme.typography.bodyMedium)
                  Text("Root Cause: ${diag.likelyRootCause}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  Text("Recommended Fix: ${diag.recommendedFix}", style = MaterialTheme.typography.bodySmall)
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { onApplyFixDraft(diag) },
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) { Text("Apply Guarded Draft") }
                    OutlinedButton(
                      onClick = { onOpenExecutionDetail(diag.executionId) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("View Trace") }
                  }
                }
              }
            }
          }

          if (runs.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Build,
                title = "No failed or paused runs",
                message = "Whenever a workflow fails or pauses on an approval gate, analyze it here with AI Execution Assistant.",
              )
            }
          } else {
            items(runs, key = { it.executionId }) { exec ->
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(exec.workflowName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    StatusPill(label = exec.parsedStatus().label, tone = exec.parsedStatus().pillTone())
                  }
                  if (!exec.errorSummary.isNullOrBlank()) {
                    Text(exec.errorSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                  }
                  Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                      onClick = { onDiagnose(exec.executionId) },
                      enabled = !isDiagnosing,
                      modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                    ) {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                      Spacer(Modifier.width(6.dp))
                      Text(if (isDiagnosing) "Diagnosing..." else "Analyze with AI")
                    }
                    OutlinedButton(
                      onClick = { onOpenExecutionDetail(exec.executionId) },
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) { Text("Trace") }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiFieldAssistantScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  onSuggestField: (WorkflowNode, String, String, (AiWorkflowGenerator.AiFieldSuggestion) -> Unit) -> Unit,
  onAcceptIntoWorkflowNode: (WorkflowDocument, WorkflowNode) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var selectedWorkflowId by remember { mutableStateOf<String?>(null) }
  var selectedNodeId by remember { mutableStateOf<String?>(null) }
  var targetField by remember { mutableStateOf("config") }
  var isGenerating by remember { mutableStateOf(false) }
  var suggestion by remember { mutableStateOf<AiWorkflowGenerator.AiFieldSuggestion?>(null) }
  var editableValue by remember { mutableStateOf("") }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Field Assistant", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    when (dashboardState) {
      is UiState.Loading -> Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
      is UiState.Error -> Box(Modifier.fillMaxSize().padding(innerPadding).padding(20.dp), contentAlignment = Alignment.Center) { ErrorStateCard(dashboardState.message) }
      is UiState.Success -> {
        val workflows = dashboardState.data.workflows
        val selectedWf = workflows.firstOrNull { it.workflowId == selectedWorkflowId } ?: workflows.firstOrNull()
        val nodes = selectedWf?.parsedNodes().orEmpty()
        val selectedNode = nodes.firstOrNull { it.id == selectedNodeId } ?: nodes.firstOrNull()

        LazyColumn(
          modifier = Modifier.fillMaxSize().padding(innerPadding),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          if (selectedWf == null || selectedNode == null) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Tune,
                title = "No workflow nodes available",
                message = "Create a workflow with at least one node, then use AI Field Assistant to optimize expressions and payloads.",
              )
            }
          } else {
            item {
              Text("1. Select Workflow", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(workflows, key = { it.workflowId }) { wf ->
                  FilterChip(
                    selected = wf.workflowId == selectedWf.workflowId,
                    onClick = {
                      selectedWorkflowId = wf.workflowId
                      selectedNodeId = null
                      suggestion = null
                    },
                    label = { Text(wf.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  )
                }
              }
            }

            item {
              Text("2. Select Node", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(nodes, key = { it.id }) { n ->
                  FilterChip(
                    selected = n.id == selectedNode.id,
                    onClick = {
                      selectedNodeId = n.id
                      suggestion = null
                    },
                    label = { Text(n.label, maxLines = 1) },
                  )
                }
              }
            }

            item {
              Text("3. Select Target Field", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Spacer(Modifier.height(6.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("endpoint" to "Endpoint / Expr", "config" to "Prompt / Config", "payload" to "JSON Payload")) { (key, title) ->
                  FilterChip(
                    selected = targetField == key,
                    onClick = { targetField = key },
                    label = { Text(title) },
                  )
                }
              }
            }

            item {
              val currentVal =
                when (targetField) {
                  "endpoint" -> selectedNode.endpointOrExpression
                  "payload" -> selectedNode.payloadTemplate
                  else -> selectedNode.configSummary
                }
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Text("Current Value (${selectedNode.label})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                  Text(currentVal.ifBlank { "<empty>" }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  PrimaryGradientButton(
                    onClick = {
                      isGenerating = true
                      onSuggestField(selectedNode, targetField, currentVal) { res ->
                        isGenerating = false
                        suggestion = res
                        editableValue = res.suggestedValue
                      }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    if (isGenerating) {
                      CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                      Spacer(Modifier.width(8.dp))
                      Text("Generating Suggestion...")
                    } else {
                      Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                      Spacer(Modifier.width(8.dp))
                      Text("Generate Field Suggestion", fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
            }

            suggestion?.let { res ->
              item {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(res.rationale, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                      value = editableValue,
                      onValueChange = { editableValue = it },
                      label = { Text("Edit Before Accepting") },
                      minLines = 2,
                      maxLines = 6,
                      modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                      Button(
                        onClick = {
                          val patched =
                            when (targetField) {
                              "endpoint" -> selectedNode.copy(endpointOrExpression = editableValue.trim())
                              "payload" -> selectedNode.copy(payloadTemplate = editableValue)
                              else -> selectedNode.copy(configSummary = editableValue.trim())
                            }
                          onAcceptIntoWorkflowNode(selectedWf, patched)
                          suggestion = null
                        },
                        modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
                      ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Accept & Save Draft")
                      }
                      OutlinedButton(
                        onClick = { suggestion = null },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) { Text("Reject") }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiModelsProvidersScreen(
  providers: List<AiProviderConnection>,
  probingProviderId: String?,
  onSaveAndTestProvider: (providerId: String, endpointUrl: String, selectedModel: String, rawApiKey: String) -> Unit,
  onDisconnectProvider: (String) -> Unit,
  onBack: () -> Unit,
  activeModelId: String = "",
  onSelectActiveModel: ((String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Models & Providers", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
        ) {
          Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(10.dp))
            Text(
              text = "All third-party API keys are encrypted with Android Keystore AES-256-GCM and verified against live provider endpoints.",
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }

      items(providers, key = { it.providerId }) { item ->
        var endpoint by remember(item.providerId, item.endpointUrl) { mutableStateOf(item.endpointUrl) }
        var selectedModel by remember(item.providerId, item.selectedModel) { mutableStateOf(item.selectedModel) }
        var apiKeyInput by remember(item.providerId) { mutableStateOf("") }
        var confirmClear by remember(item.providerId) { mutableStateOf(false) }
        val isProbing = probingProviderId == item.providerId
        val isErrorState =
          !item.verified &&
            (item.lastStatusNote.contains("error", ignoreCase = true) ||
              item.lastStatusNote.contains("fail", ignoreCase = true) ||
              item.lastStatusNote.contains("invalid", ignoreCase = true))

        LwflowGlassCard(highlightBorder = item.verified, modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = item.displayName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Spacer(Modifier.width(8.dp))
              StatusPill(
                label =
                  when {
                    item.verified -> "Connected"
                    isErrorState -> "Error"
                    else -> "Not Verified"
                  },
                tone =
                  when {
                    item.verified -> PillTone.SUCCESS
                    isErrorState -> PillTone.ERROR
                    else -> PillTone.WARNING
                  },
              )
            }
            if (item.lastStatusNote.isNotBlank() || item.maskedKeyHint.isNotBlank()) {
              Text(
                text = "${item.lastStatusNote}${if (item.maskedKeyHint.isNotBlank()) " • Key ${item.maskedKeyHint}" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isErrorState) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            OutlinedTextField(
              value = selectedModel,
              onValueChange = { selectedModel = it },
              label = { Text("Model Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("provider_model_${item.providerId}"),
            )
            OutlinedTextField(
              value = apiKeyInput,
              onValueChange = { apiKeyInput = it },
              label = { Text(if (item.hasKey) "API Key (${item.maskedKeyHint})" else "API Key") },
              visualTransformation = PasswordVisualTransformation(),
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("provider_key_${item.providerId}"),
            )
            OutlinedTextField(
              value = endpoint,
              onValueChange = { endpoint = it },
              label = { Text("Base URL") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("provider_url_${item.providerId}"),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
              Button(
                onClick = {
                  onSaveAndTestProvider(item.providerId, endpoint.trim(), selectedModel.trim(), apiKeyInput.trim())
                  apiKeyInput = ""
                },
                enabled = probingProviderId == null,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("provider_test_${item.providerId}"),
              ) {
                if (isProbing) {
                  CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                  Spacer(Modifier.width(6.dp))
                  Text("Testing...")
                } else {
                  Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Save & Test")
                }
              }
              if (onSelectActiveModel != null && (item.verified || item.providerId == "gemini") && selectedModel.isNotBlank()) {
                val isCurrentlyActive = activeModelId == selectedModel.trim()
                OutlinedButton(
                  onClick = { onSelectActiveModel(selectedModel.trim()) },
                  enabled = !isCurrentlyActive,
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("provider_use_${item.providerId}"),
                ) {
                  Text(if (isCurrentlyActive) "Active" else "Use Model")
                }
              }
              if (item.hasKey || item.verified) {
                OutlinedButton(
                  onClick = { confirmClear = true },
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("provider_clear_${item.providerId}"),
                ) {
                  Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(4.dp))
                  Text("Clear")
                }
              }
            }
          }
        }

        if (confirmClear) {
          androidx.compose.material3.AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Clear ${item.displayName}?") },
            text = { Text("Workflows or AI nodes using ${item.displayName} will stop working until you re-enter and verify credentials.") },
            confirmButton = {
              TextButton(
                onClick = {
                  confirmClear = false
                  apiKeyInput = ""
                  onDisconnectProvider(item.providerId)
                }
              ) {
                Text("Clear", color = MaterialTheme.colorScheme.error)
              }
            },
            dismissButton = {
              TextButton(onClick = { confirmClear = false }) { Text("Cancel") }
            },
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiUsageAnalyticsScreen(
  stats: AiUsageStats,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("Model Usage & Analytics", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          MetricTile("Total AI Requests", stats.totalRequests.toString(), Icons.Default.Analytics, PillTone.PRIMARY, Modifier.weight(1f))
          MetricTile("Avg Latency", "${stats.averageLatencyMs}ms", Icons.Default.Refresh, PillTone.VIOLET, Modifier.weight(1f))
        }
      }
      item {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
          MetricTile("Succeeded", stats.successfulRequests.toString(), Icons.Default.CheckCircle, PillTone.SUCCESS, Modifier.weight(1f))
          MetricTile("Failed", stats.failedRequests.toString(), Icons.Default.Close, PillTone.ERROR, Modifier.weight(1f))
        }
      }

      if (stats.totalRequests == 0) {
        item {
          EmptyStateCard(
            icon = Icons.Default.Analytics,
            title = "0 AI requests recorded yet",
            message = "Real counts and latency averages appear here as you run AI Chat, Prompt Enhancer, Field Assistant, or AI Workflow Creator.",
          )
        }
      } else {
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("By Feature", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              stats.perFeatureCounts.forEach { (feature, count) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(feature, style = MaterialTheme.typography.bodySmall)
                  StatusPill(label = "$count calls", tone = PillTone.PRIMARY)
                }
              }
            }
          }
        }
        item {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
              Text("By Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              stats.perModelCounts.forEach { (model, count) ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                  Text(model, style = MaterialTheme.typography.bodySmall)
                  StatusPill(label = "$count calls", tone = PillTone.VIOLET)
                }
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiPreferencesScreen(
  preferences: AiPreferencesState,
  onSavePreferences: (AiPreferencesState) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draft by remember(preferences) { mutableStateOf(preferences) }
  val availableModels = listOf("gemini-3.8-flash", "gemini-3.5-flash-lite", "gemini-4-argon")

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Preferences", fontWeight = FontWeight.Bold) },
        navigationIcon = {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Default Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(availableModels) { m ->
                FilterChip(
                  selected = draft.defaultModelId == m,
                  onClick = { draft = draft.copy(defaultModelId = m) },
                  label = { Text(m) },
                )
              }
            }
            Text("Fallback Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              items(availableModels) { m ->
                FilterChip(
                  selected = draft.fallbackModelId == m,
                  onClick = { draft = draft.copy(fallbackModelId = m) },
                  label = { Text(m) },
                )
              }
            }
          }
        }
      }

      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Streaming Output", fontWeight = FontWeight.SemiBold)
                Text("Stream tokens progressively when supported", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.streamingEnabled, onCheckedChange = { draft = draft.copy(streamingEnabled = it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Secret Redaction Before Prompting", fontWeight = FontWeight.SemiBold)
                Text("Strip Bearer tokens & API keys before AI analysis", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.privacyRedactionEnabled, onCheckedChange = { draft = draft.copy(privacyRedactionEnabled = it) })
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Inline Node AI Field Helper", fontWeight = FontWeight.SemiBold)
                Text("Show sparkle suggestion icons in Inspect Node", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = draft.inlineAutoSuggest, onCheckedChange = { draft = draft.copy(inlineAutoSuggest = it) })
            }
          }
        }
      }

      item {
        PrimaryGradientButton(
          onClick = { onSavePreferences(draft) },
          modifier = Modifier.fillMaxWidth().testTag("save_ai_preferences_button"),
        ) {
          Text("Save AI Preferences", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}
