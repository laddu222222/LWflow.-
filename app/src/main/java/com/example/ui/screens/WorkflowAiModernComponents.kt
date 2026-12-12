package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WorkflowCosmicViolet = Color(0xFF8B3DFF)
private val WorkflowVioletBright = Color(0xFFA855F7)
private val WorkflowMagentaGlow = Color(0xFFC084FC)
private val WorkflowIndigoEnd = Color(0xFF6D28D9)
private val WorkflowGlassCardBgDark = Color(0xCC160F32)
private val WorkflowComposerBgDark = Color(0xDB130D2B)
private val WorkflowInsetBgDark = Color(0xD90A061A)
private val WorkflowBorderSoftDark = Color(0x57936BFF)
private val WorkflowDividerDark = Color(0x475E49A8)
private val WorkflowMutedLavender = Color(0xFFC4B8E8)
private val WorkflowHintLavender = Color(0xFF8C82B0)

enum class WorkflowAppLogoKind {
  GMAIL,
  CALENDAR,
  TELEGRAM,
  WHATSAPP,
  DRIVE,
  SHEETS,
  SLACK,
  AGENT,
}

data class WorkflowExampleTemplate(
  val id: String,
  val title: String,
  val prompt: String,
  val triggerHint: String,
  val actionHint: String,
  val logoKind: WorkflowAppLogoKind,
)

val curatedWorkflowExamples: List<WorkflowExampleTemplate> =
  listOf(
    WorkflowExampleTemplate(
      id = "ex_gmail_drive",
      title = "Save attachments to Google Drive",
      prompt = "When a new Gmail email arrives with attachments, save those attachments automatically into a Google Drive folder.",
      triggerHint = "New Gmail Email",
      actionHint = "Save to Google Drive",
      logoKind = WorkflowAppLogoKind.GMAIL,
    ),
    WorkflowExampleTemplate(
      id = "ex_email_calendar",
      title = "Add events from emails to calendar",
      prompt = "Extract meeting dates and event details from incoming Gmail emails and create an event in Google Calendar.",
      triggerHint = "New Gmail Email",
      actionHint = "Create Calendar Event",
      logoKind = WorkflowAppLogoKind.CALENDAR,
    ),
    WorkflowExampleTemplate(
      id = "ex_telegram_notify",
      title = "Notify me on Telegram for new messages",
      prompt = "Whenever a new important message arrives, format a concise alert and notify me on Telegram.",
      triggerHint = "Webhook Received",
      actionHint = "Send Telegram Message",
      logoKind = WorkflowAppLogoKind.TELEGRAM,
    ),
    WorkflowExampleTemplate(
      id = "ex_whatsapp_sheets",
      title = "Backup chats to Google Sheets",
      prompt = "When new WhatsApp chat messages arrive, extract sender and text and append a log row to Google Sheets.",
      triggerHint = "New WhatsApp Message",
      actionHint = "Append to Google Sheets",
      logoKind = WorkflowAppLogoKind.WHATSAPP,
    ),
    WorkflowExampleTemplate(
      id = "ex_daily_digest",
      title = "Daily 9 AM AI inbox & calendar digest",
      prompt = "Every day at 9:00 AM, summarize unread Gmail emails and upcoming Google Calendar events and send the brief to Slack.",
      triggerHint = "Schedule (Daily 9 AM)",
      actionHint = "Send Slack Alert",
      logoKind = WorkflowAppLogoKind.SLACK,
    ),
    WorkflowExampleTemplate(
      id = "ex_webhook_sheets",
      title = "Log payment webhooks to Google Sheets",
      prompt = "Listen for incoming payment webhooks, validate payload fields, append the record to Google Sheets, and send a notification.",
      triggerHint = "Webhook Received",
      actionHint = "Append to Google Sheets",
      logoKind = WorkflowAppLogoKind.SHEETS,
    ),
    WorkflowExampleTemplate(
      id = "ex_drive_notify",
      title = "Summarize uploaded Drive documents with AI",
      prompt = "When a new document is uploaded to Google Drive, summarize key takeaways using AI and send the summary via Gmail.",
      triggerHint = "Webhook Received",
      actionHint = "AI Summarize Content",
      logoKind = WorkflowAppLogoKind.DRIVE,
    ),
    WorkflowExampleTemplate(
      id = "ex_agent_triage",
      title = "AI Agent ticket triage & Slack escalation",
      prompt = "Monitor incoming support emails, classify priority with AI Agent, and notify the on-call Slack channel for urgent issues.",
      triggerHint = "New Gmail Email",
      actionHint = "Send Slack Alert",
      logoKind = WorkflowAppLogoKind.AGENT,
    ),
  )

val workflowTriggerChoices: List<String> =
  listOf(
    "New Gmail Email",
    "Schedule (Daily 9 AM)",
    "Webhook Received",
    "New Telegram Message",
    "New WhatsApp Message",
    "New Google Sheets Row",
    "Slack Message",
    "Manual Trigger",
  )

val workflowActionChoices: List<String> =
  listOf(
    "Save to Google Drive",
    "Create Calendar Event",
    "Append to Google Sheets",
    "Send Telegram Message",
    "Send WhatsApp Message",
    "Send Gmail Email",
    "Send Slack Alert",
    "AI Summarize Content",
    "Send Push Notification",
    "HTTP Request",
  )

@Composable
fun WorkflowAiModernTopHeader(
  isDark: Boolean,
  showBack: Boolean,
  onBack: (() -> Unit)?,
  onOpenHistory: (() -> Unit)?,
  onNewWorkflow: () -> Unit,
  showMoreMenu: Boolean,
  onToggleMoreMenu: (Boolean) -> Unit,
  onOpenWorkflowBuilder: (() -> Unit)?,
  onOpenModels: () -> Unit,
  onOpenAiAgents: (() -> Unit)?,
  onOpenIntegrations: () -> Unit,
  onOpenWorkspaceHub: (() -> Unit)?,
  onOpenAttachments: () -> Unit,
  selectedModelLabel: String,
  modifier: Modifier = Modifier,
) {
  val titleColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
  val subtitleColor = if (isDark) WorkflowMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant

  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (showBack && onBack != null) {
        WorkflowGlassCircleButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          isDark = isDark,
          onClick = onBack,
          modifier = Modifier.testTag("ai_creator_back_button"),
        )
      }
      WorkflowHeaderOrbBadge(modifier = Modifier.size(42.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "LWflow",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
          color = titleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "Automate • Integrate • Simplify",
          style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
          color = subtitleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (onOpenHistory != null) {
        WorkflowGlassCircleButton(
          icon = Icons.Default.History,
          contentDescription = "Workflow AI History",
          isDark = isDark,
          onClick = onOpenHistory,
          modifier = Modifier.testTag("ai_workflow_history_button"),
        )
      }
      WorkflowGlassCircleButton(
        icon = Icons.Default.EditNote,
        contentDescription = "New Workflow",
        isDark = isDark,
        onClick = onNewWorkflow,
        modifier = Modifier.testTag("ai_workflow_new_button"),
      )
      Box {
        WorkflowGlassCircleButton(
          icon = Icons.Default.MoreVert,
          contentDescription = "More Workflow AI options",
          isDark = isDark,
          onClick = { onToggleMoreMenu(true) },
          modifier = Modifier.testTag("ai_workflow_more_button"),
        )
        DropdownMenu(
          expanded = showMoreMenu,
          onDismissRequest = { onToggleMoreMenu(false) },
        ) {
          if (onOpenWorkflowBuilder != null) {
            DropdownMenuItem(
              text = { Text("Open Workflow Builder") },
              leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
              onClick = {
                onToggleMoreMenu(false)
                onOpenWorkflowBuilder()
              },
            )
          }
          DropdownMenuItem(
            text = { Text("Attach Files / Media") },
            leadingIcon = { Icon(Icons.Default.AttachFile, contentDescription = null) },
            onClick = {
              onToggleMoreMenu(false)
              onOpenAttachments()
            },
          )
          DropdownMenuItem(
            text = { Text("AI Models (${selectedModelLabel.ifBlank { "Configure" }})") },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            onClick = {
              onToggleMoreMenu(false)
              onOpenModels()
            },
          )
          if (onOpenAiAgents != null) {
            DropdownMenuItem(
              text = { Text("AI Agents") },
              leadingIcon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
              onClick = {
                onToggleMoreMenu(false)
                onOpenAiAgents()
              },
            )
          }
          DropdownMenuItem(
            text = { Text("Connected Apps & Integrations") },
            leadingIcon = { Icon(Icons.Default.Hub, contentDescription = null) },
            onClick = {
              onToggleMoreMenu(false)
              onOpenIntegrations()
            },
          )
          if (onOpenWorkspaceHub != null) {
            DropdownMenuItem(
              text = { Text("Workspace Hub") },
              leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null) },
              onClick = {
                onToggleMoreMenu(false)
                onOpenWorkspaceHub()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun WorkflowGlassCircleButton(
  icon: ImageVector,
  contentDescription: String,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (isDark) Color(0xBA150F2E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
  val border = if (isDark) WorkflowBorderSoftDark else MaterialTheme.colorScheme.outlineVariant
  val tint = if (isDark) Color(0xFFE9E2FF) else MaterialTheme.colorScheme.onSurface
  Box(
    modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      onClick = onClick,
      shape = CircleShape,
      color = bg,
      border = BorderStroke(1.dp, border),
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = contentDescription,
          tint = tint,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}

@Composable
private fun WorkflowHeaderOrbBadge(modifier: Modifier = Modifier) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val radius = size.minDimension / 2f
      val center = Offset(size.width / 2f, size.height / 2f)

      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(WorkflowVioletBright.copy(alpha = 0.62f), Color.Transparent),
            center = center,
            radius = radius * 1.18f,
          ),
        center = center,
        radius = radius * 1.18f,
      )
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFF5B21B6), Color(0xFF2E1065), Color(0xFF14072E)),
            center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
            radius = radius * 0.90f,
          ),
        center = center,
        radius = radius * 0.88f,
      )
      drawCircle(
        brush =
          Brush.linearGradient(
            colors = listOf(Color(0xFFF3E8FF), WorkflowVioletBright, Color(0xFF6D28D9)),
          ),
        center = center,
        radius = radius * 0.88f,
        style = Stroke(width = radius * 0.08f),
      )

      // 3-node workflow triangle graphic inside badge
      val top = Offset(center.x, center.y - radius * 0.32f)
      val left = Offset(center.x - radius * 0.30f, center.y + radius * 0.24f)
      val right = Offset(center.x + radius * 0.30f, center.y + radius * 0.24f)
      val lineStroke = Stroke(width = radius * 0.09f, cap = StrokeCap.Round)
      drawLine(Color(0xFFF5D0FE), top, left, strokeWidth = lineStroke.width)
      drawLine(Color(0xFFF5D0FE), top, right, strokeWidth = lineStroke.width)
      drawLine(Color(0xFFF5D0FE), left, right, strokeWidth = lineStroke.width)
      listOf(top, left, right).forEach { p ->
        drawCircle(color = Color(0xFF2E1065), radius = radius * 0.14f, center = p)
        drawCircle(
          color = Color.White,
          radius = radius * 0.14f,
          center = p,
          style = Stroke(width = radius * 0.07f),
        )
      }
    }
  }
}

@Composable
fun WorkflowAiModePillSwitcher(
  isDark: Boolean,
  onSelectAiChat: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val containerBg = if (isDark) Color(0xBD100B24) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
  val containerBorder = if (isDark) Color(0x406D51B8) else MaterialTheme.colorScheme.outlineVariant

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 4.dp),
    shape = RoundedCornerShape(28.dp),
    color = containerBg,
    border = BorderStroke(1.dp, containerBorder),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(4.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      WorkflowModePill(
        label = "AI Chat",
        icon = Icons.AutoMirrored.Filled.Chat,
        selected = false,
        isDark = isDark,
        onClick = onSelectAiChat,
        modifier = Modifier.weight(1f).testTag("ai_tab_ai_chat_button"),
      )
      WorkflowModePill(
        label = "Workflow AI",
        icon = Icons.Default.AccountTree,
        selected = true,
        isDark = isDark,
        onClick = {},
        modifier = Modifier.weight(1f).testTag("ai_tab_workflow_ai_button"),
      )
    }
  }
}

@Composable
private fun WorkflowModePill(
  label: String,
  icon: ImageVector,
  selected: Boolean,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val pillShape = RoundedCornerShape(24.dp)
  val bgBrush =
    if (selected) {
      Brush.horizontalGradient(colors = listOf(Color(0xFF9333EA), Color(0xFF6D28D9)))
    } else {
      val color = if (isDark) Color(0x88140F2C) else Color.Transparent
      Brush.horizontalGradient(listOf(color, color))
    }
  val contentTint =
    when {
      selected -> Color.White
      isDark -> Color(0xFFC5BBE4)
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

  Box(
    modifier =
      modifier
        .defaultMinSize(minHeight = 48.dp)
        .clip(pillShape)
        .background(bgBrush, pillShape)
        .then(
          if (selected) {
            Modifier.border(
              1.dp,
              Brush.verticalGradient(listOf(Color(0x88F5D0FE), Color(0x40A855F7))),
              pillShape,
            )
          } else {
            Modifier
          }
        )
        .clickable(role = Role.Tab, onClick = onClick)
        .padding(horizontal = 12.dp, vertical = 10.dp),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = contentTint,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
        color = contentTint,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun WorkflowAiHeroSection(
  isDark: Boolean,
  onAutomateTasksClick: () -> Unit,
  onConnectAppsClick: () -> Unit,
  onSmartSchedulesClick: () -> Unit,
  onNotificationsClick: () -> Unit,
  onSelectExample: (WorkflowExampleTemplate) -> Unit,
  onSeeAllExamples: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val headingColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
  val subtitleColor = if (isDark) WorkflowMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .testTag("workflow_ai_hero_section"),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    WorkflowAgentNetworkHero(isDark = isDark)

    Spacer(Modifier.height(4.dp))
    Text(
      text = "Build Your Workflow \uD83D\uDE80",
      style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
      color = headingColor,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "Describe what you want to automate,\nand I'll create the perfect workflow for you.",
      style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 19.sp),
      color = subtitleColor,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(14.dp))

    // Four Feature Cards (2x2 Grid)
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WorkflowFeatureGlassCard(
          title = "Automate Tasks",
          subtitle = "Save time & effort",
          icon = Icons.Default.Bolt,
          isDark = isDark,
          onClick = onAutomateTasksClick,
          modifier = Modifier.weight(1f).testTag("workflow_feature_automate"),
        )
        WorkflowFeatureGlassCard(
          title = "Connect Apps",
          subtitle = "Link your favorite apps",
          icon = Icons.Default.ElectricalServices,
          isDark = isDark,
          onClick = onConnectAppsClick,
          modifier = Modifier.weight(1f).testTag("workflow_feature_connect"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WorkflowFeatureGlassCard(
          title = "Smart Schedules",
          subtitle = "Run on schedule",
          icon = Icons.Default.DateRange,
          isDark = isDark,
          onClick = onSmartSchedulesClick,
          modifier = Modifier.weight(1f).testTag("workflow_feature_schedules"),
        )
        WorkflowFeatureGlassCard(
          title = "Get Notifications",
          subtitle = "Stay updated always",
          icon = Icons.Default.Notifications,
          isDark = isDark,
          onClick = onNotificationsClick,
          modifier = Modifier.weight(1f).testTag("workflow_feature_notifications"),
        )
      }
    }

    Spacer(Modifier.height(14.dp))

    // "Try these examples" + "See all ->" header
    Row(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 2.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.AutoAwesome,
          contentDescription = null,
          tint = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = "Try these examples",
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
          color = headingColor,
        )
      }
      Row(
        modifier =
          Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onSeeAllExamples)
            .defaultMinSize(minHeight = 48.dp)
            .padding(horizontal = 8.dp)
            .testTag("workflow_examples_see_all"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "See all",
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
          color = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "See all workflow examples",
          tint = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(15.dp),
        )
      }
    }

    Spacer(Modifier.height(6.dp))

    // 2x2 Example Cards Grid
    val visibleExamples = curatedWorkflowExamples.take(4)
    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WorkflowExampleGlassCard(
          example = visibleExamples[0],
          isDark = isDark,
          onClick = { onSelectExample(visibleExamples[0]) },
          modifier = Modifier.weight(1f).testTag("workflow_example_card_0"),
        )
        WorkflowExampleGlassCard(
          example = visibleExamples[1],
          isDark = isDark,
          onClick = { onSelectExample(visibleExamples[1]) },
          modifier = Modifier.weight(1f).testTag("workflow_example_card_1"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        WorkflowExampleGlassCard(
          example = visibleExamples[2],
          isDark = isDark,
          onClick = { onSelectExample(visibleExamples[2]) },
          modifier = Modifier.weight(1f).testTag("workflow_example_card_2"),
        )
        WorkflowExampleGlassCard(
          example = visibleExamples[3],
          isDark = isDark,
          onClick = { onSelectExample(visibleExamples[3]) },
          modifier = Modifier.weight(1f).testTag("workflow_example_card_3"),
        )
      }
    }

    Spacer(Modifier.height(6.dp))
  }
}

@Composable
private fun WorkflowAgentNetworkHero(
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  val pulseTransition = rememberInfiniteTransition(label = "agent_hub_pulse")
  val glowPulse by
    pulseTransition.animateFloat(
      initialValue = 0.90f,
      targetValue = 1.08f,
      animationSpec = infiniteRepeatable(animation = tween(2500, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
      label = "agent_glow",
    )

  BoxWithConstraints(
    modifier =
      modifier
        .widthIn(max = 350.dp)
        .fillMaxWidth()
        .height(194.dp),
    contentAlignment = Alignment.Center,
  ) {
    val w = maxWidth
    val h = maxHeight

    // Orbital rings + circuit connectors drawn cleanly behind nodes
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height * 0.56f

      // Radial center glow halo
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                WorkflowVioletBright.copy(alpha = 0.52f),
                WorkflowCosmicViolet.copy(alpha = 0.22f),
                Color.Transparent,
              ),
            center = Offset(cx, cy),
            radius = size.minDimension * 0.65f * glowPulse,
          ),
        center = Offset(cx, cy),
        radius = size.minDimension * 0.65f * glowPulse,
      )

      // Tilted concentric orbital rings
      rotate(degrees = -11f, pivot = Offset(cx, cy)) {
        drawOval(
          color = WorkflowMagentaGlow.copy(alpha = if (isDark) 0.24f else 0.16f),
          topLeft = Offset(cx - size.width * 0.44f, cy - size.height * 0.34f),
          size = Size(size.width * 0.88f, size.height * 0.68f),
          style = Stroke(width = 2.2f),
        )
        drawOval(
          color = WorkflowVioletBright.copy(alpha = if (isDark) 0.16f else 0.10f),
          topLeft = Offset(cx - size.width * 0.36f, cy - size.height * 0.27f),
          size = Size(size.width * 0.72f, size.height * 0.54f),
          style = Stroke(width = 1.6f),
        )
      }

      // Stepped circuit paths from center hero tile to connected nodes
      val topNode = Offset(cx, size.height * 0.14f)
      val botStub = Offset(cx, size.height * 0.94f)
      val leftTop = Offset(size.width * 0.19f, size.height * 0.34f)
      val leftBot = Offset(size.width * 0.19f, size.height * 0.75f)
      val rightTop = Offset(size.width * 0.81f, size.height * 0.34f)
      val rightBot = Offset(size.width * 0.81f, size.height * 0.75f)

      fun drawTrace(path: Path) {
        drawPath(
          path = path,
          color = WorkflowCosmicViolet.copy(alpha = 0.42f),
          style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = path,
          color = Color(0xFFE9D5FF).copy(alpha = 0.85f),
          style = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
      }

      // Center to Top Bot
      drawTrace(Path().apply { moveTo(cx, cy - 28f); lineTo(topNode.x, topNode.y + 20f) })
      // Center downward lead
      drawTrace(Path().apply { moveTo(cx, cy + 32f); lineTo(botStub.x, botStub.y) })
      // Center to Left Top (Gmail)
      drawTrace(
        Path().apply {
          moveTo(cx - 34f, cy - 12f)
          lineTo(cx - size.width * 0.14f, cy - 12f)
          lineTo(cx - size.width * 0.14f, leftTop.y)
          lineTo(leftTop.x + 24f, leftTop.y)
        },
      )
      // Center to Left Bottom (Calendar)
      drawTrace(
        Path().apply {
          moveTo(cx - 34f, cy + 12f)
          lineTo(cx - size.width * 0.14f, cy + 12f)
          lineTo(cx - size.width * 0.14f, leftBot.y)
          lineTo(leftBot.x + 24f, leftBot.y)
        },
      )
      // Center to Right Top (Telegram)
      drawTrace(
        Path().apply {
          moveTo(cx + 34f, cy - 12f)
          lineTo(cx + size.width * 0.14f, cy - 12f)
          lineTo(cx + size.width * 0.14f, rightTop.y)
          lineTo(rightTop.x - 24f, rightTop.y)
        },
      )
      // Center to Right Bottom (WhatsApp)
      drawTrace(
        Path().apply {
          moveTo(cx + 34f, cy + 12f)
          lineTo(cx + size.width * 0.14f, cy + 12f)
          lineTo(cx + size.width * 0.14f, rightBot.y)
          lineTo(rightBot.x - 24f, rightBot.y)
        },
      )

      // Ambient micro-stars
      listOf(
        Offset(cx - size.width * 0.36f, size.height * 0.12f),
        Offset(cx + size.width * 0.38f, size.height * 0.16f),
        Offset(cx - size.width * 0.42f, size.height * 0.56f),
        Offset(cx + size.width * 0.42f, size.height * 0.54f),
        Offset(cx + size.width * 0.18f, size.height * 0.88f),
      ).forEach { dot ->
        drawCircle(color = Color(0xFFE9D5FF).copy(alpha = 0.72f), radius = 2.4f, center = dot)
      }
    }

    // Center Glowing Wand Tile
    val centerShape = RoundedCornerShape(18.dp)
    Surface(
      modifier =
        Modifier
          .offset(y = h * 0.06f)
          .size(64.dp),
      shape = centerShape,
      color = Color.Transparent,
      border =
        BorderStroke(
          1.6.dp,
          Brush.linearGradient(listOf(Color(0xFFF5D0FE), WorkflowVioletBright, Color(0xFF7C3AED))),
        ),
      shadowElevation = 14.dp,
    ) {
      Box(
        modifier =
          Modifier
            .fillMaxSize()
            .background(
              Brush.radialGradient(
                listOf(Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFF2E1065)),
              ),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.AutoFixHigh,
          contentDescription = "AI Workflow Agent",
          tint = Color.White,
          modifier = Modifier.size(30.dp),
        )
      }
    }

    // Top AI Bot Node
    NetworkAppGlassNode(
      isDark = isDark,
      modifier = Modifier.align(Alignment.TopCenter).padding(top = 4.dp),
    ) {
      WorkflowAppLogoIcon(kind = WorkflowAppLogoKind.AGENT, modifier = Modifier.size(26.dp))
    }

    // Top-Left Gmail Node
    NetworkAppGlassNode(
      isDark = isDark,
      modifier = Modifier.offset(x = -w * 0.31f, y = -h * 0.16f),
    ) {
      WorkflowAppLogoIcon(kind = WorkflowAppLogoKind.GMAIL, modifier = Modifier.size(26.dp))
    }

    // Bottom-Left Calendar Node
    NetworkAppGlassNode(
      isDark = isDark,
      modifier = Modifier.offset(x = -w * 0.31f, y = h * 0.25f),
    ) {
      WorkflowAppLogoIcon(kind = WorkflowAppLogoKind.CALENDAR, modifier = Modifier.size(26.dp))
    }

    // Top-Right Telegram Node
    NetworkAppGlassNode(
      isDark = isDark,
      modifier = Modifier.offset(x = w * 0.31f, y = -h * 0.16f),
    ) {
      WorkflowAppLogoIcon(kind = WorkflowAppLogoKind.TELEGRAM, modifier = Modifier.size(26.dp))
    }

    // Bottom-Right WhatsApp Node
    NetworkAppGlassNode(
      isDark = isDark,
      modifier = Modifier.offset(x = w * 0.31f, y = h * 0.25f),
    ) {
      WorkflowAppLogoIcon(kind = WorkflowAppLogoKind.WHATSAPP, modifier = Modifier.size(26.dp))
    }
  }
}

@Composable
private fun NetworkAppGlassNode(
  isDark: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier.size(48.dp),
    shape = RoundedCornerShape(14.dp),
    color = if (isDark) Color(0xD9191138) else Color(0xEEF3EEFF),
    border = BorderStroke(1.dp, if (isDark) Color(0x88A855F7) else MaterialTheme.colorScheme.outlineVariant),
    shadowElevation = 8.dp,
  ) {
    Box(contentAlignment = Alignment.Center) {
      content()
    }
  }
}

@Composable
fun WorkflowAppLogoIcon(
  kind: WorkflowAppLogoKind,
  modifier: Modifier = Modifier,
) {
  when (kind) {
    WorkflowAppLogoKind.AGENT -> {
      Box(
        modifier =
          modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x33A855F7)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.SmartToy,
          contentDescription = null,
          tint = Color(0xFFE9D5FF),
          modifier = Modifier.size(20.dp),
        )
      }
    }
    WorkflowAppLogoKind.GMAIL -> {
      Canvas(modifier = modifier) {
        drawRoundRect(
          color = Color.White,
          cornerRadius = CornerRadius(size.minDimension * 0.22f),
        )
        val p = size.minDimension * 0.18f
        val left = p
        val right = size.width - p
        val top = size.height * 0.27f
        val bottom = size.height * 0.75f
        val midX = size.width / 2f
        val midY = size.height * 0.56f
        val strokeW = size.minDimension * 0.13f

        // Left pillar (blue)
        drawLine(Color(0xFF4285F4), Offset(left, bottom), Offset(left, top), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Left-to-mid V (red)
        drawLine(Color(0xFFEA4335), Offset(left, top), Offset(midX, midY), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Mid-to-right V (red-amber)
        drawLine(Color(0xFFFBBC05), Offset(midX, midY), Offset(right, top), strokeWidth = strokeW, cap = StrokeCap.Round)
        // Right pillar (green)
        drawLine(Color(0xFF34A853), Offset(right, top), Offset(right, bottom), strokeWidth = strokeW, cap = StrokeCap.Round)
      }
    }
    WorkflowAppLogoKind.CALENDAR -> {
      Box(
        modifier =
          modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White)
            .border(1.5.dp, Color(0xFF4285F4), RoundedCornerShape(6.dp)),
        contentAlignment = Alignment.Center,
      ) {
        Column(modifier = Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(6.dp)
                .background(Color(0xFF1A73E8)),
          )
          Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
              text = "31",
              color = Color(0xFF1967D2),
              fontWeight = FontWeight.ExtraBold,
              fontSize = 10.sp,
            )
          }
        }
      }
    }
    WorkflowAppLogoKind.TELEGRAM -> {
      Canvas(modifier = modifier) {
        drawCircle(color = Color(0xFF2AABEE))
        val path =
          Path().apply {
            moveTo(size.width * 0.74f, size.height * 0.28f)
            lineTo(size.width * 0.22f, size.height * 0.49f)
            lineTo(size.width * 0.43f, size.height * 0.58f)
            lineTo(size.width * 0.65f, size.height * 0.40f)
            lineTo(size.width * 0.49f, size.height * 0.61f)
            lineTo(size.width * 0.64f, size.height * 0.73f)
            close()
          }
        drawPath(path = path, color = Color.White)
      }
    }
    WorkflowAppLogoKind.WHATSAPP -> {
      Canvas(modifier = modifier) {
        drawCircle(color = Color(0xFF25D366))
        drawCircle(
          color = Color.White,
          radius = size.minDimension * 0.28f,
          style = Stroke(width = size.minDimension * 0.11f),
        )
        drawCircle(
          color = Color.White,
          radius = size.minDimension * 0.08f,
          center = Offset(size.width * 0.5f, size.height * 0.5f),
        )
      }
    }
    WorkflowAppLogoKind.DRIVE -> {
      Canvas(modifier = modifier) {
        drawRoundRect(color = Color.White, cornerRadius = CornerRadius(size.minDimension * 0.22f))
        val top = Offset(size.width * 0.50f, size.height * 0.24f)
        val left = Offset(size.width * 0.24f, size.height * 0.74f)
        val right = Offset(size.width * 0.76f, size.height * 0.74f)
        val w = size.minDimension * 0.12f
        drawLine(Color(0xFF0F9D58), top, left, strokeWidth = w, cap = StrokeCap.Round)
        drawLine(Color(0xFFFBBC04), top, right, strokeWidth = w, cap = StrokeCap.Round)
        drawLine(Color(0xFF4285F4), left, right, strokeWidth = w, cap = StrokeCap.Round)
      }
    }
    WorkflowAppLogoKind.SHEETS -> {
      Box(
        modifier =
          modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF0F9D58)),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(5.dp)) {
          drawRect(color = Color.White, style = Stroke(width = 2f))
          drawLine(Color.White, Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 2f)
          drawLine(Color.White, Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 2f)
        }
      }
    }
    WorkflowAppLogoKind.SLACK -> {
      Box(
        modifier =
          modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center,
      ) {
        Text("#", color = Color(0xFF4A154B), fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
      }
    }
  }
}

@Composable
private fun WorkflowFeatureGlassCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (isDark) WorkflowGlassCardBgDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
  val border =
    if (isDark) {
      Brush.linearGradient(listOf(Color(0x66A855F7), Color(0x336D28D9)))
    } else {
      Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }
  val titleColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
  val subtitleColor = if (isDark) WorkflowHintLavender else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 68.dp),
    shape = RoundedCornerShape(18.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier =
          Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(
              Brush.radialGradient(
                listOf(
                  WorkflowVioletBright.copy(alpha = 0.72f),
                  WorkflowCosmicViolet.copy(alpha = 0.35f),
                ),
              ),
            )
            .border(1.dp, WorkflowMagentaGlow.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
          color = titleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
          color = subtitleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun WorkflowExampleGlassCard(
  example: WorkflowExampleTemplate,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (isDark) Color(0xC9161031) else MaterialTheme.colorScheme.surface.copy(alpha = 0.90f)
  val border =
    if (isDark) {
      Brush.linearGradient(listOf(Color(0x52936BFF), Color(0x2E6D28D9)))
    } else {
      Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }
  val titleColor = if (isDark) Color(0xFFF3EEFF) else MaterialTheme.colorScheme.onSurface

  Surface(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 62.dp),
    shape = RoundedCornerShape(18.dp),
    color = bg,
    border = BorderStroke(1.dp, border),
    shadowElevation = 4.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      WorkflowAppLogoIcon(kind = example.logoKind, modifier = Modifier.size(26.dp))
      Text(
        text = example.title,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium, lineHeight = 16.sp),
        color = titleColor,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkflowAllExamplesSheet(
  isDark: Boolean,
  onDismiss: () -> Unit,
  onSelectExample: (WorkflowExampleTemplate) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDark) Color(0xFF120C27) else MaterialTheme.colorScheme.surface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding(),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    Column(
      modifier =
        Modifier
          .fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .padding(horizontal = 16.dp, vertical = 8.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Workflow Examples",
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = "Tap any example to fill prompt",
          style = MaterialTheme.typography.labelSmall,
          color = if (isDark) WorkflowMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
      ) {
        items(curatedWorkflowExamples, key = { it.id }) { example ->
          Surface(
            onClick = { onSelectExample(example) },
            shape = RoundedCornerShape(16.dp),
            color = if (isDark) Color(0xFF1A1238) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, if (isDark) Color(0x528B5CF6) else MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              WorkflowAppLogoIcon(kind = example.logoKind, modifier = Modifier.size(28.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                  text = example.title,
                  style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                  color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = "${example.triggerHint} → ${example.actionHint}",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun WorkflowAiModernComposer(
  isDark: Boolean,
  promptDraft: TextFieldValue,
  onPromptChange: (TextFieldValue) -> Unit,
  selectedTrigger: String?,
  onSelectTrigger: (String?) -> Unit,
  selectedAction: String?,
  onSelectAction: (String?) -> Unit,
  showTriggerMenu: Boolean,
  onToggleTriggerMenu: (Boolean) -> Unit,
  showActionMenu: Boolean,
  onToggleActionMenu: (Boolean) -> Unit,
  isVoiceListening: Boolean,
  isEnhancingPrompt: Boolean,
  isGeneratingWorkflow: Boolean,
  canGenerate: Boolean,
  onMicClick: () -> Unit,
  onEnhanceClick: () -> Unit,
  onGenerateClick: () -> Unit,
  bottomPadding: Dp,
  aboveComposerContent: @Composable ColumnScope.() -> Unit,
  mentionPopupContent: @Composable ColumnScope.() -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardBg = if (isDark) WorkflowComposerBgDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val borderBrush =
    if (isDark) {
      Brush.verticalGradient(listOf(Color(0x99C084FC), Color(0x557C3AED), Color(0x334C1D95)))
    } else {
      Brush.verticalGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }
  val pillBg = if (isDark) Color(0xB81E173C) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
  val pillBorder = if (isDark) Color(0x528B5CF6) else MaterialTheme.colorScheme.outlineVariant
  val insetBg = if (isDark) WorkflowInsetBgDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  val insetBorder = if (isDark) Color(0x404B3B84) else MaterialTheme.colorScheme.outlineVariant
  val dividerColor = if (isDark) WorkflowDividerDark else MaterialTheme.colorScheme.outlineVariant

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = bottomPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Surface(
      modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
      shape = RoundedCornerShape(24.dp),
      color = cardBg,
      border = BorderStroke(1.2.dp, borderBrush),
      shadowElevation = 12.dp,
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        aboveComposerContent()

        // Top Row: Select Trigger v  |  Select Action v
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(modifier = Modifier.weight(1f)) {
            ComposerSelectorPill(
              label = selectedTrigger ?: "Select Trigger",
              hasValue = selectedTrigger != null,
              isDark = isDark,
              bgColor = pillBg,
              borderColor = pillBorder,
              onClick = { onToggleTriggerMenu(true) },
              modifier = Modifier.fillMaxWidth().testTag("workflow_select_trigger"),
            )
            DropdownMenu(
              expanded = showTriggerMenu,
              onDismissRequest = { onToggleTriggerMenu(false) },
            ) {
              workflowTriggerChoices.forEach { trigger ->
                DropdownMenuItem(
                  text = { Text(trigger) },
                  trailingIcon = {
                    if (selectedTrigger == trigger) {
                      Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                    }
                  },
                  onClick = {
                    onSelectTrigger(trigger)
                    onToggleTriggerMenu(false)
                  },
                )
              }
              if (selectedTrigger != null) {
                DropdownMenuItem(
                  text = { Text("Clear Trigger") },
                  leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                  onClick = {
                    onSelectTrigger(null)
                    onToggleTriggerMenu(false)
                  },
                )
              }
            }
          }

          Box(modifier = Modifier.width(1.dp).height(20.dp).background(dividerColor))

          Box(modifier = Modifier.weight(1f)) {
            ComposerSelectorPill(
              label = selectedAction ?: "Select Action",
              hasValue = selectedAction != null,
              isDark = isDark,
              bgColor = pillBg,
              borderColor = pillBorder,
              onClick = { onToggleActionMenu(true) },
              modifier = Modifier.fillMaxWidth().testTag("workflow_select_action"),
            )
            DropdownMenu(
              expanded = showActionMenu,
              onDismissRequest = { onToggleActionMenu(false) },
            ) {
              workflowActionChoices.forEach { action ->
                DropdownMenuItem(
                  text = { Text(action) },
                  trailingIcon = {
                    if (selectedAction == action) {
                      Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                    }
                  },
                  onClick = {
                    onSelectAction(action)
                    onToggleActionMenu(false)
                  },
                )
              }
              if (selectedAction != null) {
                DropdownMenuItem(
                  text = { Text("Clear Action") },
                  leadingIcon = { Icon(Icons.Default.Close, contentDescription = null) },
                  onClick = {
                    onSelectAction(null)
                    onToggleActionMenu(false)
                  },
                )
              }
            }
          }
        }

        mentionPopupContent()

        // Bottom Row: [Mic Circle]  [ Describe your workflow...  |  [Enhance]  [Send Gradient] ]
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          // Microphone Glass Button
          Surface(
            onClick = onMicClick,
            shape = CircleShape,
            color = if (isVoiceListening) WorkflowCosmicViolet.copy(alpha = 0.35f) else insetBg,
            border = BorderStroke(1.dp, if (isVoiceListening) WorkflowVioletBright else pillBorder),
            modifier = Modifier.size(48.dp).testTag("composer_mic_button"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Voice workflow input",
                tint = if (isDark) Color(0xFFE9E2FF) else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp),
              )
            }
          }

          // Input + AI Enhance + Generate Container
          Surface(
            shape = RoundedCornerShape(24.dp),
            color = insetBg,
            border = BorderStroke(1.dp, insetBorder),
            modifier = Modifier.weight(1f),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier = Modifier.weight(1f).padding(vertical = 10.dp),
                contentAlignment = Alignment.CenterStart,
              ) {
                if (promptDraft.text.isEmpty()) {
                  Text(
                    text = "Describe your workflow...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isDark) WorkflowHintLavender else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                BasicTextField(
                  value = promptDraft,
                  onValueChange = onPromptChange,
                  textStyle =
                    MaterialTheme.typography.bodyMedium.copy(
                      color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                      fontSize = 14.sp,
                    ),
                  maxLines = 3,
                  cursorBrush = SolidColor(if (isDark) WorkflowVioletBright else MaterialTheme.colorScheme.primary),
                  modifier = Modifier.fillMaxWidth().testTag("ai_composer_input"),
                )
              }

              Box(modifier = Modifier.width(1.dp).height(20.dp).background(dividerColor))

              // AI Enhance Wand Icon
              IconButton(
                onClick = onEnhanceClick,
                enabled = !isEnhancingPrompt,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("composer_enhance_button"),
              ) {
                if (isEnhancingPrompt) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                  Icon(
                    imageVector = Icons.Default.AutoFixHigh,
                    contentDescription = "Enhance workflow prompt with AI",
                    tint = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              // Gradient Generate Circle Button
              val genBrush =
                if (canGenerate && !isGeneratingWorkflow) {
                  Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFF6D28D9)))
                } else {
                  val dim = if (isDark) Color(0x527C3AED) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                  Brush.horizontalGradient(listOf(dim, dim))
                }
              Box(
                modifier =
                  Modifier
                    .size(48.dp)
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clip(CircleShape)
                    .background(genBrush, CircleShape)
                    .then(
                      if (canGenerate && !isGeneratingWorkflow) {
                        Modifier.border(
                          1.dp,
                          Brush.verticalGradient(listOf(Color(0x99F5D0FE), Color(0x44A855F7))),
                          CircleShape,
                        )
                      } else {
                        Modifier
                      }
                    )
                    .clickable(enabled = canGenerate && !isGeneratingWorkflow, role = Role.Button, onClick = onGenerateClick)
                    .testTag("composer_send_button"),
                contentAlignment = Alignment.Center,
              ) {
                if (isGeneratingWorkflow) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White,
                  )
                } else {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Generate Workflow",
                    tint = Color.White.copy(alpha = if (canGenerate) 1f else 0.65f),
                    modifier = Modifier.size(19.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ComposerSelectorPill(
  label: String,
  hasValue: Boolean,
  isDark: Boolean,
  bgColor: Color,
  borderColor: Color,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(50),
    color = bgColor,
    border = BorderStroke(1.dp, if (hasValue) WorkflowVioletBright else borderColor),
    modifier = modifier.defaultMinSize(minHeight = 48.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Default.Memory,
          contentDescription = null,
          tint = if (isDark) WorkflowMagentaGlow else MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(15.dp),
        )
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (hasValue) FontWeight.SemiBold else FontWeight.Medium),
          color =
            when {
              hasValue && isDark -> Color.White
              isDark -> WorkflowMutedLavender
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Icon(
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = null,
        tint = if (isDark) WorkflowMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(16.dp),
      )
    }
  }
}
