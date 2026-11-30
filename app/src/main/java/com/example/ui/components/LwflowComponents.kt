package com.example.ui.components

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
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Http
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SettingsEthernet
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Transform
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.ExecutionMode
import com.example.domain.model.ExecutionStatus
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.WorkflowStatus
import com.example.ui.PrimaryTab
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.AmberWarningContainer
import com.example.ui.theme.CodeSurfaceDark
import com.example.ui.theme.CodeTextLight
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassMidnightBottom
import com.example.ui.theme.GlassMidnightMid
import com.example.ui.theme.GlassMidnightTop
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.OnAmberWarningContainer

enum class PillTone {
  NEUTRAL,
  PRIMARY,
  SUCCESS,
  WARNING,
  ERROR,
  VIOLET,
}

@Composable
fun isDarkSurfaceTheme(): Boolean = MaterialTheme.colorScheme.background.red < 0.2f

@Composable
fun LwflowGlassCanvas(
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val bgBrush =
    if (isDark) {
      Brush.verticalGradient(
        colors = listOf(GlassMidnightTop, GlassMidnightMid, GlassMidnightBottom),
      )
    } else {
      Brush.verticalGradient(
        colors =
          listOf(
            MaterialTheme.colorScheme.background,
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            MaterialTheme.colorScheme.background,
          ),
      )
    }

  Box(modifier = modifier.fillMaxSize().background(bgBrush)) {
    if (isDark) {
      Canvas(modifier = Modifier.fillMaxSize()) {
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(NeonViolet.copy(alpha = 0.14f), Color.Transparent),
              center = Offset(size.width * 0.14f, size.height * 0.08f),
              radius = size.width * 0.72f,
            ),
          radius = size.width * 0.72f,
          center = Offset(size.width * 0.14f, size.height * 0.08f),
        )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(ElectricBlue.copy(alpha = 0.12f), Color.Transparent),
              center = Offset(size.width * 0.88f, size.height * 0.42f),
              radius = size.width * 0.65f,
            ),
          radius = size.width * 0.65f,
          center = Offset(size.width * 0.88f, size.height * 0.42f),
        )
      }
    }
    content()
  }
}

@Composable
fun LwflowGlassCard(
  modifier: Modifier = Modifier,
  highlightBorder: Boolean = false,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val containerColor =
    if (isDark) GlassPanelTranslucentDark
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
  val borderColor =
    when {
      highlightBorder -> NeonViolet.copy(alpha = 0.55f)
      isDark -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
      else -> MaterialTheme.colorScheme.outlineVariant
    }
  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier,
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(content = content)
    }
  } else {
    Card(
      modifier = modifier,
      shape = RoundedCornerShape(20.dp),
      colors = CardDefaults.cardColors(containerColor = containerColor),
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(content = content)
    }
  }
}

@Composable
fun PrimaryGradientButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  content: @Composable () -> Unit,
) {
  val gradient =
    if (enabled) {
      Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue))
    } else {
      Brush.horizontalGradient(
        listOf(
          MaterialTheme.colorScheme.surfaceVariant,
          MaterialTheme.colorScheme.surfaceVariant,
        )
      )
    }
  Button(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = 48.dp),
    shape = RoundedCornerShape(16.dp),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = Color.Transparent,
        contentColor = Color.White,
        disabledContainerColor = Color.Transparent,
        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
      ),
    contentPadding = PaddingValues(0.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .defaultMinSize(minHeight = 48.dp)
          .background(gradient, RoundedCornerShape(16.dp))
          .padding(horizontal = 18.dp, vertical = 12.dp),
      contentAlignment = Alignment.Center,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        content()
      }
    }
  }
}

@Composable
fun FloatingGlassBottomBar(
  tabs: List<PrimaryTab>,
  currentRoute: String?,
  onSelectTab: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isDark = isDarkSurfaceTheme()
  val navInsets = WindowInsets.navigationBars.asPaddingValues()
  val barBg =
    if (isDark) Color(0xEB0B1228) else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val barBorder =
    if (isDark) {
      Brush.horizontalGradient(listOf(NeonViolet.copy(alpha = 0.45f), ElectricBlue.copy(alpha = 0.45f)))
    } else {
      Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.outlineVariant, MaterialTheme.colorScheme.outlineVariant))
    }

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .padding(
          start = 12.dp,
          end = 12.dp,
          bottom = navInsets.calculateBottomPadding() + 8.dp,
          top = 4.dp,
        ),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      modifier =
        Modifier.fillMaxWidth()
          .border(1.dp, barBorder, RoundedCornerShape(24.dp)),
      shape = RoundedCornerShape(24.dp),
      color = barBg,
      tonalElevation = 8.dp,
      shadowElevation = 14.dp,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tabs.forEach { tab ->
          val selected = currentRoute == tab.route
          val activeBg =
            if (selected) {
              Brush.horizontalGradient(
                listOf(NeonViolet.copy(alpha = 0.28f), ElectricBlue.copy(alpha = 0.24f))
              )
            } else {
              Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
            }
          val itemTint =
            when {
              selected && isDark -> NeonCyan
              selected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
          Box(
            modifier =
              Modifier.weight(1f)
                .defaultMinSize(minHeight = 52.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(activeBg)
                .clickable(role = Role.Tab, onClick = { onSelectTab(tab.route) })
                .testTag("nav_tab_${tab.route}"),
            contentAlignment = Alignment.Center,
          ) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.Center,
              modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            ) {
              Icon(
                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                contentDescription = tab.contentDescription,
                tint = itemTint,
                modifier = Modifier.size(21.dp),
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = itemTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun LoadingSkeletonCard(
  modifier: Modifier = Modifier,
  height: Dp = 92.dp,
) {
  val transition = rememberInfiniteTransition(label = "skeleton_pulse")
  val alpha by
    transition.animateFloat(
      initialValue = 0.22f,
      targetValue = 0.48f,
      animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
      label = "skeleton_alpha",
    )
  Surface(
    modifier = modifier.fillMaxWidth().height(height),
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
  ) {}
}

@Composable
fun LwflowBrandMark(modifier: Modifier = Modifier, size: Dp = 40.dp) {
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.linearGradient(listOf(NeonViolet, ElectricBlue))),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size * 0.68f)) {
      val w = this.size.width
      val h = this.size.height
      drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(w * 0.2f, h * 0.28f),
        end = Offset(w * 0.52f, h * 0.5f),
        strokeWidth = w * 0.1f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(w * 0.52f, h * 0.5f),
        end = Offset(w * 0.82f, h * 0.28f),
        strokeWidth = w * 0.1f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White.copy(alpha = 0.85f),
        start = Offset(w * 0.52f, h * 0.5f),
        end = Offset(w * 0.82f, h * 0.72f),
        strokeWidth = w * 0.1f,
        cap = StrokeCap.Round,
      )
      drawCircle(Color.White, radius = w * 0.13f, center = Offset(w * 0.2f, h * 0.28f))
      drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.52f, h * 0.5f))
      drawCircle(NeonCyan, radius = w * 0.13f, center = Offset(w * 0.82f, h * 0.28f))
      drawCircle(Color(0xFFC4B5FD), radius = w * 0.12f, center = Offset(w * 0.82f, h * 0.72f))
    }
  }
}

@Composable
fun OfflineStatusBanner(
  isOnline: Boolean,
  isCloudBacked: Boolean,
  modifier: Modifier = Modifier,
) {
  if (isOnline && isCloudBacked) return
  val text =
    when {
      !isCloudBacked && !isOnline -> "Guest Local Mode • Network offline; workflows run locally."
      !isCloudBacked -> "Guest Local Mode • Workflows, HTTPS, MCP & AI active locally. Sign in inside Settings to sync."
      else -> "Offline • Cached workflows visible; live HTTP/AI calls require connectivity."
    }
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = AmberWarningContainer.copy(alpha = if (isDarkSurfaceTheme()) 0.18f else 1f),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, AmberWarning.copy(alpha = 0.45f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.CloudOff,
        contentDescription = "Connection state",
        tint = if (isDarkSurfaceTheme()) Color(0xFFFBBF24) else OnAmberWarningContainer,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(10.dp))
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = if (isDarkSurfaceTheme()) Color(0xFFFDE68A) else OnAmberWarningContainer,
      )
    }
  }
}

@Composable
fun StatusPill(
  label: String,
  tone: PillTone = PillTone.NEUTRAL,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) =
    when (tone) {
      PillTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
      PillTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
      PillTone.SUCCESS -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
      PillTone.WARNING ->
        if (isDarkSurfaceTheme()) Color(0xFF422006) to Color(0xFFFCD34D)
        else AmberWarningContainer to OnAmberWarningContainer
      PillTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
      PillTone.VIOLET -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    }
  Surface(
    modifier = modifier,
    color = bg,
    shape = RoundedCornerShape(8.dp),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

fun WorkflowStatus.pillTone(): PillTone =
  when (this) {
    WorkflowStatus.ACTIVE -> PillTone.SUCCESS
    WorkflowStatus.DRAFT -> PillTone.PRIMARY
    WorkflowStatus.INACTIVE -> PillTone.WARNING
    WorkflowStatus.ARCHIVED -> PillTone.NEUTRAL
  }

fun ExecutionStatus.pillTone(): PillTone =
  when (this) {
    ExecutionStatus.SUCCEEDED -> PillTone.SUCCESS
    ExecutionStatus.FAILED -> PillTone.ERROR
    ExecutionStatus.RUNNING -> PillTone.PRIMARY
    ExecutionStatus.WAITING -> PillTone.WARNING
    ExecutionStatus.CANCELLED -> PillTone.NEUTRAL
  }

fun ExecutionMode.pillTone(): PillTone =
  when (this) {
    ExecutionMode.LIVE -> PillTone.SUCCESS
    ExecutionMode.TEST_PREVIEW -> PillTone.WARNING
    ExecutionMode.AGENT_RUN -> PillTone.VIOLET
  }

fun WorkflowNodeType.icon(): ImageVector =
  when (this) {
    WorkflowNodeType.TRIGGER_MANUAL -> Icons.Default.PlayArrow
    WorkflowNodeType.TRIGGER_WEBHOOK -> Icons.Default.Webhook
    WorkflowNodeType.TRIGGER_SCHEDULE -> Icons.Default.Schedule
    WorkflowNodeType.TRIGGER_APP_EVENT -> Icons.Default.Bolt
    WorkflowNodeType.TRIGGER_POLLING -> Icons.Default.Sync
    WorkflowNodeType.ACTION_HTTP -> Icons.Default.Http
    WorkflowNodeType.ACTION_APP -> Icons.Default.SettingsEthernet
    WorkflowNodeType.LOGIC_IF -> Icons.AutoMirrored.Filled.CallSplit
    WorkflowNodeType.LOGIC_SWITCH -> Icons.Default.AccountTree
    WorkflowNodeType.LOGIC_MERGE -> Icons.AutoMirrored.Filled.MergeType
    WorkflowNodeType.LOGIC_LOOP -> Icons.Default.Loop
    WorkflowNodeType.LOGIC_WAIT -> Icons.Default.HourglassTop
    WorkflowNodeType.DATA_FILTER -> Icons.Default.FilterAlt
    WorkflowNodeType.DATA_TRANSFORM -> Icons.Default.Transform
    WorkflowNodeType.AI_MODEL, WorkflowNodeType.AI_AGENT -> Icons.Default.AutoAwesome
    WorkflowNodeType.MCP_TOOL -> Icons.Default.Hub
    WorkflowNodeType.CUSTOM_CODE -> Icons.Default.Code
    WorkflowNodeType.SUB_WORKFLOW -> Icons.Default.AccountTree
    WorkflowNodeType.ERROR_HANDLER -> Icons.Default.WarningAmber
  }

@Composable
fun WorkflowNodeType.accentColor(): Color =
  when {
    isTrigger -> MaterialTheme.colorScheme.secondary
    this == WorkflowNodeType.AI_MODEL || this == WorkflowNodeType.AI_AGENT || this == WorkflowNodeType.MCP_TOOL ->
      MaterialTheme.colorScheme.tertiary
    this == WorkflowNodeType.ERROR_HANDLER -> AmberWarning
    else -> MaterialTheme.colorScheme.primary
  }

@Composable
fun MetricTile(
  label: String,
  value: String,
  icon: ImageVector,
  tone: PillTone = PillTone.PRIMARY,
  modifier: Modifier = Modifier,
) {
  val iconTint =
    when (tone) {
      PillTone.SUCCESS -> MaterialTheme.colorScheme.secondary
      PillTone.ERROR -> MaterialTheme.colorScheme.error
      PillTone.WARNING -> AmberWarning
      PillTone.VIOLET -> MaterialTheme.colorScheme.tertiary
      else -> MaterialTheme.colorScheme.primary
    }
  LwflowGlassCard(modifier = modifier) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = label,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = iconTint,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
      )
    }
  }
}

@Composable
fun JsonCodeBlock(
  title: String,
  code: String,
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = CodeSurfaceDark,
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.25f)),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall,
          color = NeonCyan,
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = {
            clipboard.setText(AnnotatedString(code))
            onCopied()
          },
          modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("copy_payload_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy payload",
            tint = CodeTextLight,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Copy", color = CodeTextLight, style = MaterialTheme.typography.labelSmall)
        }
      }
      Spacer(Modifier.height(4.dp))
      Text(
        text = code.ifBlank { "{}" },
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
        color = CodeTextLight,
      )
    }
  }
}

@Composable
fun EmptyStateCard(
  icon: ImageVector,
  title: String,
  message: String,
  actionLabel: String? = null,
  onAction: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(24.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(14.dp))
        OutlinedButton(
          onClick = onAction,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text(actionLabel)
        }
      }
    }
  }
}

@Composable
fun ErrorStateCard(
  message: String,
  onRetry: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.errorContainer,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Default.ErrorOutline,
          contentDescription = "Error",
          tint = MaterialTheme.colorScheme.onErrorContainer,
        )
        Spacer(Modifier.width(8.dp))
        Text(
          text = message,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.weight(1f),
        )
      }
      if (onRetry != null) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
          onClick = onRetry,
          modifier = Modifier.defaultMinSize(minHeight = 48.dp),
        ) {
          Text("Retry")
        }
      }
    }
  }
}
