package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.Category
import com.example.domain.model.CategoryProgressSummary
import com.example.domain.model.CodeSample
import com.example.domain.model.LessonReviewStatus
import com.example.domain.model.Milestone
import com.example.domain.model.MilestoneProgressSummary
import com.example.domain.model.OverallProgressSummary
import com.example.domain.model.Section
import com.example.ui.theme.CodeSurfaceDark
import com.example.ui.theme.CodeTextLight

@Composable
fun LwflowBrandMark(modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 40.dp) {
  val primary = MaterialTheme.colorScheme.primary
  val secondary = MaterialTheme.colorScheme.secondary
  Box(
    modifier =
      modifier
        .size(size)
        .clip(RoundedCornerShape(12.dp))
        .background(Brush.linearGradient(listOf(primary, secondary))),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.size(size * 0.65f)) {
      val w = this.size.width
      val h = this.size.height
      drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(w * 0.22f, h * 0.28f),
        end = Offset(w * 0.5f, h * 0.5f),
        strokeWidth = w * 0.1f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(w * 0.5f, h * 0.5f),
        end = Offset(w * 0.78f, h * 0.72f),
        strokeWidth = w * 0.1f,
        cap = StrokeCap.Round,
      )
      drawLine(
        color = Color.White.copy(alpha = 0.78f),
        start = Offset(w * 0.5f, h * 0.5f),
        end = Offset(w * 0.78f, h * 0.28f),
        strokeWidth = w * 0.09f,
        cap = StrokeCap.Round,
      )
      drawCircle(Color.White, radius = w * 0.13f, center = Offset(w * 0.22f, h * 0.28f))
      drawCircle(Color.White, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.5f))
      drawCircle(Color.White, radius = w * 0.11f, center = Offset(w * 0.78f, h * 0.28f))
      drawCircle(Color(0xFF99F6E4), radius = w * 0.13f, center = Offset(w * 0.78f, h * 0.72f))
    }
  }
}

@Composable
fun OfflineStatusBanner(
  isOnline: Boolean,
  pendingSyncCount: Int,
  onRetrySync: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (isOnline && pendingSyncCount == 0) return
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = MaterialTheme.colorScheme.tertiaryContainer,
    shape = MaterialTheme.shapes.medium,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.weight(1f),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Default.CloudOff,
          contentDescription = "Offline status",
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text =
            if (!isOnline) {
              "Offline mode: published lessons stay readable. ${if (pendingSyncCount > 0) "$pendingSyncCount update(s) queued." else ""}"
            } else {
              "$pendingSyncCount progress update(s) waiting to sync."
            },
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
      if (isOnline && pendingSyncCount > 0) {
        TextButton(
          onClick = onRetrySync,
          modifier = Modifier.testTag("retry_sync_button"),
        ) {
          Icon(Icons.Default.Refresh, contentDescription = "Sync now", modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text("Sync")
        }
      }
    }
  }
}

@Composable
fun ContinueLearningHeroCard(
  section: Section,
  milestoneTitle: String,
  hasStarted: Boolean,
  onResumeClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val gradient =
    Brush.linearGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primary,
          MaterialTheme.colorScheme.secondary,
        )
    )
  Card(
    modifier = modifier.fillMaxWidth().testTag("continue_learning_card"),
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
  ) {
    Box(
      modifier = Modifier.fillMaxWidth().background(gradient).padding(20.dp)
    ) {
      Column {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Surface(
            color = Color.White.copy(alpha = 0.2f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = if (hasStarted) "CONTINUE LEARNING" else "START YOUR JOURNEY",
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          Surface(
            color = Color.Black.copy(alpha = 0.22f),
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = section.id,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
        }
        Spacer(Modifier.height(12.dp))
        Text(
          text = section.title,
          style = MaterialTheme.typography.headlineSmall,
          color = Color.White,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${section.milestoneId} · $milestoneTitle",
          style = MaterialTheme.typography.bodyMedium,
          color = Color.White.copy(alpha = 0.88f),
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(16.dp))
        Button(
          onClick = onResumeClick,
          modifier = Modifier.testTag("resume_lesson_button"),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = MaterialTheme.colorScheme.primary,
            ),
        ) {
          Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(Modifier.width(6.dp))
          Text(if (hasStarted) "Resume Lesson" else "Start Lesson 1")
        }
      }
    }
  }
}

@Composable
fun OverallProgressCard(
  progress: OverallProgressSummary,
  modifier: Modifier = Modifier,
) {
  val trackColor = MaterialTheme.colorScheme.surfaceVariant
  val indicatorColor = MaterialTheme.colorScheme.secondary
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(20.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier.size(84.dp),
        contentAlignment = Alignment.Center,
      ) {
        Canvas(modifier = Modifier.size(84.dp)) {
          val stroke = 9.dp.toPx()
          val arcSize = Size(size.width - stroke, size.height - stroke)
          val topLeft = Offset(stroke / 2f, stroke / 2f)
          drawArc(
            color = trackColor,
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
          drawArc(
            color = indicatorColor,
            startAngle = -90f,
            sweepAngle = 360f * progress.fraction.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round),
          )
        }
        Text(
          text = "${progress.percent}%",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Spacer(Modifier.width(20.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "Curriculum Mastery",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = "${progress.completedSections} of ${progress.totalSections} sections completed",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          StatPill(label = "Milestones", value = "${progress.completedMilestones}/${progress.totalMilestones}")
          StatPill(label = "Categories", value = "${progress.completedCategories}/${progress.totalCategories}")
        }
      }
    }
  }
}

@Composable
private fun StatPill(label: String, value: String) {
  Column {
    Text(
      text = value,
      style = MaterialTheme.typography.labelLarge,
      color = MaterialTheme.colorScheme.primary,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.bodySmall,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun CategoryCard(
  category: Category,
  progress: CategoryProgressSummary?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val completedSections = progress?.completedSections ?: 0
  val totalSections = progress?.totalSections ?: 50
  val fraction = progress?.fraction ?: 0f
  val isDone = totalSections > 0 && completedSections >= totalSections

  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("category_card_${category.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          color =
            if (isDone) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.primaryContainer,
          shape = RoundedCornerShape(8.dp),
        ) {
          Text(
            text = category.id,
            style = MaterialTheme.typography.labelMedium,
            color =
              if (isDone) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (isDone) {
            Icon(
              imageVector = Icons.Default.CheckCircle,
              contentDescription = "Category completed",
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(18.dp),
            )
            Spacer(Modifier.width(4.dp))
          }
          Text(
            text = "$completedSections/$totalSections",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = category.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = category.description,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(12.dp))
      LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
      Spacer(Modifier.height(8.dp))
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${category.milestoneCount} milestones · 50 sections",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = "Open category",
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
fun MilestoneCard(
  milestone: Milestone,
  progress: MilestoneProgressSummary?,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val completed = progress?.completedSections ?: 0
  val total = progress?.totalSections ?: 10
  val fraction = progress?.fraction ?: 0f
  val isDone = progress?.isFinished == true

  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("milestone_card_${milestone.id}"),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(8.dp),
          ) {
            Text(
              text = milestone.id,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            )
          }
          StatusChip(
            label = if (isDone) "Completed" else if (completed > 0) "In Progress" else "Available",
            isSuccess = isDone,
          )
        }
        Text(
          text = "$completed/$total",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(Modifier.height(10.dp))
      Text(
        text = milestone.title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = milestone.summary,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.height(10.dp))
      LinearProgressIndicator(
        progress = { fraction },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        color = if (isDone) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
    }
  }
}

@Composable
fun SectionListItem(
  section: Section,
  isCompleted: Boolean,
  isBookmarked: Boolean,
  onClick: () -> Unit,
  onToggleBookmark: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    onClick = onClick,
    modifier = modifier.fillMaxWidth().testTag("section_item_${section.id}"),
    colors =
      CardDefaults.cardColors(
        containerColor =
          if (isCompleted) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.25f)
          else MaterialTheme.colorScheme.surface
      ),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector =
          if (isCompleted) Icons.Default.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
        contentDescription = if (isCompleted) "Completed" else "Not completed",
        tint =
          if (isCompleted) MaterialTheme.colorScheme.secondary
          else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(22.dp),
      )
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = "S${section.order.toString().padStart(2, '0')}",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "• ${section.estimatedMinutes} min",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (section.reviewStatus == LessonReviewStatus.OUTLINE_REVIEW_PENDING) {
            Surface(
              color = MaterialTheme.colorScheme.tertiaryContainer,
              shape = RoundedCornerShape(6.dp),
            ) {
              Text(
                text = "Outline",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
              )
            }
          }
        }
        Spacer(Modifier.height(2.dp))
        Text(
          text = section.title,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      IconButton(
        onClick = onToggleBookmark,
        modifier = Modifier.testTag("bookmark_toggle_${section.id}"),
      ) {
        Icon(
          imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
          contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark section",
          tint =
            if (isBookmarked) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun StatusChip(label: String, isSuccess: Boolean = false, isWarning: Boolean = false) {
  val bg =
    when {
      isSuccess -> MaterialTheme.colorScheme.secondaryContainer
      isWarning -> MaterialTheme.colorScheme.tertiaryContainer
      else -> MaterialTheme.colorScheme.surfaceVariant
    }
  val fg =
    when {
      isSuccess -> MaterialTheme.colorScheme.onSecondaryContainer
      isWarning -> MaterialTheme.colorScheme.onTertiaryContainer
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(color = bg, shape = RoundedCornerShape(8.dp)) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
    )
  }
}

@Composable
fun CodeSampleBlock(
  sample: CodeSample,
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val clipboard = LocalClipboardManager.current
  Surface(
    modifier = modifier.fillMaxWidth(),
    color = CodeSurfaceDark,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "${sample.label} · ${sample.language.uppercase()}",
          style = MaterialTheme.typography.labelSmall,
          color = Color(0xFF93C5FD),
          modifier = Modifier.weight(1f),
        )
        TextButton(
          onClick = {
            clipboard.setText(AnnotatedString(sample.code))
            onCopied()
          },
          modifier = Modifier.testTag("copy_code_button"),
        ) {
          Icon(
            imageVector = Icons.Default.ContentCopy,
            contentDescription = "Copy code sample",
            tint = CodeTextLight,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text("Copy", color = CodeTextLight, style = MaterialTheme.typography.labelSmall)
        }
      }
      Spacer(Modifier.height(6.dp))
      Text(
        text = sample.code,
        style = MaterialTheme.typography.labelMedium,
        color = CodeTextLight,
      )
    }
  }
}

@Composable
fun CalloutCard(
  title: String,
  items: List<String>,
  isWarning: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val bg =
    if (isWarning) MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
  val fg =
    if (isWarning) MaterialTheme.colorScheme.onTertiaryContainer
    else MaterialTheme.colorScheme.onPrimaryContainer
  val icon = if (isWarning) Icons.Default.WarningAmber else Icons.Default.Info

  Surface(
    modifier = modifier.fillMaxWidth(),
    color = bg,
    shape = MaterialTheme.shapes.medium,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleSmall, color = fg)
      }
      Spacer(Modifier.height(8.dp))
      items.forEach { line ->
        Text(
          text = "• $line",
          style = MaterialTheme.typography.bodyMedium,
          color = fg,
          modifier = Modifier.padding(vertical = 2.dp),
        )
      }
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
  Card(
    modifier = modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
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
      Spacer(Modifier.height(12.dp))
      Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
      Spacer(Modifier.height(4.dp))
      Text(
        message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      if (actionLabel != null && onAction != null) {
        Spacer(Modifier.height(14.dp))
        OutlinedButton(onClick = onAction) { Text(actionLabel) }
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
          Icons.Default.ErrorOutline,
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
        OutlinedButton(onClick = onRetry) { Text("Retry") }
      }
    }
  }
}
