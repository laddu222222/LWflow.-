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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.model.AiModelConfig

private val CosmicDeepBg = Color(0xFF060213)
private val CosmicOrbViolet = Color(0xFF8B3DFF)
private val CosmicVioletBright = Color(0xFFA855F7)
private val CosmicMagentaGlow = Color(0xFFC084FC)
private val CosmicIndigoGradientEnd = Color(0xFF6D28D9)
private val CosmicGlassFillDark = Color(0xD6130D2B)
private val CosmicCardFillDark = Color(0xCC160F32)
private val CosmicInsetDark = Color(0xD90A061A)
private val CosmicBorderSoftDark = Color(0x52936BFF)
private val CosmicDividerDark = Color(0x475E49A8)
private val CosmicMutedLavender = Color(0xFFC4B8E8)
private val CosmicHintLavender = Color(0xFF8C82B0)

@Composable
fun AiChatCosmicBackdrop(
  isDark: Boolean,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier.fillMaxSize()) {
    if (isDark) {
      drawRect(color = CosmicDeepBg)
      // Ambient radial violet halo behind the hero section
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                CosmicOrbViolet.copy(alpha = 0.28f),
                CosmicIndigoGradientEnd.copy(alpha = 0.12f),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.50f, size.height * 0.34f),
            radius = size.width * 0.78f,
          ),
        center = Offset(size.width * 0.50f, size.height * 0.34f),
        radius = size.width * 0.78f,
      )
      // Top-right sweeping light ribbon
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                CosmicVioletBright.copy(alpha = 0.18f),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.88f, size.height * 0.10f),
            radius = size.width * 0.55f,
          ),
        center = Offset(size.width * 0.88f, size.height * 0.10f),
        radius = size.width * 0.55f,
      )
      // Sweeping diagonal cosmic arc (mid hero)
      val heroArc =
        Path().apply {
          moveTo(-size.width * 0.1f, size.height * 0.43f)
          cubicTo(
            size.width * 0.28f,
            size.height * 0.38f,
            size.width * 0.72f,
            size.height * 0.27f,
            size.width * 1.15f,
            size.height * 0.16f,
          )
        }
      drawPath(
        path = heroArc,
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                CosmicVioletBright.copy(alpha = 0.24f),
                CosmicMagentaGlow.copy(alpha = 0.32f),
                Color.Transparent,
              ),
          ),
        style = Stroke(width = 48f, cap = StrokeCap.Round),
      )
      drawPath(
        path = heroArc,
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                Color(0xFFE9D5FF).copy(alpha = 0.30f),
                Color.Transparent,
              ),
          ),
        style = Stroke(width = 3f, cap = StrokeCap.Round),
      )

      // Lower ambient aurora behind composer
      drawCircle(
        brush =
          Brush.radialGradient(
            colors =
              listOf(
                CosmicOrbViolet.copy(alpha = 0.20f),
                Color.Transparent,
              ),
            center = Offset(size.width * 0.50f, size.height * 0.80f),
            radius = size.width * 0.65f,
          ),
        center = Offset(size.width * 0.50f, size.height * 0.80f),
        radius = size.width * 0.65f,
      )
      val lowerArc =
        Path().apply {
          moveTo(-size.width * 0.08f, size.height * 0.76f)
          cubicTo(
            size.width * 0.35f,
            size.height * 0.64f,
            size.width * 0.75f,
            size.height * 0.66f,
            size.width * 1.12f,
            size.height * 0.76f,
          )
        }
      drawPath(
        path = lowerArc,
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color.Transparent,
                CosmicVioletBright.copy(alpha = 0.16f),
                Color.Transparent,
              ),
          ),
        style = Stroke(width = 36f, cap = StrokeCap.Round),
      )
    } else {
      drawRect(color = Color(0xFFF6F5FC))
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0x227C3AED), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.30f),
            radius = size.width * 0.70f,
          ),
        center = Offset(size.width * 0.5f, size.height * 0.30f),
        radius = size.width * 0.70f,
      )
    }
  }
}

@Composable
fun AiChatModernTopHeader(
  isDark: Boolean,
  subtitle: String,
  isPrimaryTab: Boolean,
  showChatActions: Boolean,
  onBack: (() -> Unit)?,
  onOpenHistory: (() -> Unit)?,
  onNewChat: () -> Unit,
  showToolsMenu: Boolean,
  onToggleToolsMenu: (Boolean) -> Unit,
  onOpenWorkflowCreator: (() -> Unit)?,
  onOpenModels: () -> Unit,
  onOpenAiAgents: (() -> Unit)?,
  onOpenPromptEnhancer: (() -> Unit)?,
  onOpenWorkspaceHub: (() -> Unit)?,
  onOpenMcpHub: (() -> Unit)?,
  onOpenMediaStudio: (() -> Unit)?,
  onOpenExecutionAssistant: (() -> Unit)?,
  onOpenFieldAssistant: (() -> Unit)?,
  onOpenUsageAnalytics: (() -> Unit)?,
  onOpenAiPreferences: (() -> Unit)?,
  modifier: Modifier = Modifier,
) {
  val titleColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
  val subtitleColor = if (isDark) CosmicMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant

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
      if (onBack != null && !isPrimaryTab) {
        GlassCircleIconButton(
          icon = Icons.AutoMirrored.Filled.ArrowBack,
          contentDescription = "Back",
          isDark = isDark,
          onClick = onBack,
        )
      }
      HeaderOrbBadge(modifier = Modifier.size(42.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "LWflow",
          style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
          color = titleColor,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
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
      if (showChatActions && onOpenHistory != null) {
        GlassCircleIconButton(
          icon = Icons.Default.History,
          contentDescription = "AI Chat History",
          isDark = isDark,
          onClick = onOpenHistory,
          modifier = Modifier.testTag("ai_chat_history_button"),
        )
      }
      if (showChatActions) {
        GlassCircleIconButton(
          icon = Icons.Default.EditNote,
          contentDescription = "New AI Chat",
          isDark = isDark,
          onClick = onNewChat,
          modifier = Modifier.testTag("ai_chat_clear_button"),
        )
      }
      Box {
        GlassCircleIconButton(
          icon = Icons.Default.MoreVert,
          contentDescription = "More AI options",
          isDark = isDark,
          onClick = { onToggleToolsMenu(true) },
          modifier = Modifier.testTag("ai_chat_more_button"),
        )
        DropdownMenu(
          expanded = showToolsMenu,
          onDismissRequest = { onToggleToolsMenu(false) },
        ) {
          if (onOpenWorkflowCreator != null) {
            DropdownMenuItem(
              text = { Text("Workflow AI Creator") },
              leadingIcon = { Icon(Icons.Default.AccountTree, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenWorkflowCreator()
              },
            )
          }
          DropdownMenuItem(
            text = { Text("AI Models & Providers") },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            onClick = {
              onToggleToolsMenu(false)
              onOpenModels()
            },
          )
          if (onOpenAiAgents != null) {
            DropdownMenuItem(
              text = { Text("AI Agents") },
              leadingIcon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenAiAgents()
              },
            )
          }
          if (onOpenWorkspaceHub != null) {
            DropdownMenuItem(
              text = { Text("Workspace Hub") },
              leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenWorkspaceHub()
              },
            )
          }
          if (onOpenPromptEnhancer != null) {
            DropdownMenuItem(
              text = { Text("Prompt Enhancer") },
              leadingIcon = { Icon(Icons.Default.AutoFixHigh, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenPromptEnhancer()
              },
            )
          }
          if (onOpenMcpHub != null) {
            DropdownMenuItem(
              text = { Text("MCP Tool Hub") },
              leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenMcpHub()
              },
            )
          }
          if (onOpenMediaStudio != null) {
            DropdownMenuItem(
              text = { Text("AI Media Studio") },
              leadingIcon = { Icon(Icons.Default.Movie, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenMediaStudio()
              },
            )
          }
          if (onOpenExecutionAssistant != null) {
            DropdownMenuItem(
              text = { Text("Execution Assistant") },
              leadingIcon = { Icon(Icons.Default.Bolt, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenExecutionAssistant()
              },
            )
          }
          if (onOpenFieldAssistant != null) {
            DropdownMenuItem(
              text = { Text("Field Assistant") },
              leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenFieldAssistant()
              },
            )
          }
          if (onOpenUsageAnalytics != null) {
            DropdownMenuItem(
              text = { Text("Usage Analytics") },
              leadingIcon = { Icon(Icons.Default.Analytics, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenUsageAnalytics()
              },
            )
          }
          if (onOpenAiPreferences != null) {
            DropdownMenuItem(
              text = { Text("AI Preferences") },
              leadingIcon = { Icon(Icons.Default.Settings, contentDescription = null) },
              onClick = {
                onToggleToolsMenu(false)
                onOpenAiPreferences()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun GlassCircleIconButton(
  icon: ImageVector,
  contentDescription: String,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bg = if (isDark) Color(0xBA150F2E) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
  val border = if (isDark) CosmicBorderSoftDark else MaterialTheme.colorScheme.outlineVariant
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
private fun HeaderOrbBadge(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val radius = size.minDimension / 2f
    val center = Offset(size.width / 2f, size.height / 2f)

    // Outer ambient violet aura
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(CosmicVioletBright.copy(alpha = 0.65f), Color.Transparent),
          center = center,
          radius = radius * 1.15f,
        ),
      center = center,
      radius = radius * 1.15f,
    )
    // Glossy sphere body
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color(0xFF6B21A8),
              Color(0xFF3B0764),
              Color(0xFF1A0736),
            ),
          center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
          radius = radius * 0.92f,
        ),
      center = center,
      radius = radius * 0.88f,
    )
    // Crisp glowing rim
    drawCircle(
      brush =
        Brush.linearGradient(
          colors = listOf(Color(0xFFF3E8FF), CosmicVioletBright, Color(0xFF6D28D9)),
        ),
      center = center,
      radius = radius * 0.88f,
      style = Stroke(width = radius * 0.09f),
    )
    // Dual 4-point sparkles
    drawFourPointStar(
      center = Offset(center.x - radius * 0.10f, center.y + radius * 0.04f),
      outerRadius = radius * 0.42f,
      color = Color.White,
    )
    drawFourPointStar(
      center = Offset(center.x + radius * 0.30f, center.y - radius * 0.28f),
      outerRadius = radius * 0.17f,
      color = Color(0xFFE9D5FF),
    )
  }
}

@Composable
fun AiChatModePillSwitcher(
  selectedMode: AiAiTabMode,
  isDark: Boolean,
  onSelectMode: (AiAiTabMode) -> Unit,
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
      ModeSegmentPill(
        label = "AI Chat",
        icon = Icons.AutoMirrored.Filled.Chat,
        selected = selectedMode == AiAiTabMode.AI_CHAT,
        isDark = isDark,
        onClick = { onSelectMode(AiAiTabMode.AI_CHAT) },
        modifier = Modifier.weight(1f).testTag("ai_tab_ai_chat_button"),
      )
      ModeSegmentPill(
        label = "Workflow AI",
        icon = Icons.Default.AccountTree,
        selected = selectedMode == AiAiTabMode.WORKFLOW_AI,
        isDark = isDark,
        onClick = { onSelectMode(AiAiTabMode.WORKFLOW_AI) },
        modifier = Modifier.weight(1f).testTag("ai_tab_workflow_ai_button"),
      )
    }
  }
}

@Composable
private fun ModeSegmentPill(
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
      Brush.horizontalGradient(
        colors = listOf(Color(0xFF9333EA), Color(0xFF6D28D9)),
      )
    } else {
      val unselectedColor = if (isDark) Color(0x88140F2C) else Color.Transparent
      Brush.horizontalGradient(listOf(unselectedColor, unselectedColor))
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
              Brush.verticalGradient(listOf(Color(0x80F5D0FE), Color(0x40A855F7))),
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
fun AiChatHeroEmptyState(
  isDark: Boolean,
  onSummarizeEmails: () -> Unit,
  onUpcomingMeetings: () -> Unit,
  onSearchApps: () -> Unit,
  onAnalyzeDocument: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val headingColor = if (isDark) Color.White else MaterialTheme.colorScheme.onBackground
  val subheadingColor = if (isDark) CosmicMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 16.dp, vertical = 10.dp)
        .testTag("ai_chat_welcome_banner"),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.Center,
  ) {
    Spacer(Modifier.height(4.dp))
    CosmicHeroOrbCanvas(modifier = Modifier.size(152.dp))
    Spacer(Modifier.height(10.dp))
    Text(
      text = "Hello, I'm LWflow AI \uD83D\uDC4B",
      style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 23.sp),
      color = headingColor,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(4.dp))
    Text(
      text = "What would you like to get done today?",
      style = MaterialTheme.typography.bodyMedium,
      color = subheadingColor,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(20.dp))

    Column(
      modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        QuickActionGlassCard(
          title = "Summarize\nEmails",
          subtitle = "Get key points quickly",
          icon = Icons.Default.MailOutline,
          isDark = isDark,
          onClick = onSummarizeEmails,
          modifier = Modifier.weight(1f).testTag("quick_action_summarize_emails"),
        )
        QuickActionGlassCard(
          title = "Upcoming\nMeetings",
          subtitle = "Check your schedule",
          icon = Icons.Default.DateRange,
          isDark = isDark,
          onClick = onUpcomingMeetings,
          modifier = Modifier.weight(1f).testTag("quick_action_upcoming_meetings"),
        )
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        QuickActionGlassCard(
          title = "Search My Apps",
          subtitle = "Find anything fast",
          icon = Icons.Default.Search,
          isDark = isDark,
          onClick = onSearchApps,
          modifier = Modifier.weight(1f).testTag("quick_action_search_apps"),
        )
        QuickActionGlassCard(
          title = "Analyze Document",
          subtitle = "Get insights & summary",
          icon = Icons.Default.Description,
          isDark = isDark,
          onClick = onAnalyzeDocument,
          modifier = Modifier.weight(1f).testTag("quick_action_analyze_document"),
        )
      }
    }
    Spacer(Modifier.height(8.dp))
  }
}

@Composable
private fun CosmicHeroOrbCanvas(modifier: Modifier = Modifier) {
  val transition = rememberInfiniteTransition(label = "hero_orb_pulse")
  val pulse by
    transition.animateFloat(
      initialValue = 0.92f,
      targetValue = 1.06f,
      animationSpec = infiniteRepeatable(animation = tween(2600, easing = LinearEasing), repeatMode = RepeatMode.Reverse),
      label = "halo_scale",
    )

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val center = Offset(w / 2f, h / 2f)
    val orbRadius = size.minDimension * 0.34f

    // Deep cosmic radial aura
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              CosmicVioletBright.copy(alpha = 0.56f),
              CosmicOrbViolet.copy(alpha = 0.24f),
              Color.Transparent,
            ),
          center = center,
          radius = orbRadius * 1.95f * pulse,
        ),
      center = center,
      radius = orbRadius * 1.95f * pulse,
    )

    // Back half of tilted orbital ring
    rotate(degrees = -27f, pivot = center) {
      drawArc(
        brush =
          Brush.linearGradient(
            colors = listOf(CosmicMagentaGlow.copy(alpha = 0.20f), CosmicVioletBright.copy(alpha = 0.60f)),
          ),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - orbRadius * 1.48f, center.y - orbRadius * 0.44f),
        size = Size(orbRadius * 2.96f, orbRadius * 0.88f),
        style = Stroke(width = 2.6f, cap = StrokeCap.Round),
      )
    }

    // Translucent glossy violet sphere
    drawCircle(
      brush =
        Brush.radialGradient(
          colors =
            listOf(
              Color(0xFF9333EA).copy(alpha = 0.72f),
              Color(0xFF4C1D95).copy(alpha = 0.82f),
              Color(0xFF1F0845).copy(alpha = 0.94f),
            ),
          center = Offset(center.x - orbRadius * 0.22f, center.y - orbRadius * 0.22f),
          radius = orbRadius * 1.05f,
        ),
      center = center,
      radius = orbRadius,
    )
    // Bright sphere rim highlight
    drawCircle(
      brush =
        Brush.sweepGradient(
          colors =
            listOf(
              Color(0xFFF3E8FF).copy(alpha = 0.92f),
              CosmicVioletBright.copy(alpha = 0.80f),
              Color(0xFF6D28D9).copy(alpha = 0.55f),
              Color(0xFFF5D0FE).copy(alpha = 0.95f),
            ),
          center = center,
        ),
      center = center,
      radius = orbRadius,
      style = Stroke(width = 3.2f),
    )

    // Front half of tilted orbital ring (crosses in front of sphere)
    rotate(degrees = -27f, pivot = center) {
      drawArc(
        brush =
          Brush.linearGradient(
            colors =
              listOf(
                Color(0xFFF5D0FE).copy(alpha = 0.75f),
                CosmicVioletBright.copy(alpha = 0.95f),
                Color(0xFFF5D0FE).copy(alpha = 0.65f),
              ),
          ),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(center.x - orbRadius * 1.48f, center.y - orbRadius * 0.44f),
        size = Size(orbRadius * 2.96f, orbRadius * 0.88f),
        style = Stroke(width = 2.8f, cap = StrokeCap.Round),
      )
    }

    // Dual 4-point center stars
    drawFourPointStar(
      center = Offset(center.x - orbRadius * 0.08f, center.y + orbRadius * 0.06f),
      outerRadius = orbRadius * 0.44f,
      color = Color.White,
    )
    drawFourPointStar(
      center = Offset(center.x + orbRadius * 0.34f, center.y - orbRadius * 0.26f),
      outerRadius = orbRadius * 0.19f,
      color = Color(0xFFF5D0FE),
    )

    // Ambient micro-stars
    val stars =
      listOf(
        Triple(Offset(center.x - orbRadius * 1.55f, center.y - orbRadius * 0.65f), 2.5f, 0.75f),
        Triple(Offset(center.x + orbRadius * 1.45f, center.y + orbRadius * 0.40f), 3.0f, 0.80f),
        Triple(Offset(center.x + orbRadius * 1.15f, center.y - orbRadius * 1.15f), 2.4f, 0.70f),
        Triple(Offset(center.x - orbRadius * 1.25f, center.y + orbRadius * 0.92f), 2.2f, 0.65f),
        Triple(Offset(center.x + orbRadius * 0.60f, center.y + orbRadius * 1.32f), 2.0f, 0.55f),
      )
    stars.forEach { (pos, r, alpha) ->
      drawCircle(color = Color(0xFFE9D5FF).copy(alpha = alpha), radius = r, center = pos)
    }
  }
}

private fun DrawScope.drawFourPointStar(
  center: Offset,
  outerRadius: Float,
  color: Color,
) {
  val inner = outerRadius * 0.24f
  val path =
    Path().apply {
      moveTo(center.x, center.y - outerRadius)
      quadraticTo(center.x + inner * 0.55f, center.y - inner * 0.55f, center.x + outerRadius, center.y)
      quadraticTo(center.x + inner * 0.55f, center.y + inner * 0.55f, center.x, center.y + outerRadius)
      quadraticTo(center.x - inner * 0.55f, center.y + inner * 0.55f, center.x - outerRadius, center.y)
      quadraticTo(center.x - inner * 0.55f, center.y - inner * 0.55f, center.x, center.y - outerRadius)
      close()
    }
  drawPath(path = path, color = color)
}

@Composable
private fun QuickActionGlassCard(
  title: String,
  subtitle: String,
  icon: ImageVector,
  isDark: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardBg = if (isDark) CosmicCardFillDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
  val cardBorder =
    if (isDark) {
      Brush.linearGradient(listOf(Color(0x66A855F7), Color(0x336D28D9)))
    } else {
      Brush.linearGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }
  val iconTint = if (isDark) CosmicMagentaGlow else MaterialTheme.colorScheme.primary
  val titleColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface
  val subtitleColor = if (isDark) CosmicHintLavender else MaterialTheme.colorScheme.onSurfaceVariant

  Surface(
    onClick = onClick,
    modifier = modifier.defaultMinSize(minHeight = 84.dp),
    shape = RoundedCornerShape(18.dp),
    color = cardBg,
    border = BorderStroke(1.dp, cardBorder),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = iconTint,
        modifier = Modifier.size(22.dp),
      )
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, lineHeight = 17.sp),
          color = titleColor,
          maxLines = 2,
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
      Icon(
        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
        contentDescription = null,
        tint = if (isDark) CosmicMagentaGlow.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
    }
  }
}

@Composable
fun AiChatModernComposer(
  isDark: Boolean,
  input: String,
  onInputChange: (String) -> Unit,
  effectiveModelLabel: String,
  effectiveModelId: String,
  selectableModels: List<AiModelConfig>,
  showModelMenu: Boolean,
  onToggleModelMenu: (Boolean) -> Unit,
  onSelectModel: ((String) -> Unit)?,
  onOpenModels: () -> Unit,
  isSending: Boolean,
  isEnhancingPrompt: Boolean,
  canSend: Boolean,
  onVoiceClick: () -> Unit,
  onEnhanceClick: () -> Unit,
  onMentionClick: () -> Unit,
  onSendClick: () -> Unit,
  bottomPadding: Dp,
  footerLabel: String,
  attachContent: @Composable () -> Unit,
  aboveInputContent: @Composable ColumnScope.() -> Unit,
  mentionPopupContent: @Composable ColumnScope.() -> Unit,
  modifier: Modifier = Modifier,
) {
  val cardBg = if (isDark) CosmicGlassFillDark else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val borderBrush =
    if (isDark) {
      Brush.verticalGradient(
        listOf(Color(0x99C084FC), Color(0x557C3AED), Color(0x334C1D95)),
      )
    } else {
      Brush.verticalGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }
  val modelPillBg = if (isDark) Color(0xB81E173C) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
  val modelPillBorder = if (isDark) Color(0x528B5CF6) else MaterialTheme.colorScheme.outlineVariant
  val insetBg = if (isDark) CosmicInsetDark else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
  val insetBorder = if (isDark) Color(0x404B3B84) else MaterialTheme.colorScheme.outlineVariant
  val dividerColor = if (isDark) CosmicDividerDark else MaterialTheme.colorScheme.outlineVariant
  val toolbarIconTint = if (isDark) Color(0xFFD5CBEF) else MaterialTheme.colorScheme.onSurfaceVariant

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = bottomPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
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
        aboveInputContent()

        // AI Model Selector Pill matching reference top row
        Box {
          Surface(
            onClick = {
              if (onSelectModel != null && selectableModels.isNotEmpty()) onToggleModelMenu(true) else onOpenModels()
            },
            shape = RoundedCornerShape(50),
            color = modelPillBg,
            border = BorderStroke(1.dp, modelPillBorder),
            modifier = Modifier.defaultMinSize(minHeight = 40.dp).testTag("ai_chat_model_selector"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Memory,
                contentDescription = null,
                tint = if (isDark) CosmicMagentaGlow else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = "AI Model",
                style = MaterialTheme.typography.labelMedium,
                color = if (isDark) CosmicMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Box(
                modifier = Modifier.width(1.dp).height(14.dp).background(dividerColor),
              )
              Text(
                text = effectiveModelLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Icon(
                imageVector = Icons.Default.KeyboardArrowDown,
                contentDescription = "Choose AI model",
                tint = if (isDark) CosmicMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
              )
            }
          }

          if (onSelectModel != null) {
            DropdownMenu(
              expanded = showModelMenu,
              onDismissRequest = { onToggleModelMenu(false) },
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
                    onToggleModelMenu(false)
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
                  onToggleModelMenu(false)
                  onOpenModels()
                },
              )
            }
          }
        }

        // Inset Message Text Field
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = insetBg,
          border = BorderStroke(1.dp, insetBorder),
          modifier = Modifier.fillMaxWidth(),
        ) {
          TextField(
            value = input,
            onValueChange = onInputChange,
            placeholder = {
              Text(
                text = "Message LWflow AI...",
                color = if (isDark) CosmicHintLavender else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            },
            minLines = 1,
            maxLines = 4,
            colors =
              TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                focusedTextColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = if (isDark) Color.White else MaterialTheme.colorScheme.onSurface,
              ),
            modifier = Modifier.fillMaxWidth().testTag("ai_chat_input"),
          )
        }

        mentionPopupContent()

        // Bottom Toolbar: Mic | Attach (+) | Enhance Sparkles | Mention (@)   [Send Pill]
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(
              onClick = onVoiceClick,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_mic_button"),
            ) {
              Icon(
                imageVector = Icons.Default.Mic,
                contentDescription = "Voice input",
                tint = toolbarIconTint,
              )
            }
            ToolbarDivider(dividerColor)
            attachContent()
            ToolbarDivider(dividerColor)
            IconButton(
              onClick = onEnhanceClick,
              enabled = !isEnhancingPrompt,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_enhance_button"),
            ) {
              if (isEnhancingPrompt) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
              } else {
                Icon(
                  imageVector = Icons.Default.AutoAwesome,
                  contentDescription = "Enhance prompt",
                  tint = if (isDark) CosmicMagentaGlow else MaterialTheme.colorScheme.primary,
                )
              }
            }
            ToolbarDivider(dividerColor)
            IconButton(
              onClick = onMentionClick,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("ai_chat_mention_button"),
            ) {
              Icon(
                imageVector = Icons.Default.AlternateEmail,
                contentDescription = "Mention connected plugin",
                tint = toolbarIconTint,
              )
            }
            ToolbarDivider(dividerColor)
          }

          Spacer(Modifier.width(8.dp))

          // Gradient Send Pill Button
          val sendShape = RoundedCornerShape(16.dp)
          val sendBrush =
            if (canSend && !isSending) {
              Brush.horizontalGradient(listOf(Color(0xFF9333EA), Color(0xFF6D28D9)))
            } else {
              val dim = if (isDark) Color(0x4D7C3AED) else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
              Brush.horizontalGradient(listOf(dim, dim))
            }
          Box(
            modifier =
              Modifier
                .defaultMinSize(minWidth = 62.dp, minHeight = 48.dp)
                .clip(sendShape)
                .background(sendBrush, sendShape)
                .then(
                  if (canSend && !isSending) {
                    Modifier.border(
                      1.dp,
                      Brush.verticalGradient(listOf(Color(0x88F5D0FE), Color(0x44A855F7))),
                      sendShape,
                    )
                  } else {
                    Modifier
                  }
                )
                .clickable(enabled = canSend && !isSending, role = Role.Button, onClick = onSendClick)
                .padding(horizontal = 18.dp, vertical = 10.dp)
                .testTag("ai_chat_send_button"),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = "Send message",
              tint = Color.White.copy(alpha = if (canSend && !isSending) 1f else 0.6f),
              modifier = Modifier.size(20.dp),
            )
          }
        }
      }
    }

    // "Powered by Gemini" footer caption
    Row(
      horizontalArrangement = Arrangement.spacedBy(5.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.Bolt,
        contentDescription = null,
        tint = if (isDark) CosmicVioletBright else MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(14.dp),
      )
      Text(
        text = footerLabel,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
        color = if (isDark) CosmicMutedLavender else MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun ToolbarDivider(color: Color) {
  Box(
    modifier =
      Modifier
        .width(1.dp)
        .height(20.dp)
        .background(color),
  )
}
