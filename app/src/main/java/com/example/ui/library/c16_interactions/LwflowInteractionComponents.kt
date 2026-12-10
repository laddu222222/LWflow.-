package com.example.ui.library.interactions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowSpacing
import kotlin.math.roundToInt

/**
 * Category 16 — Interactions & Gestures
 * Multi-gesture Card (Click / Long-Press / Double-Tap + Haptic Feedback), Swipeable Action Row,
 * Pinch-to-Zoom Surface, Pull-to-Refresh Wrapper, and Keyboard Shortcut Hint Badges.
 */

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LwflowInteractiveSurface(
  onClick: () -> Unit,
  onLongPress: (() -> Unit)? = null,
  onDoubleTap: (() -> Unit)? = null,
  hapticOnLongPress: Boolean = true,
  selected: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  val haptic = LocalHapticFeedback.current
  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .defaultMinSize(minHeight = 48.dp)
        .combinedClickable(
          onClick = onClick,
          onDoubleClick = onDoubleTap,
          onLongClick = {
            if (hapticOnLongPress) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onLongPress?.invoke()
          },
        ),
    shape = MaterialTheme.shapes.medium,
    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
    border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
  ) {
    Box(modifier = Modifier.padding(LwflowSpacing.md), content = content)
  }
}

@Composable
fun LwflowSwipeActionRow(
  onSwipedEnd: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  var offsetX by remember { mutableFloatStateOf(0f) }
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .offset { IntOffset(offsetX.roundToInt(), 0) }
        .pointerInput(Unit) {
          detectHorizontalDragGestures(
            onDragEnd = {
              if (kotlin.math.abs(offsetX) > 140f) {
                onSwipedEnd()
              }
              offsetX = 0f
            },
            onDragCancel = { offsetX = 0f },
            onHorizontalDrag = { change, dragAmount ->
              change.consume()
              offsetX = (offsetX + dragAmount).coerceIn(-220f, 220f)
            },
          )
        },
    content = content,
  )
}

@Composable
fun LwflowPinchZoomBox(
  minScale: Float = 0.7f,
  maxScale: Float = 2.5f,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.(scale: Float) -> Unit,
) {
  var scale by remember { mutableFloatStateOf(1f) }
  Box(
    modifier =
      modifier.pointerInput(Unit) {
        detectTransformGestures { _, _, zoom, _ ->
          scale = (scale * zoom).coerceIn(minScale, maxScale)
        }
      },
  ) {
    Box(
      modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
      content(scale)
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LwflowPullToRefreshContainer(
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  PullToRefreshBox(
    isRefreshing = isRefreshing,
    onRefresh = onRefresh,
    modifier = modifier,
    content = content,
  )
}

@Composable
fun LwflowShortcutHint(
  keys: List<String>,
  modifier: Modifier = Modifier,
) {
  Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
    keys.forEach { key ->
      Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      ) {
        Text(
          text = key,
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}
