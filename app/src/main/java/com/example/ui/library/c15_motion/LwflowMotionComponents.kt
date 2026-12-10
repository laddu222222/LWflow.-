package com.example.ui.library.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Category 15 — Animation & Motion
 * Duration presets, Easing tokens, Fade/Slide/Scale/Bounce transitions, Pulse, Spin, Shake, and Shimmer.
 */

object LwflowMotionDuration {
  const val INSTANT_MS: Int = 90
  const val FAST_MS: Int = 180
  const val NORMAL_MS: Int = 260
  const val SLOW_MS: Int = 420
}

object LwflowMotionEasing {
  val standard: Easing = FastOutSlowInEasing
  val linear: Easing = LinearEasing
}

enum class LwflowTransitionKind {
  FADE,
  SLIDE_VERTICAL,
  SCALE_SPRING,
  EXPAND_COLLAPSE,
}

@Composable
fun LwflowAnimatedContainer(
  visible: Boolean,
  kind: LwflowTransitionKind = LwflowTransitionKind.FADE,
  reducedMotion: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  if (reducedMotion) {
    if (visible) Box(modifier = modifier) { content() }
    return
  }
  val enter =
    when (kind) {
      LwflowTransitionKind.FADE -> fadeIn(tween(LwflowMotionDuration.FAST_MS))
      LwflowTransitionKind.SLIDE_VERTICAL ->
        fadeIn(tween(LwflowMotionDuration.FAST_MS)) + slideInVertically(tween(LwflowMotionDuration.NORMAL_MS)) { it / 4 }
      LwflowTransitionKind.SCALE_SPRING ->
        fadeIn(tween(LwflowMotionDuration.FAST_MS)) + scaleIn(spring(dampingRatio = Spring.DampingRatioMediumBouncy), initialScale = 0.92f)
      LwflowTransitionKind.EXPAND_COLLAPSE ->
        fadeIn(tween(LwflowMotionDuration.FAST_MS)) + expandVertically(tween(LwflowMotionDuration.NORMAL_MS))
    }
  val exit =
    when (kind) {
      LwflowTransitionKind.FADE -> fadeOut(tween(LwflowMotionDuration.INSTANT_MS))
      LwflowTransitionKind.SLIDE_VERTICAL ->
        fadeOut(tween(LwflowMotionDuration.INSTANT_MS)) + slideOutVertically(tween(LwflowMotionDuration.FAST_MS)) { it / 4 }
      LwflowTransitionKind.SCALE_SPRING ->
        fadeOut(tween(LwflowMotionDuration.INSTANT_MS)) + scaleOut(tween(LwflowMotionDuration.FAST_MS), targetScale = 0.94f)
      LwflowTransitionKind.EXPAND_COLLAPSE ->
        fadeOut(tween(LwflowMotionDuration.INSTANT_MS)) + shrinkVertically(tween(LwflowMotionDuration.FAST_MS))
    }
  AnimatedVisibility(visible = visible, enter = enter, exit = exit, modifier = modifier) {
    content()
  }
}

@Composable
fun LwflowShimmerPlaceholder(
  height: Dp = 64.dp,
  reducedMotion: Boolean = false,
  modifier: Modifier = Modifier,
) {
  val offset =
    if (reducedMotion) {
      0.5f
    } else {
      val transition = rememberInfiniteTransition(label = "lwflow_shimmer")
      val animated by
        transition.animateFloat(
          initialValue = -0.3f,
          targetValue = 1.3f,
          animationSpec = infiniteRepeatable(tween(1150, easing = LinearEasing), RepeatMode.Restart),
          label = "shimmer_x",
        )
      animated
    }
  val base = MaterialTheme.colorScheme.surfaceVariant
  val brush =
    Brush.linearGradient(
      colors = listOf(base.copy(alpha = 0.3f), Color.White.copy(alpha = 0.16f), base.copy(alpha = 0.3f)),
      start = Offset(offset * 400f, 0f),
      end = Offset((offset + 0.4f) * 400f, 120f),
    )
  Box(modifier = modifier.fillMaxWidth().height(height).clip(MaterialTheme.shapes.medium).background(brush))
}

@Composable
fun LwflowPulseContainer(
  active: Boolean,
  reducedMotion: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val scale =
    if (active && !reducedMotion) {
      val inf = rememberInfiniteTransition(label = "pulse")
      val animated by
        inf.animateFloat(
          initialValue = 1f,
          targetValue = 1.04f,
          animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
          label = "pulse_scale",
        )
      animated
    } else {
      1f
    }
  Box(modifier = modifier.scale(scale)) { content() }
}

@Composable
fun LwflowSpinningContainer(
  spinning: Boolean,
  reducedMotion: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val angle =
    if (spinning && !reducedMotion) {
      val inf = rememberInfiniteTransition(label = "spin")
      val animated by
        inf.animateFloat(
          initialValue = 0f,
          targetValue = 360f,
          animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
          label = "spin_deg",
        )
      animated
    } else {
      0f
    }
  Box(modifier = modifier.rotate(angle)) { content() }
}

@Composable
fun LwflowShakeContainer(
  shakeKey: Int,
  reducedMotion: Boolean = false,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  var targetOffset by remember { mutableFloatStateOf(0f) }
  LaunchedEffect(shakeKey) {
    if (shakeKey > 0 && !reducedMotion) {
      listOf(-12f, 12f, -8f, 8f, -4f, 0f).forEach { x ->
        targetOffset = x
        delay(38L)
      }
    }
  }
  val animX by animateFloatAsState(targetValue = targetOffset, animationSpec = tween(35), label = "shake_x")
  Box(modifier = modifier.graphicsLayer { translationX = animX }) { content() }
}
