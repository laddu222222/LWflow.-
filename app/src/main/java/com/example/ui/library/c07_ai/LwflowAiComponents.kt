package com.example.ui.library.ai

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AssistChip
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.buttons.LwflowIconActionButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant

/**
 * Category 07 — AI Components
 * Chat Bubble, Streaming Output, Model Selector Card, Token Usage Meter,
 * Prompt Suggestions Bar, Tool Execution Card, Memory/MCP Status Pill, Response Feedback Bar,
 * and Reusable AI Composer Bar.
 */

@Composable
fun LwflowAiMessageBubble(
  text: String,
  isUser: Boolean,
  modifier: Modifier = Modifier,
  modelLabel: String? = null,
  isStreaming: Boolean = false,
  isError: Boolean = false,
  onCopy: (() -> Unit)? = null,
  onFeedback: ((positive: Boolean) -> Unit)? = null,
) {
  val alignment = if (isUser) Alignment.End else Alignment.Start
  val container =
    when {
      isError -> MaterialTheme.colorScheme.errorContainer
      isUser -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
      else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    }
  val border =
    when {
      isError -> BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f))
      isUser -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
      else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    }

  Column(modifier = modifier.fillMaxWidth(), horizontalAlignment = alignment) {
    Surface(
      shape = MaterialTheme.shapes.large,
      color = container,
      border = border,
      modifier = Modifier.fillMaxWidth(0.92f),
    ) {
      Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (!isUser && (!modelLabel.isNullOrBlank() || isStreaming)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LwflowIcon(icon = LwflowIcons.Sparkles, contentDescription = null, size = LwflowIconSize.XS, tint = MaterialTheme.colorScheme.primary)
            Text(modelLabel.orEmpty().ifBlank { "AI Assistant" }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            if (isStreaming) {
              LwflowStreamingCursor()
            }
          }
        }
        Text(
          text = text,
          style = MaterialTheme.typography.bodyMedium,
          color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
        )
        if (!isUser && !isStreaming && (onCopy != null || onFeedback != null)) {
          Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            onCopy?.let { cb ->
              IconButton(onClick = cb, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                LwflowIcon(icon = LwflowIcons.Copy, contentDescription = "Copy AI response", size = LwflowIconSize.SM)
              }
            }
            onFeedback?.let { fb ->
              IconButton(onClick = { fb(true) }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                LwflowIcon(icon = LwflowIcons.ThumbsUp, contentDescription = "Helpful response", size = LwflowIconSize.SM)
              }
              IconButton(onClick = { fb(false) }, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                LwflowIcon(icon = LwflowIcons.ThumbsDown, contentDescription = "Unhelpful response", size = LwflowIconSize.SM)
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun LwflowStreamingCursor(modifier: Modifier = Modifier) {
  val trans = rememberInfiniteTransition(label = "stream_cursor")
  val alpha by
    trans.animateFloat(
      initialValue = 0.2f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(500), RepeatMode.Reverse),
      label = "cursor_alpha",
    )
  Text(
    text = "● Streaming",
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.secondary,
    modifier = modifier.alpha(alpha),
  )
}

@Composable
fun LwflowAiComposer(
  value: String,
  onValueChange: (String) -> Unit,
  onSend: () -> Unit,
  isSending: Boolean = false,
  placeholder: String = "Message AI or @mention plugin...",
  onAttachClick: (() -> Unit)? = null,
  onEnhancePrompt: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = true) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (onAttachClick != null) {
        LwflowIconActionButton(
          icon = LwflowIcons.Paperclip,
          contentDescription = "Attach file",
          onClick = onAttachClick,
        )
      }
      if (onEnhancePrompt != null) {
        LwflowIconActionButton(
          icon = LwflowIcons.Wand2,
          contentDescription = "Enhance prompt",
          onClick = onEnhancePrompt,
        )
      }
      OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        maxLines = 4,
        modifier = Modifier.weight(1f),
      )
      LwflowButton(
        label = "",
        onClick = onSend,
        leadingIcon = LwflowIcons.Send,
        enabled = value.isNotBlank() && !isSending,
        isLoading = isSending,
        size = LwflowSize.SM,
      )
    }
  }
}

@Composable
fun LwflowAiModelConnectionCard(
  modelName: String,
  providerLabel: String,
  isConnected: Boolean,
  latencyMs: Long? = null,
  onTest: () -> Unit,
  onSelect: () -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), highlightBorder = isConnected, onClick = onSelect) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      LwflowSlotRow(
        leading = {
          LwflowIcon(icon = LwflowIcons.Cpu, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        },
        trailing = {
          StatusPill(
            label = if (isConnected) "Connected" else "Needs Test",
            tone = if (isConnected) PillTone.SUCCESS else PillTone.WARNING,
          )
        },
      ) {
        Text(modelName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          buildString {
            append(providerLabel)
            if (latencyMs != null) append(" • ${latencyMs}ms")
          },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Row(horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        LwflowButton(label = "Test Connection", onClick = onTest, variant = LwflowVariant.OUTLINE, size = LwflowSize.SM)
        LwflowButton(label = "Use Model", onClick = onSelect, variant = LwflowVariant.SOFT, size = LwflowSize.SM)
      }
    }
  }
}

@Composable
fun LwflowToolExecutionCard(
  toolName: String,
  statusLabel: String,
  tone: PillTone,
  outputSummary: String,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      LwflowSlotRow(
        leading = { LwflowIcon(icon = LwflowIcons.Webhook, contentDescription = null, size = LwflowIconSize.SM) },
        trailing = { StatusPill(statusLabel, tone) },
      ) {
        Text(toolName, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
      }
      if (outputSummary.isNotBlank()) {
        Text(outputSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LwflowPromptSuggestionsBar(
  suggestions: List<String>,
  onSelectSuggestion: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  FlowRow(
    modifier = modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    suggestions.forEach { text ->
      AssistChip(
        onClick = { onSelectSuggestion(text) },
        label = { Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { LwflowIcon(icon = LwflowIcons.Sparkles, contentDescription = null, size = LwflowIconSize.XS) },
      )
    }
  }
}

@Composable
fun LwflowTokenCounterPill(
  tokensUsed: Int,
  tokenBudget: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.small,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      LwflowIcon(icon = LwflowIcons.Activity, contentDescription = null, size = LwflowIconSize.XS, tint = MaterialTheme.colorScheme.primary)
      Text("$tokensUsed / $tokenBudget tokens", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
    }
  }
}
