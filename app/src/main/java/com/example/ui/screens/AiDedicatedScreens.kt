package com.example.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.util.Base64
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.ui.window.Popup
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.rememberCoroutineScope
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
import com.example.data.remote.ai.AiAttachmentPayload
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.AiErrorDiagnosis
import com.example.domain.engine.AiWorkflowGenerator
import com.example.domain.engine.EnhancedPromptResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiPreferencesState
import com.example.domain.model.AiUsageStats
import com.example.domain.model.ChatCardType
import com.example.domain.model.ChatOrchestrationTask
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowNode
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.MetricTile
import com.example.ui.components.PillTone
import com.example.ui.components.MentionTriggerInfo
import com.example.ui.components.PluginMentionChipsRow
import com.example.ui.components.PluginMentionData
import com.example.ui.components.PluginMentionParser
import com.example.ui.components.PluginMentionSelectorPopup
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.components.pillTone
import com.example.ui.theme.GlassBorderSubtle
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

enum class AiAiTabMode {
  WORKFLOW_AI,
  WORKSPACE_HUB
}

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
  onSendMessageWithAttachments: ((String, String, List<AiAttachmentPayload>) -> Unit)? = null,
  onOpenMediaStudio: (() -> Unit)? = null,
  onOpenWorkflowCreator: (() -> Unit)? = null,
  onOpenPromptEnhancer: (() -> Unit)? = null,
  onOpenAiAgents: (() -> Unit)? = null,
  onOpenExecutionAssistant: (() -> Unit)? = null,
  onOpenFieldAssistant: (() -> Unit)? = null,
  onOpenUsageAnalytics: (() -> Unit)? = null,
  onOpenAiPreferences: (() -> Unit)? = null,
  onOpenWorkspaceHub: (() -> Unit)? = null,
  onOpenMcpHub: (() -> Unit)? = null,
  isEnhancingPrompt: Boolean = false,
  enhancedPrompt: EnhancedPromptResult? = null,
  onEnhancePrompt: ((String, String) -> Unit)? = null,
  onClearEnhancedPrompt: (() -> Unit)? = null,
  models: List<AiModelConfig> = emptyList(),
  onSelectModel: ((String) -> Unit)? = null,
  onRetryMessage: ((AiConversationMessage) -> Unit)? = null,
  isPrimaryTab: Boolean = false,
  onBack: (() -> Unit)? = null,
  onOpenHistory: (() -> Unit)? = null,
  directKeyHint: String? = null,
  dashboardState: UiState<WorkspaceDashboardSnapshot> = UiState.Loading,
  aiPreferences: AiPreferencesState = AiPreferencesState(),
  aiUsageStats: AiUsageStats = AiUsageStats(),
  chatTasksById: Map<String, ChatOrchestrationTask> = emptyMap(),
  onInstallPlugin: ((taskId: String, pluginId: String) -> Unit)? = null,
  onConnectPluginAccount: ((taskId: String, pluginId: String) -> Unit)? = null,
  onAllowPluginPermissions: ((taskId: String, pluginId: String) -> Unit)? = null,
  onSubmitTaskClarification: ((taskId: String, inputs: Map<String, String>) -> Unit)? = null,
  onApproveTaskProposal: ((taskId: String) -> Unit)? = null,
  onEditTaskWorkflow: ((taskId: String) -> Unit)? = null,
  onResolveTaskApproval: ((taskId: String, approvalId: String, approve: Boolean) -> Unit)? = null,
  onRetryTask: ((taskId: String) -> Unit)? = null,
  onCancelTask: ((taskId: String) -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }
  val context = LocalContext.current
  val coroutineScope = rememberCoroutineScope()
  var selectedAiTabMode by remember { mutableStateOf(AiAiTabMode.WORKFLOW_AI) }
  var input by remember { mutableStateOf("") }
  var showPluginMentionPopup by remember { mutableStateOf(false) }
  var activeMentionQuery by remember { mutableStateOf("") }
  var activeMentionTrigger by remember { mutableStateOf<MentionTriggerInfo?>(null) }
  var selectedPluginMentions by remember { mutableStateOf<List<PluginMentionData>>(emptyList()) }
  val connectedPluginAccounts = remember(dashboardState) {
    (dashboardState as? UiState.Success)?.data?.connections.orEmpty()
  }
  var awaitingEnhanceApply by remember { mutableStateOf(false) }
  var showAttachMenu by remember { mutableStateOf(false) }
  var showLinkDialog by remember { mutableStateOf(false) }
  var linkInput by remember { mutableStateOf("") }
  var showModelMenu by remember { mutableStateOf(false) }
  var showToolsMenu by remember { mutableStateOf(false) }
  var attachedPayloads by remember { mutableStateOf<List<AiAttachmentPayload>>(emptyList()) }
  var composerNotice by remember { mutableStateOf<String?>(null) }
  val listState = rememberLazyListState()

  LaunchedEffect(isEnhancingPrompt, enhancedPrompt) {
    if (awaitingEnhanceApply && !isEnhancingPrompt && enhancedPrompt != null) {
      input = enhancedPrompt.structuredPrompt
      awaitingEnhanceApply = false
      composerNotice = null
      onClearEnhancedPrompt?.invoke()
    } else if (awaitingEnhanceApply && !isEnhancingPrompt) {
      awaitingEnhanceApply = false
    }
  }

  val usableChatModels =
    remember(models) {
      models.filter { it.isUsableForInference && it.isChatCapable }
        .ifEmpty { models.filter { it.isUsableForInference } }
    }
  val selectableModels =
    remember(usableChatModels) {
      usableChatModels
        .filter { it.modelName.isNotBlank() }
        .distinctBy { it.modelName.lowercase() }
    }
  val selectedModelConfig =
    remember(selectableModels, defaultModelId) {
      selectableModels.firstOrNull { it.modelName.equals(defaultModelId, ignoreCase = true) }
        ?: selectableModels.firstOrNull { it.isDefault }
        ?: selectableModels.firstOrNull()
    }
  val effectiveModelId = selectedModelConfig?.modelName.orEmpty()
  val effectiveModelLabel = selectedModelConfig?.effectiveDisplayName ?: "No Model"

  fun loadAttachmentFromUri(uri: Uri, fallbackMime: String) {
    coroutineScope.launch {
      val result =
        withContext(Dispatchers.IO) {
          runCatching {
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
            val detectedMime = context.contentResolver.getType(uri)?.takeIf { it.isNotBlank() } ?: fallbackMime
            if (sizeBytes > 4 * 1024 * 1024) {
              error("File exceeds 4 MB inline limit.")
            }
            val rawBytes =
              context.contentResolver.openInputStream(uri)?.use { stream ->
                val out = java.io.ByteArrayOutputStream()
                val buf = ByteArray(16 * 1024)
                var total = 0
                while (true) {
                  val read = stream.read(buf)
                  if (read <= 0) break
                  total += read
                  if (total > 4 * 1024 * 1024) {
                    error("File exceeds 4 MB inline limit.")
                  }
                  out.write(buf, 0, read)
                }
                out.toByteArray()
              } ?: error("Unable to read selected file.")

            val isTextLike =
              detectedMime.startsWith("text/", ignoreCase = true) ||
                detectedMime.contains("json", ignoreCase = true) ||
                detectedMime.contains("xml", ignoreCase = true) ||
                name.endsWith(".md", ignoreCase = true) ||
                name.endsWith(".csv", ignoreCase = true) ||
                name.endsWith(".txt", ignoreCase = true) ||
                name.endsWith(".json", ignoreCase = true)

            if (isTextLike) {
              AiAttachmentPayload(
                filename = name,
                mimeType = detectedMime,
                textContent = rawBytes.toString(Charsets.UTF_8).take(24_000),
              )
            } else {
              AiAttachmentPayload(
                filename = name,
                mimeType = detectedMime,
                dataBase64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP),
              )
            }
          }
        }
      result.fold(
        onSuccess = { payload ->
          attachedPayloads = (attachedPayloads.filterNot { it.filename == payload.filename } + payload).take(4)
          composerNotice = null
        },
        onFailure = { err ->
          composerNotice = err.localizedMessage ?: "Failed to attach file."
        },
      )
    }
  }

  val cameraPreviewLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
      if (bitmap != null) {
        coroutineScope.launch {
          val result =
            withContext(Dispatchers.IO) {
              runCatching {
                val stream = java.io.ByteArrayOutputStream()
                bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, stream)
                val bytes = stream.toByteArray()
                val base64Str = Base64.encodeToString(bytes, Base64.NO_WRAP)
                AiAttachmentPayload(
                  filename = "camera_${System.currentTimeMillis()}.jpg",
                  mimeType = "image/jpeg",
                  dataBase64 = base64Str,
                )
              }
            }
          result.fold(
            onSuccess = { payload ->
              attachedPayloads = (attachedPayloads.filterNot { it.filename == payload.filename } + payload).take(4)
              composerNotice = null
            },
            onFailure = { err ->
              composerNotice = err.localizedMessage ?: "Failed to capture photo."
            },
          )
        }
      }
    }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        try {
          cameraPreviewLauncher.launch(null)
        } catch (e: Exception) {
          composerNotice = "Camera capture unavailable: ${e.localizedMessage}"
        }
      } else {
        composerNotice = "Camera permission is required to capture photos."
      }
    }

  fun launchCamera() {
    val permission = android.Manifest.permission.CAMERA
    if (androidx.core.content.ContextCompat.checkSelfPermission(context, permission) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
      try {
        cameraPreviewLauncher.launch(null)
      } catch (e: Exception) {
        composerNotice = "Camera capture unavailable: ${e.localizedMessage}"
      }
    } else {
      cameraPermissionLauncher.launch(permission)
    }
  }

  val imagePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) loadAttachmentFromUri(uri, "image/jpeg")
    }

  val videoPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) loadAttachmentFromUri(uri, "video/mp4")
    }

  val docPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) loadAttachmentFromUri(uri, "application/pdf")
    }

  val filePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) loadAttachmentFromUri(uri, "application/octet-stream")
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
        title = {
          if (isPrimaryTab) {
            Row(
              modifier = Modifier.padding(end = 8.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Surface(
                onClick = { selectedAiTabMode = AiAiTabMode.WORKFLOW_AI },
                shape = RoundedCornerShape(20.dp),
                color = if (selectedAiTabMode == AiAiTabMode.WORKFLOW_AI) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                contentColor = if (selectedAiTabMode == AiAiTabMode.WORKFLOW_AI) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("ai_tab_ai_chat_button"),
              ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                  Text("AI Chat", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }

              Surface(
                onClick = { onOpenWorkflowCreator?.invoke() },
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.defaultMinSize(minHeight = 36.dp).testTag("ai_tab_workflow_ai_button"),
              ) {
                Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
                  Text("Workflow AI", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
              }
            }
          } else {
            Text("AI Chat", fontWeight = FontWeight.Bold)
          }
        },
        navigationIcon = {
          if (onBack != null && (!isPrimaryTab || selectedAiTabMode == AiAiTabMode.WORKFLOW_AI)) {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          }
        },
        actions = {
          if (!isPrimaryTab || selectedAiTabMode == AiAiTabMode.WORKFLOW_AI) {
            if (onOpenHistory != null) {
              IconButton(
                onClick = onOpenHistory,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_history_button"),
              ) {
                Icon(Icons.Default.History, contentDescription = "AI Chat History")
              }
            }
            IconButton(
              onClick = onClearChat,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_clear_button"),
            ) {
              Icon(Icons.Default.DeleteSweep, contentDescription = "Clear AI Chat")
            }
          } else {
            if (onOpenAiPreferences != null) {
              IconButton(
                onClick = onOpenAiPreferences,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_hub_settings_button"),
              ) {
                Icon(Icons.Default.Settings, contentDescription = "AI Preferences")
              }
            }
          }
        },
      )
    },
  ) { innerPadding ->
    val isDark = isDarkSurfaceTheme()
    if (isPrimaryTab && selectedAiTabMode == AiAiTabMode.WORKSPACE_HUB) {
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        AiWorkspaceHubScreen(
          dashboardState = dashboardState,
          aiModels = models,
          aiPreferences = aiPreferences,
          aiUsageStats = aiUsageStats,
          onOpenWorkflowCreator = onOpenWorkflowCreator ?: {},
          onOpenAiChat = { selectedAiTabMode = AiAiTabMode.WORKFLOW_AI },
          onOpenPromptEnhancer = onOpenPromptEnhancer ?: {},
          onOpenAiAgents = onOpenAiAgents ?: {},
          onOpenExecutionAssistant = onOpenExecutionAssistant ?: {},
          onOpenFieldAssistant = onOpenFieldAssistant ?: {},
          onOpenModels = onOpenModels,
          onOpenMcpHub = onOpenMcpHub ?: {},
          onOpenUsageAnalytics = onOpenUsageAnalytics ?: {},
          onOpenAiPreferences = onOpenAiPreferences ?: {},
          onBack = null,
          modifier = Modifier.fillMaxSize(),
        )
      }
    } else {
      val imeVisible = WindowInsets.isImeVisible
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
            text =
              when {
                effectiveModelId.isNotBlank() ->
                  "Active model: ${effectiveModelLabel} (${effectiveModelId}). Ask about workflows, nodes, or debugging."
                !directKeyHint.isNullOrBlank() ->
                  "API key (${directKeyHint}) ready — tap No Model or menu > AI Models to select a verified model."
                else ->
                  "Started a fresh AI Chat thread. Ask about workflow logic, nodes, or debugging."
              },
            style = MaterialTheme.typography.bodySmall,
            color =
              if (isDark) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      LazyColumn(
        state = listState,
        modifier = Modifier.weight(1f).fillMaxWidth().testTag("ai_chat_messages_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (messages.isEmpty()) {
          item(key = "ai_chat_welcome_hero") {
            Column(
              modifier = Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 16.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.size(64.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = if (isDark) NeonCyan else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp),
                  )
                }
              }
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = "How can I help you today?",
                  style = MaterialTheme.typography.headlineSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "Ask anything, @mention a plugin, or pick a quick starter below.",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              val quickPrompts =
                listOf(
                  "Build a workflow" to "Create a workflow that summarizes daily emails and posts to Slack",
                  "Debug an API" to "Help me debug a failing HTTP webhook node with 401 Unauthorized",
                  "Automate Slack" to "Send a formatted status update to @Slack every morning at 9 AM",
                  "Explain a node" to "Explain how retry policies and error branches work in LWflow",
                )
              Column(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                quickPrompts.forEach { (title, promptText) ->
                  Surface(
                    onClick = { input = promptText },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                          promptText,
                          style = MaterialTheme.typography.bodySmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                          maxLines = 1,
                        )
                      }
                      Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }
                }
              }
            }
          }
        }
        items(messages, key = { it.id }) { msg ->
          val cardTask =
            if (!msg.isUser && msg.taskId != null) {
              chatTasksById[msg.taskId] ?: ChatOrchestrationTask.fromJsonStringOrNull(msg.taskSnapshotJson)
            } else {
              null
            }
          Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = if (msg.isUser) Alignment.CenterEnd else Alignment.CenterStart,
          ) {
            Column(
              modifier = Modifier.widthIn(max = 520.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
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
                modifier = Modifier.fillMaxWidth(),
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
                    if (msg.attachments.isNotEmpty()) {
                      Text(
                        text = "Attached: ${msg.attachments.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color =
                          if (msg.isUser) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                          else NeonCyan,
                      )
                    }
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
                          text = "Generating (${effectiveModelId.ifBlank { "AI" }})...",
                          style = MaterialTheme.typography.labelSmall,
                          color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                      }
                    } else if (
                      cardTask == null &&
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
              if (cardTask != null && cardTask.cardType != ChatCardType.NONE) {
                AiChatTaskCard(
                  task = cardTask,
                  isBusy = isSending,
                  onInstallPlugin = { taskId, pluginId -> onInstallPlugin?.invoke(taskId, pluginId) },
                  onConnectAccount = { taskId, pluginId -> onConnectPluginAccount?.invoke(taskId, pluginId) },
                  onAllowPermissions = { taskId, pluginId -> onAllowPluginPermissions?.invoke(taskId, pluginId) },
                  onSubmitClarification = { taskId, inputs -> onSubmitTaskClarification?.invoke(taskId, inputs) },
                  onApproveProposal = { taskId -> onApproveTaskProposal?.invoke(taskId) },
                  onEditProposalWorkflow = { taskId -> onEditTaskWorkflow?.invoke(taskId) },
                  onResolveApprovalGate = { taskId, approvalId, approve ->
                    onResolveTaskApproval?.invoke(taskId, approvalId, approve)
                  },
                  onRetryTask = { taskId -> onRetryTask?.invoke(taskId) },
                  onCancelTask = { taskId -> onCancelTask?.invoke(taskId) },
                  onOpenWorkflowEditor = { taskId -> onEditTaskWorkflow?.invoke(taskId) },
                )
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
                  text = "Thinking (${effectiveModelId.ifBlank { "AI" }})...",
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

      Row(
        modifier = Modifier.fillMaxWidth().padding(
          start = 12.dp,
          end = 12.dp,
          top = 4.dp,
          bottom = if (isPrimaryTab && !imeVisible) 84.dp else 8.dp,
        ),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        Surface(
          modifier = Modifier.width(48.dp).testTag("ai_chat_vertical_attachments"),
          shape = RoundedCornerShape(24.dp),
          color = composerSurface,
          border = BorderStroke(1.dp, composerBorder),
          tonalElevation = 4.dp,
        ) {
          Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
          ) {
            IconButton(onClick = { imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.size(40.dp).testTag("attach_photo_vertical")) {
              Icon(Icons.Default.Image, contentDescription = "Photo", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { videoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }, modifier = Modifier.size(40.dp).testTag("attach_video_vertical")) {
              Icon(Icons.Default.Movie, contentDescription = "Video", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { docPickerLauncher.launch(arrayOf("application/json", "text/*", "application/pdf")) }, modifier = Modifier.size(40.dp).testTag("attach_documents_vertical")) {
              Icon(Icons.Default.Description, contentDescription = "Files", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { filePickerLauncher.launch(arrayOf("*/*")) }, modifier = Modifier.size(40.dp).testTag("attach_folder_vertical")) {
              Icon(Icons.Default.FolderOpen, contentDescription = "Folder", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { showLinkDialog = true }, modifier = Modifier.size(40.dp).testTag("attach_link_vertical")) {
              Icon(Icons.Default.Link, contentDescription = "Link", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { showAttachMenu = true }, modifier = Modifier.size(40.dp).testTag("attach_more_vertical")) {
              Icon(Icons.Default.MoreVert, contentDescription = "More attachment options", tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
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
          if (attachedPayloads.isNotEmpty()) {
            LazyRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
              items(attachedPayloads, key = { it.filename }) { attachment ->
                InputChip(
                  selected = true,
                  onClick = { attachedPayloads = attachedPayloads.filterNot { it.filename == attachment.filename } },
                  label = { Text(attachment.filename, maxLines = 1) },
                  trailingIcon = {
                    Icon(
                      Icons.Default.Close,
                      contentDescription = "Remove ${attachment.filename}",
                      modifier = Modifier.size(14.dp),
                    )
                  },
                )
              }
            }
          }
          if (selectedPluginMentions.isNotEmpty()) {
            PluginMentionChipsRow(
              mentions = selectedPluginMentions,
              onRemoveMention = { mention ->
                selectedPluginMentions = selectedPluginMentions.filterNot { it.uniqueKey == mention.uniqueKey }
                val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
                input = input.replace(token, "").replace(Regex("\\s{2,}"), " ").trimStart()
              },
            )
          }
          OutlinedTextField(
            value = input,
            onValueChange = { newValue ->
              input = newValue
              val detectedTrigger = PluginMentionParser.detectTrigger(newValue, newValue.length)
              // A selected plugin token remains in the prompt as the canonical reference.
              // Do not reopen the picker when the user continues typing after that token.
              val isAlreadySelectedMention = detectedTrigger != null && selectedPluginMentions.any { mention ->
                val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
                val tokenEnd = detectedTrigger.atIndex + token.length
                newValue.startsWith(token, detectedTrigger.atIndex) &&
                  tokenEnd <= newValue.length &&
                  (tokenEnd == newValue.length || newValue[tokenEnd].isWhitespace())
              }
              val trigger = detectedTrigger.takeUnless { isAlreadySelectedMention }
              activeMentionTrigger = trigger
              activeMentionQuery = trigger?.query.orEmpty()
              showPluginMentionPopup = trigger != null
            },
            placeholder = { Text("Ask anything or use your connected plugins...") },
            minLines = 1,
            maxLines = 4,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().testTag("ai_chat_input"),
          )
          if (showPluginMentionPopup && activeMentionTrigger != null) {
            PluginMentionSelectorPopup(
              onDismiss = {
                showPluginMentionPopup = false
                activeMentionTrigger = null
              },
              onSelectPlugin = { mention ->
                val trigger = activeMentionTrigger
                if (trigger != null) {
                  val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
                  input = PluginMentionParser.applyMentionReplacement(input, trigger, token).first
                  selectedPluginMentions = selectedPluginMentions.filterNot { it.uniqueKey == mention.uniqueKey } + mention
                }
                showPluginMentionPopup = false
                activeMentionTrigger = null
              },
              installedPluginIds = connectedPluginAccounts.map { it.providerKey }.toSet(),
              connectedAccounts = connectedPluginAccounts,
              initialQuery = activeMentionQuery,
              modifier = Modifier.testTag("ai_chat_plugin_mention_popup"),
            )
          }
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
                if (showAttachMenu) {
                  Popup(
                    alignment = Alignment.TopStart,
                    onDismissRequest = { showAttachMenu = false },
                  ) {
                    Surface(
                      modifier = Modifier.padding(bottom = 8.dp),
                      shape = RoundedCornerShape(16.dp),
                      color = if (isDark) GlassPanelTranslucentDark else MaterialTheme.colorScheme.surfaceVariant,
                      border = BorderStroke(1.dp, if (isDark) GlassBorderSubtle else MaterialTheme.colorScheme.outlineVariant),
                      shadowElevation = 8.dp,
                    ) {
                      Column(
                        modifier = Modifier.padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                      ) {
                        IconButton(
                          onClick = {
                            showAttachMenu = false
                            launchCamera()
                          },
                          modifier = Modifier.size(44.dp).testTag("attach_camera_button"),
                        ) {
                          Icon(Icons.Default.CameraAlt, contentDescription = "Camera", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                          onClick = {
                            showAttachMenu = false
                            imagePickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                          },
                          modifier = Modifier.size(44.dp).testTag("attach_images_button"),
                        ) {
                          Icon(Icons.Default.Image, contentDescription = "Images", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                          onClick = {
                            showAttachMenu = false
                            docPickerLauncher.launch(arrayOf("application/json", "text/*", "application/pdf"))
                          },
                          modifier = Modifier.size(44.dp).testTag("attach_documents_button"),
                        ) {
                          Icon(Icons.Default.Description, contentDescription = "Documents", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(
                          onClick = {
                            showAttachMenu = false
                            filePickerLauncher.launch(arrayOf("*/*"))
                          },
                          modifier = Modifier.size(44.dp).testTag("attach_files_button"),
                        ) {
                          Icon(Icons.Default.FolderOpen, contentDescription = "Files", tint = MaterialTheme.colorScheme.primary)
                        }
                      }
                    }
                  }
                }
              }
              IconButton(
                onClick = {
                  val raw = input.trim()
                  if (raw.isEmpty()) {
                    composerNotice = "Enter a task description first to enhance it."
                  } else if (onEnhancePrompt != null) {
                    composerNotice = null
                    awaitingEnhanceApply = true
                    onEnhancePrompt(raw, effectiveModelId)
                  } else if (onOpenPromptEnhancer != null) {
                    onOpenPromptEnhancer()
                  } else {
                    composerNotice = "Connect a verified AI model in AI Models to enhance prompts."
                  }
                },
                enabled = !isEnhancingPrompt,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_enhance_button"),
              ) {
                if (isEnhancingPrompt) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = "Enhance prompt",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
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
                    if (onSelectModel != null && selectableModels.isNotEmpty()) showModelMenu = true else onOpenModels()
                  },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_chat_model_selector"),
                ) {
                  Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = effectiveModelLabel,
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
                    selectableModels.forEach { config ->
                      val isSelected = config.modelName.equals(effectiveModelId, ignoreCase = true)
                      val subtitle =
                        if (config.effectiveDisplayName.equals(config.modelName, ignoreCase = true)) {
                          config.modelName
                        } else {
                          "${config.effectiveDisplayName}\n${config.modelName}"
                        }
                      DropdownMenuItem(
                        text = { Text(subtitle, maxLines = 2, overflow = TextOverflow.Ellipsis) },
                        trailingIcon = {
                          if (isSelected) {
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
                          onSelectModel(config.modelName)
                        },
                      )
                    }
                    DropdownMenuItem(
                      text = { Text("Configure AI Models...") },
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
                val payloads = attachedPayloads
                if (text.isNotEmpty() || payloads.isNotEmpty()) {
                  input = ""
                  selectedPluginMentions = emptyList()
                  attachedPayloads = emptyList()
                  composerNotice = null
                  if (onSendMessageWithAttachments != null) {
                    onSendMessageWithAttachments(text, effectiveModelId, payloads)
                  } else {
                    val fallbackText =
                      if (payloads.isEmpty()) text
                      else "${text.ifBlank { "Analyze attached files" }}\n[Attached: ${payloads.joinToString(", ") { it.filename }}]"
                    onSendMessage(fallbackText, effectiveModelId)
                  }
                }
              },
              enabled = (input.isNotBlank() || attachedPayloads.isNotEmpty()) && !isSending,
              contentPadding = PaddingValues(horizontal = 14.dp),
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_send_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
            }
          }
        }
      }
      if (showLinkDialog) {
        AlertDialog(
          onDismissRequest = { showLinkDialog = false },
          title = { Text("Attach a link") },
          text = {
            OutlinedTextField(
              value = linkInput,
              onValueChange = { linkInput = it },
              singleLine = true,
              placeholder = { Text("https://example.com") },
              modifier = Modifier.fillMaxWidth().testTag("ai_chat_link_input"),
            )
          },
          confirmButton = {
            TextButton(onClick = {
              val candidate = linkInput.trim()
              val parsed = runCatching { Uri.parse(candidate) }.getOrNull()
              if (parsed != null && parsed.scheme in listOf("http", "https") && !parsed.host.isNullOrBlank()) {
                attachedPayloads = (attachedPayloads.filterNot { it.filename == "link.txt" } +
                  AiAttachmentPayload(filename = "link.txt", mimeType = "text/uri-list", textContent = candidate)).take(4)
                composerNotice = null
                showLinkDialog = false
                linkInput = ""
              } else {
                composerNotice = "Enter a valid http or https link."
              }
            }) { Text("Attach") }
          },
          dismissButton = { TextButton(onClick = { showLinkDialog = false }) { Text("Cancel") } },
        )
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
fun AiUsageAnalyticsScreen(
  stats: AiUsageStats,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  val successRate =
    if (stats.totalRequests <= 0) "—"
    else "${(stats.successfulRequests * 100) / stats.totalRequests}%"

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = { Text("AI Usage & Analytics", fontWeight = FontWeight.Bold) },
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricTile(
            label = "Total AI Calls",
            value = stats.totalRequests.toString(),
            icon = Icons.Default.Analytics,
            tone = PillTone.VIOLET,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Success Rate",
            value = successRate,
            icon = Icons.Default.CheckCircle,
            tone = PillTone.SUCCESS,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          MetricTile(
            label = "Failed Calls",
            value = stats.failedRequests.toString(),
            icon = Icons.Default.Close,
            tone = PillTone.ERROR,
            modifier = Modifier.weight(1f),
          )
          MetricTile(
            label = "Avg Latency",
            value = if (stats.averageLatencyMs > 0L) "${stats.averageLatencyMs}ms" else "—",
            icon = Icons.Default.Refresh,
            tone = PillTone.PRIMARY,
            modifier = Modifier.weight(1f),
          )
        }
      }

      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Usage by Feature", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (stats.perFeatureCounts.isEmpty()) {
              Text(
                text = "Run AI Chat, Workflow Creator, or Error Diagnosis to track feature usage here.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              stats.perFeatureCounts.entries.sortedByDescending { it.value }.forEach { (feat, count) ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(feat, style = MaterialTheme.typography.bodyMedium)
                  StatusPill(label = "$count calls", tone = PillTone.PRIMARY)
                }
              }
            }
          }
        }
      }

      item {
        LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Usage by Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            if (stats.perModelCounts.isEmpty()) {
              Text(
                text = "No model execution counts recorded yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              stats.perModelCounts.entries.sortedByDescending { it.value }.forEach { (model, count) ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(model, style = MaterialTheme.typography.bodyMedium)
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
  models: List<AiModelConfig> = emptyList(),
  onSavePreferences: (AiPreferencesState) -> Unit,
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)
  var draft by remember(preferences) { mutableStateOf(preferences) }
  val availableModels =
    remember(models) {
      models.filter { it.isUsableForInference && it.isChatCapable }
        .ifEmpty { models.filter { it.isUsableForInference } }
        .filter { it.modelName.isNotBlank() }
        .distinctBy { it.modelName.lowercase() }
    }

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
            if (availableModels.isEmpty()) {
              Text(
                text = "No verified AI models connected yet. Open AI Models to connect your API key and select a model.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            } else {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableModels, key = { "def_${it.id}" }) { m ->
                  FilterChip(
                    selected = draft.defaultModelId == m.modelName,
                    onClick = { draft = draft.copy(defaultModelId = m.modelName) },
                    label = { Text("${m.effectiveDisplayName} (${m.modelName})") },
                  )
                }
              }
              Text("Fallback Model", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableModels, key = { "fb_${it.id}" }) { m ->
                  FilterChip(
                    selected = draft.fallbackModelId == m.modelName,
                    onClick = { draft = draft.copy(fallbackModelId = m.modelName) },
                    label = { Text("${m.effectiveDisplayName} (${m.modelName})") },
                  )
                }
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
