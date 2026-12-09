package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.VideoFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.domain.engine.AiConversationMessage
import com.example.domain.engine.EnhancedPromptResult
import com.example.domain.engine.GeneratedWorkflowProposal
import com.example.domain.model.AiModelConfig
import com.example.domain.model.ConnectedAccount
import com.example.domain.model.UiState
import com.example.domain.model.WorkflowDocument
import com.example.domain.model.WorkflowStatus
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.window.Popup
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.MentionTriggerInfo
import com.example.ui.components.PillTone
import com.example.ui.components.PluginMentionChipsRow
import com.example.ui.components.PluginMentionData
import com.example.ui.components.PluginMentionParser
import com.example.ui.components.PluginMentionSelectorPopup
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.viewmodel.WorkspaceDashboardSnapshot

private const val MAX_ATTACHMENT_BYTES = 15L * 1024L * 1024L

private data class ValidatedAttachment(
  val label: String,
  val rejectedReason: String? = null,
)

private fun validateAndResolveAttachment(context: android.content.Context, uri: Uri): ValidatedAttachment {
  var resolvedName: String? = null
  var resolvedSize = -1L
  try {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
      if (cursor.moveToFirst()) {
        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (nameIdx >= 0) resolvedName = cursor.getString(nameIdx)
        if (sizeIdx >= 0) resolvedSize = cursor.getLong(sizeIdx)
      }
    }
  } catch (_: Exception) {
    // Ignore resolver lookup errors and fallback to lastPathSegment
  }
  val label = resolvedName?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: "attachment"
  if (resolvedSize > MAX_ATTACHMENT_BYTES) {
    return ValidatedAttachment(label, "'$label' exceeds the 15 MB limit.")
  }
  val mime = context.contentResolver.getType(uri).orEmpty().lowercase()
  if (mime.contains("x-msdownload") || label.endsWith(".exe", ignoreCase = true) || label.endsWith(".apk", ignoreCase = true)) {
    return ValidatedAttachment(label, "Executable file '$label' is not allowed as a workflow prompt attachment.")
  }
  return ValidatedAttachment(label)
}

private val starterPrompts = listOf(
  "Whenever a new email arrives, summarize it using AI and send the summary to Telegram.",
  "Monitor Bitcoin price every hour; if it drops >2%, alert Slack.",
  "Listen for incoming webhook payments, validate customer email, and store in database.",
  "Daily at 9 AM, generate a weekly progress report from open tickets.",
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AiWorkflowCreatorScreen(
  dashboardState: UiState<WorkspaceDashboardSnapshot>,
  aiConversation: List<AiConversationMessage>,
  enhancedPrompt: EnhancedPromptResult?,
  isGeneratingWorkflow: Boolean,
  isEnhancingPrompt: Boolean,
  initialDraftPrompt: String = "",
  onConsumeInitialDraft: () -> Unit = {},
  onBack: (() -> Unit)? = null,
  onOpenAiAgents: (() -> Unit)? = null,
  aiModels: List<AiModelConfig> = emptyList(),
  onOpenModels: () -> Unit = {},
  onEnhancePrompt: (String, String) -> Unit,
  onClearEnhancedPrompt: () -> Unit,
  onSubmitPrompt: (prompt: String, model: String, attachments: List<String>) -> Unit,
  onSaveProposal: (proposal: GeneratedWorkflowProposal, workspaceId: String, activate: Boolean) -> Unit,
  onOpenWorkflowInEditor: (WorkflowDocument) -> Unit,
  onOpenAppIntegrationHub: () -> Unit,
  onOpenHistory: (() -> Unit)? = null,
  onNewConversation: (() -> Unit)? = null,
  installedPluginIds: Set<String> = emptySet(),
  isPrimaryTab: Boolean = false,
  onSelectAiChat: (() -> Unit)? = null,
  onOpenWorkspaceHub: (() -> Unit)? = null,
  onOpenWorkflowBuilder: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  if (onBack != null) {
    BackHandler(onBack = onBack)
  }

  var promptDraft by remember { mutableStateOf(TextFieldValue("")) }
  val effectiveConnections = remember(dashboardState) {
    (dashboardState as? UiState.Success)?.data?.connections.orEmpty()
  }
  val effectiveInstalledPluginIds =
    remember(installedPluginIds, effectiveConnections) {
      installedPluginIds +
        effectiveConnections.mapNotNull {
          it.integrationId.ifBlank { it.providerKey }.takeIf { id -> id.isNotBlank() }
        }
    }
  var selectedMentions by remember { mutableStateOf<List<PluginMentionData>>(emptyList()) }
  var showMentionPopup by remember { mutableStateOf(false) }
  var activeMentionQuery by remember { mutableStateOf("") }
  var activeMentionTrigger by remember { mutableStateOf<MentionTriggerInfo?>(null) }
  var originalBeforeEnhance by remember { mutableStateOf<String?>(null) }
  var editableEnhancedText by remember(enhancedPrompt) {
    mutableStateOf(enhancedPrompt?.structuredPrompt.orEmpty())
  }
  val chatCapableModels =
    remember(aiModels) {
      aiModels.filter { it.isUsableForInference && it.isChatCapable }
        .distinctBy { it.modelName.lowercase() }
    }
  val defaultOrFirst =
    remember(chatCapableModels) {
      chatCapableModels.firstOrNull { it.isDefault } ?: chatCapableModels.firstOrNull()
    }
  var selectedModel by remember(chatCapableModels) {
    mutableStateOf(defaultOrFirst?.modelName.orEmpty())
  }
  var selectedTrigger by remember { mutableStateOf<String?>(null) }
  var selectedAction by remember { mutableStateOf<String?>(null) }
  var showTriggerMenu by remember { mutableStateOf(false) }
  var showActionMenu by remember { mutableStateOf(false) }
  var showMoreMenu by remember { mutableStateOf(false) }
  var showAllExamplesSheet by remember { mutableStateOf(false) }
  var isVoiceListening by remember { mutableStateOf(false) }
  var voiceStatusNote by remember { mutableStateOf<String?>(null) }
  var showAttachmentMenu by remember { mutableStateOf(false) }
  val attachedFiles = remember { mutableStateListOf<String>() }

  LaunchedEffect(initialDraftPrompt) {
    if (initialDraftPrompt.isNotBlank()) {
      promptDraft = TextFieldValue(initialDraftPrompt, TextRange(initialDraftPrompt.length))
      onConsumeInitialDraft()
    }
  }

  val context = LocalContext.current
  val listState = rememberLazyListState()

  val distinctConversation = remember(aiConversation) { aiConversation.distinctBy { it.id } }
  val creatorItemCount =
    (if (distinctConversation.size <= 1) 1 else 0) +
      distinctConversation.size +
      (if (isGeneratingWorkflow) 1 else 0)

  LaunchedEffect(creatorItemCount, distinctConversation.lastOrNull()?.text?.length) {
    if (creatorItemCount > 0) {
      listState.animateScrollToItem((creatorItemCount - 1).coerceAtLeast(0))
    }
  }

  val mediaPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
      uris.forEach { uri ->
        val res = validateAndResolveAttachment(context, uri)
        if (res.rejectedReason != null) {
          voiceStatusNote = res.rejectedReason
        } else if (!attachedFiles.contains(res.label)) {
          attachedFiles.add(res.label)
        }
      }
      showAttachmentMenu = false
    }

  val documentPickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
      uris.forEach { uri ->
        val res = validateAndResolveAttachment(context, uri)
        if (res.rejectedReason != null) {
          voiceStatusNote = res.rejectedReason
        } else if (!attachedFiles.contains(res.label)) {
          attachedFiles.add(res.label)
        }
      }
      showAttachmentMenu = false
    }

  val cameraPreviewLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
      if (bitmap != null) {
        attachedFiles.add("camera_${System.currentTimeMillis() % 10000}.png")
      }
      showAttachmentMenu = false
    }

  val cameraPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        cameraPreviewLauncher.launch(null)
      } else {
        voiceStatusNote = "Camera permission is required to capture a photo attachment."
      }
    }

  val speechLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
      isVoiceListening = false
      if (res.resultCode == Activity.RESULT_OK) {
        val spoken =
          res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()
        if (!spoken.isNullOrBlank()) {
          val merged =
            if (promptDraft.text.isBlank()) spoken else "${promptDraft.text.trimEnd()} $spoken"
          promptDraft = TextFieldValue(merged, TextRange(merged.length))
          voiceStatusNote = null
        }
      }
    }

  fun launchSpeechInput() {
    val intent =
      Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak your workflow automation request")
      }
    try {
      isVoiceListening = true
      voiceStatusNote = "Listening for voice workflow prompt..."
      speechLauncher.launch(intent)
    } catch (_: Exception) {
      isVoiceListening = false
      voiceStatusNote = "Speech recognition service is unavailable on this device."
    }
  }

  val micPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      if (granted) {
        launchSpeechInput()
      } else {
        voiceStatusNote = "Microphone permission is required for voice dictation."
      }
    }

  val isDark = isDarkSurfaceTheme()
  val matchedSelectedModel =
    remember(chatCapableModels, selectedModel) {
      chatCapableModels.firstOrNull { it.modelName.equals(selectedModel, ignoreCase = true) }
    }
  val selectedModelDisplay =
    matchedSelectedModel?.effectiveDisplayName ?: selectedModel.ifBlank { "Auto Model" }

  fun buildCombinedPrompt(): String =
    buildString {
      if (!selectedTrigger.isNullOrBlank()) {
        append("Trigger: $selectedTrigger. ")
      }
      if (!selectedAction.isNullOrBlank()) {
        append("Action: $selectedAction. ")
      }
      append(promptDraft.text.trim())
    }.trim()

  fun updatePromptTextField(newValue: TextFieldValue) {
    promptDraft = newValue
    val cursor = newValue.selection.end.coerceIn(0, newValue.text.length)
    val detected = PluginMentionParser.detectTrigger(newValue.text, cursor)
    val isAlreadySelectedMention =
      detected != null &&
        selectedMentions.any { mention ->
          val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
          val tokenEnd = detected.atIndex + token.length
          newValue.text.startsWith(token, detected.atIndex) &&
            tokenEnd <= newValue.text.length &&
            (tokenEnd == newValue.text.length || newValue.text[tokenEnd].isWhitespace())
        }
    val trigger = detected.takeUnless { isAlreadySelectedMention }
    activeMentionTrigger = trigger
    activeMentionQuery = trigger?.query.orEmpty()
    showMentionPopup = trigger != null
  }

  fun applyExampleToComposer(example: WorkflowExampleTemplate) {
    promptDraft = TextFieldValue(example.prompt, TextRange(example.prompt.length))
    selectedTrigger = example.triggerHint
    selectedAction = example.actionHint
    showMentionPopup = false
    activeMentionTrigger = null
    voiceStatusNote = null
  }

  Box(modifier = modifier.fillMaxSize()) {
    AiChatCosmicBackdrop(isDark = isDark)

    Column(modifier = Modifier.fillMaxSize()) {
      WorkflowAiModernTopHeader(
        isDark = isDark,
        showBack = !isPrimaryTab && onBack != null,
        onBack = onBack,
        onOpenHistory = onOpenHistory,
        onNewWorkflow = {
          promptDraft = TextFieldValue("")
          selectedTrigger = null
          selectedAction = null
          selectedMentions = emptyList()
          attachedFiles.clear()
          showMentionPopup = false
          activeMentionTrigger = null
          voiceStatusNote = null
          onClearEnhancedPrompt()
          onNewConversation?.invoke()
        },
        showMoreMenu = showMoreMenu,
        onToggleMoreMenu = { showMoreMenu = it },
        onOpenWorkflowBuilder = onOpenWorkflowBuilder,
        onOpenModels = onOpenModels,
        onOpenAiAgents = onOpenAiAgents,
        onOpenIntegrations = onOpenAppIntegrationHub,
        onOpenWorkspaceHub = onOpenWorkspaceHub,
        onOpenAttachments = { showAttachmentMenu = !showAttachmentMenu },
        selectedModelLabel = selectedModelDisplay,
      )

      if (onSelectAiChat != null || isPrimaryTab) {
        WorkflowAiModePillSwitcher(
          isDark = isDark,
          onSelectAiChat = { onSelectAiChat?.invoke() ?: onBack?.invoke() },
        )
      }

      when (dashboardState) {
        is UiState.Loading -> {
          Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
          }
        }
        is UiState.Error -> {
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp),
            contentAlignment = Alignment.Center,
          ) {
            ErrorStateCard(message = dashboardState.message)
          }
        }
        is UiState.Success -> {
          val snapshot = dashboardState.data
          val activeWs = snapshot.activeWorkspace
          val imeVisible = WindowInsets.isImeVisible

          Column(
            modifier =
              Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding(),
          ) {
            if (distinctConversation.size <= 1 && !isGeneratingWorkflow) {
              Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
              ) {
                WorkflowAiHeroSection(
                  isDark = isDark,
                  onAutomateTasksClick = {
                    val starter = "Automate a recurring task when a new event arrives and transform the payload."
                    promptDraft = TextFieldValue(starter, TextRange(starter.length))
                  },
                  onConnectAppsClick = onOpenAppIntegrationHub,
                  onSmartSchedulesClick = {
                    selectedTrigger = "Schedule (Daily 9 AM)"
                    if (promptDraft.text.isBlank()) {
                      val starter = "Every day at 9:00 AM, generate a summary report and share it with my team."
                      promptDraft = TextFieldValue(starter, TextRange(starter.length))
                    }
                  },
                  onNotificationsClick = {
                    selectedAction = "Send Push Notification"
                    if (promptDraft.text.isBlank()) {
                      val starter = "Send me an instant notification when an important update or alert arrives."
                      promptDraft = TextFieldValue(starter, TextRange(starter.length))
                    }
                  },
                  onSelectExample = ::applyExampleToComposer,
                  onSeeAllExamples = { showAllExamplesSheet = true },
                )
              }
            } else {
              LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("ai_workflow_messages_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                items(distinctConversation, key = { it.id }) { msg ->
                  if (msg.isUser) {
                    UserMessageRow(msg = msg)
                  } else {
                    AiMessageRow(
                      msg = msg,
                      connections = snapshot.connections,
                      onSaveDraft = { prop -> onSaveProposal(prop, activeWs.workspaceId, false) },
                      onApproveAndActivate = { prop -> onSaveProposal(prop, activeWs.workspaceId, true) },
                      onOpenEditor = { prop ->
                        val doc =
                          WorkflowDocument(
                            workflowId = prop.proposalId,
                            workspaceId = activeWs.workspaceId,
                            name = prop.title,
                            description = prop.description,
                            status = WorkflowStatus.DRAFT.wireValue,
                            version = 1,
                            nodes = prop.nodes.map { it.toFirestoreMap() },
                            connections = prop.connections.map { it.toFirestoreMap() },
                          )
                        onOpenWorkflowInEditor(doc)
                      },
                      onOpenIntegrations = onOpenAppIntegrationHub,
                    )
                  }
                }

                if (isGeneratingWorkflow) {
                  item {
                    LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                      Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Text(
                          "Generating workflow draft & opening builder...",
                          style = MaterialTheme.typography.bodyMedium,
                          color = if (isDark) Color(0xFFE9D5FF) else MaterialTheme.colorScheme.primary,
                        )
                      }
                    }
                  }
                }
              }
            }

            AnimatedVisibility(
              visible = enhancedPrompt != null,
              enter = fadeIn() + expandVertically(),
              exit = fadeOut() + shrinkVertically(),
            ) {
              enhancedPrompt?.let { result ->
                Card(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                  colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                  border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                ) {
                  Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("Enhanced Prompt Review", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleSmall)
                      }
                      IconButton(onClick = onClearEnhancedPrompt, modifier = Modifier.minimumInteractiveComponentSize()) {
                        Icon(Icons.Default.Close, contentDescription = "Reject enhanced prompt", modifier = Modifier.size(18.dp))
                      }
                    }
                    OutlinedTextField(
                      value = editableEnhancedText,
                      onValueChange = { editableEnhancedText = it },
                      label = { Text("Review & Edit Enhanced Specification") },
                      minLines = 2,
                      maxLines = 4,
                      modifier = Modifier.fillMaxWidth().testTag("enhanced_prompt_editor"),
                    )
                    Text(
                      "Trigger: ${result.triggerSummary}\nPipeline: ${result.actionsSummary}",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                    )
                    if (result.clarificationQuestion != null) {
                      Text(
                        "Clarification: ${result.clarificationQuestion}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold,
                      )
                    }
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(8.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Button(
                        onClick = {
                          originalBeforeEnhance = promptDraft.text
                          val accepted = editableEnhancedText.ifBlank { result.structuredPrompt }
                          promptDraft = TextFieldValue(accepted, TextRange(accepted.length))
                          onClearEnhancedPrompt()
                        },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("enhanced_accept_button"),
                      ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Accept & Use")
                      }
                      OutlinedButton(
                        onClick = onClearEnhancedPrompt,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("enhanced_reject_button"),
                      ) {
                        Text("Reject")
                      }
                      if (originalBeforeEnhance != null) {
                        OutlinedButton(
                          onClick = {
                            val restored = originalBeforeEnhance.orEmpty()
                            promptDraft = TextFieldValue(restored, TextRange(restored.length))
                            originalBeforeEnhance = null
                            onClearEnhancedPrompt()
                          },
                          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                          Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                          Spacer(Modifier.width(4.dp))
                          Text("Restore")
                        }
                      }
                      TextButton(
                        onClick = { onEnhancePrompt(buildCombinedPrompt(), selectedModel) },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                      ) {
                        Text("Regenerate")
                      }
                    }
                  }
                }
              }
            }

            AnimatedVisibility(visible = showAttachmentMenu) {
              Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors =
                  CardDefaults.cardColors(
                    containerColor = if (isDark) Color(0xEC161031) else MaterialTheme.colorScheme.surfaceVariant,
                  ),
                border = BorderStroke(1.dp, if (isDark) Color(0x528B5CF6) else MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Add Attachments & Data (<= 15 MB)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { showAttachmentMenu = false }, modifier = Modifier.minimumInteractiveComponentSize()) {
                      Icon(Icons.Default.Close, contentDescription = "Close attachments menu", modifier = Modifier.size(16.dp))
                    }
                  }
                  FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    AttachmentOptionChip(Icons.Default.Image, "Photos") {
                      mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    AttachmentOptionChip(Icons.Default.VideoFile, "Videos") {
                      mediaPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    AttachmentOptionChip(Icons.Default.Description, "Documents") {
                      documentPickerLauncher.launch(arrayOf("application/pdf", "text/*", "application/json"))
                    }
                    AttachmentOptionChip(Icons.Default.AudioFile, "Audio") {
                      documentPickerLauncher.launch(arrayOf("audio/*"))
                    }
                    AttachmentOptionChip(Icons.Default.CameraAlt, "Camera") {
                      val hasCamera =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                      if (hasCamera) cameraPreviewLauncher.launch(null)
                      else cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                    AttachmentOptionChip(Icons.Default.FolderOpen, "Browse Files") {
                      documentPickerLauncher.launch(arrayOf("*/*"))
                    }
                    AttachmentOptionChip(Icons.Default.CloudUpload, "Cloud Drive") {
                      documentPickerLauncher.launch(arrayOf("*/*"))
                    }
                  }
                }
              }
            }

            if (voiceStatusNote != null) {
              Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(voiceStatusNote.orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                  IconButton(
                    onClick = {
                      isVoiceListening = false
                      voiceStatusNote = null
                    },
                    modifier = Modifier.minimumInteractiveComponentSize(),
                  ) {
                    Icon(Icons.Default.Close, contentDescription = "Dismiss voice notice", modifier = Modifier.size(16.dp))
                  }
                }
              }
            }

            val canGenerate = promptDraft.text.isNotBlank() || (selectedTrigger != null && selectedAction != null)
            WorkflowAiModernComposer(
              isDark = isDark,
              promptDraft = promptDraft,
              onPromptChange = ::updatePromptTextField,
              selectedTrigger = selectedTrigger,
              onSelectTrigger = { selectedTrigger = it },
              selectedAction = selectedAction,
              onSelectAction = { selectedAction = it },
              showTriggerMenu = showTriggerMenu,
              onToggleTriggerMenu = { showTriggerMenu = it },
              showActionMenu = showActionMenu,
              onToggleActionMenu = { showActionMenu = it },
              isVoiceListening = isVoiceListening,
              isEnhancingPrompt = isEnhancingPrompt,
              isGeneratingWorkflow = isGeneratingWorkflow,
              canGenerate = canGenerate,
              onMicClick = {
                val hasMic =
                  ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO,
                  ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                  launchSpeechInput()
                } else {
                  micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
              },
              onEnhanceClick = {
                val combined = buildCombinedPrompt()
                if (combined.isBlank()) {
                  voiceStatusNote = "Describe your workflow or select a trigger/action first to enhance it."
                } else {
                  voiceStatusNote = null
                  onEnhancePrompt(combined, selectedModel)
                }
              },
              onGenerateClick = {
                val combined = buildCombinedPrompt()
                if (combined.isNotBlank() && !isGeneratingWorkflow) {
                  val attachmentsList = attachedFiles.toList()
                  promptDraft = TextFieldValue("")
                  selectedTrigger = null
                  selectedAction = null
                  selectedMentions = emptyList()
                  attachedFiles.clear()
                  showMentionPopup = false
                  activeMentionTrigger = null
                  onSubmitPrompt(combined, selectedModel, attachmentsList)
                }
              },
              bottomPadding = if (isPrimaryTab && !imeVisible) 86.dp else 10.dp,
              aboveComposerContent = {
                if (attachedFiles.isNotEmpty()) {
                  LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                  ) {
                    items(attachedFiles) { file ->
                      Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(14.dp))
                          Spacer(Modifier.width(4.dp))
                          Text(file, style = MaterialTheme.typography.labelSmall)
                          Spacer(Modifier.width(4.dp))
                          IconButton(onClick = { attachedFiles.remove(file) }, modifier = Modifier.minimumInteractiveComponentSize()) {
                            Icon(Icons.Default.Close, contentDescription = "Remove attachment", modifier = Modifier.size(14.dp))
                          }
                        }
                      }
                    }
                  }
                }
                if (selectedMentions.isNotEmpty()) {
                  PluginMentionChipsRow(
                    mentions = selectedMentions,
                    onRemoveMention = { mention ->
                      selectedMentions = selectedMentions.filterNot { it.uniqueKey == mention.uniqueKey }
                      val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
                      val nextText = promptDraft.text.replace(token, "").replace(Regex("\\s{2,}"), " ").trimStart()
                      promptDraft = TextFieldValue(nextText, TextRange(nextText.length))
                    },
                  )
                }
              },
              mentionPopupContent = {
                if (showMentionPopup && activeMentionTrigger != null) {
                  PluginMentionSelectorPopup(
                    onDismiss = {
                      showMentionPopup = false
                      activeMentionTrigger = null
                    },
                    onSelectPlugin = { mention ->
                      val trigger = activeMentionTrigger
                      if (trigger != null) {
                        val token = PluginMentionParser.formatMentionToken(mention.pluginName, mention.actionName)
                        val (updatedText, newCursor) = PluginMentionParser.applyMentionReplacement(promptDraft.text, trigger, token)
                        promptDraft = TextFieldValue(updatedText, TextRange(newCursor.coerceIn(0, updatedText.length)))
                        selectedMentions = selectedMentions.filterNot { it.uniqueKey == mention.uniqueKey } + mention
                      }
                      showMentionPopup = false
                      activeMentionTrigger = null
                    },
                    installedPluginIds = effectiveInstalledPluginIds,
                    connectedAccounts = effectiveConnections,
                    initialQuery = activeMentionQuery,
                  )
                }
              },
            )
          }
        }
      }
    }

    if (showAllExamplesSheet) {
      WorkflowAllExamplesSheet(
        isDark = isDark,
        onDismiss = { showAllExamplesSheet = false },
        onSelectExample = { example ->
          showAllExamplesSheet = false
          applyExampleToComposer(example)
        },
      )
    }
  }
}

@Composable
private fun AttachmentOptionChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(8.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    modifier = Modifier.defaultMinSize(minHeight = 48.dp).clip(RoundedCornerShape(8.dp)).clickable { onClick() },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
      Spacer(Modifier.width(6.dp))
      Text(label, style = MaterialTheme.typography.labelSmall)
    }
  }
}

@Composable
private fun UserMessageRow(msg: AiConversationMessage) {
  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
    Card(
      shape = RoundedCornerShape(16.dp, 16.dp, 2.dp, 16.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
      modifier = Modifier.widthIn(max = 320.dp),
    ) {
      Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary)
        if (msg.attachments.isNotEmpty()) {
          Text(
            "Attachments: ${msg.attachments.joinToString(", ")}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
          )
        }
      }
    }
  }
}

@Composable
private fun AiMessageRow(
  msg: AiConversationMessage,
  connections: List<ConnectedAccount>,
  onSaveDraft: (GeneratedWorkflowProposal) -> Unit,
  onApproveAndActivate: (GeneratedWorkflowProposal) -> Unit,
  onOpenEditor: (GeneratedWorkflowProposal) -> Unit,
  onOpenIntegrations: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
    Column(modifier = Modifier.widthIn(max = 580.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Card(
        shape = RoundedCornerShape(16.dp, 16.dp, 16.dp, 2.dp),
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (msg.isError) MaterialTheme.colorScheme.errorContainer
              else MaterialTheme.colorScheme.surfaceVariant,
          ),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
              imageVector = if (msg.isError) Icons.Default.Warning else Icons.Default.AutoAwesome,
              contentDescription = null,
              tint = if (msg.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (msg.isError) "Workflow Generation Issue" else "LWflow AI Generator",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color =
                if (msg.isError) MaterialTheme.colorScheme.onErrorContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = msg.text,
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (msg.isError) MaterialTheme.colorScheme.onErrorContainer
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      if (!msg.isError) {
        msg.proposal?.let { prop ->
          GeneratedWorkflowProposalCard(
            proposal = prop,
            connections = connections,
            onSaveDraft = { onSaveDraft(prop) },
            onApproveAndActivate = { onApproveAndActivate(prop) },
            onOpenEditor = { onOpenEditor(prop) },
            onOpenIntegrations = onOpenIntegrations,
          )
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeneratedWorkflowProposalCard(
  proposal: GeneratedWorkflowProposal,
  connections: List<ConnectedAccount>,
  onSaveDraft: () -> Unit,
  onApproveAndActivate: () -> Unit,
  onOpenEditor: () -> Unit,
  onOpenIntegrations: () -> Unit,
) {
  var showApprovalDialog by remember { mutableStateOf(false) }

  LwflowGlassCard(
    highlightBorder = true,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(proposal.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        StatusPill(
          label = if (proposal.validation.passed) "Validation Passed" else "Issues Detected",
          tone = if (proposal.validation.passed) PillTone.SUCCESS else PillTone.WARNING,
        )
      }

      Text(
        proposal.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Required App Connections:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          proposal.requiredAppIds.forEach { appId ->
            val isConnected = connections.any { it.integrationId.equals(appId, ignoreCase = true) }
            Surface(
              shape = RoundedCornerShape(8.dp),
              color = if (isConnected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
              modifier = Modifier.clickable { if (!isConnected) onOpenIntegrations() },
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Icon(
                  if (isConnected) Icons.Default.CheckCircle else Icons.Default.Warning,
                  contentDescription = null,
                  modifier = Modifier.size(12.dp),
                  tint = if (isConnected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
                Spacer(Modifier.width(4.dp))
                Text(
                  "$appId ${if (isConnected) "Connected" else "Config Needed"}",
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 11.sp,
                )
              }
            }
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("Workflow Pipeline (${proposal.nodes.size} nodes):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
        proposal.nodes.forEachIndexed { index, node ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
              modifier = Modifier.size(20.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text("${index + 1}", style = MaterialTheme.typography.labelSmall, fontSize = 10.sp, fontWeight = FontWeight.Bold)
              }
            }
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(node.label, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
              if (node.configSummary.isNotBlank()) {
                Text(node.configSummary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
            }
            StatusPill(label = node.type.wireValue.take(12), tone = PillTone.NEUTRAL)
          }
          if (index < proposal.nodes.lastIndex) {
            Row(modifier = Modifier.padding(start = 9.dp)) {
              Icon(Icons.Default.ArrowDownward, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = onSaveDraft,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Save Draft", maxLines = 1)
        }
        OutlinedButton(
          onClick = onOpenEditor,
          modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
          Spacer(Modifier.width(4.dp))
          Text("Edit", maxLines = 1)
        }
        Button(
          onClick = { showApprovalDialog = true },
          modifier = Modifier.weight(1.3f).defaultMinSize(minHeight = 48.dp),
        ) {
          Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Approve", maxLines = 1)
        }
      }
    }
  }

  if (showApprovalDialog) {
    AlertDialog(
      onDismissRequest = { showApprovalDialog = false },
      title = { Text("Approve & Activate Automation?") },
      text = {
        Text("LWflow will save '${proposal.title}' to your workspace and set its status to Active. Live triggers and connected integrations will be scheduled to run.")
      },
      confirmButton = {
        Button(
          onClick = {
            showApprovalDialog = false
            onApproveAndActivate()
          },
        ) {
          Text("Confirm & Activate")
        }
      },
      dismissButton = {
        TextButton(onClick = { showApprovalDialog = false }) {
          Text("Cancel")
        }
      },
    )
  }
}
