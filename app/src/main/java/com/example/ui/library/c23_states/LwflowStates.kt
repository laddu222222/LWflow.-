package com.example.ui.library.states

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LoadingSkeletonCard
import com.example.ui.library.designsystem.LwflowOpacity
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.EmeraldSecondaryDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet

/**
 * Category 23 — Complete Standardized Component States shared across every interactive control and data region.
 */
enum class LwflowComponentState(val label: String) {
  DEFAULT("Default"),
  HOVER("Hover"),
  FOCUS("Focus"),
  PRESSED("Pressed"),
  ACTIVE("Active"),
  SELECTED("Selected"),
  UNSELECTED("Unselected"),
  DISABLED("Disabled"),
  LOADING("Loading"),
  SUCCESS("Success"),
  WARNING("Warning"),
  ERROR("Error"),
  EXPANDED("Expanded"),
  COLLAPSED("Collapsed"),
  READ_ONLY("Read-only"),
  EMPTY("Empty"),
}

@Immutable
data class LwflowStateVisualStyle(
  val borderColor: Color,
  val accentColor: Color,
  val alpha: Float,
)

@Composable
fun resolveComponentStateStyle(state: LwflowComponentState): LwflowStateVisualStyle {
  val scheme = MaterialTheme.colorScheme
  return when (state) {
    LwflowComponentState.DEFAULT,
    LwflowComponentState.UNSELECTED,
    LwflowComponentState.COLLAPSED ->
      LwflowStateVisualStyle(scheme.outlineVariant, scheme.onSurfaceVariant, 1f)
    LwflowComponentState.HOVER ->
      LwflowStateVisualStyle(NeonViolet.copy(alpha = 0.65f), NeonViolet, 1f)
    LwflowComponentState.FOCUS ->
      LwflowStateVisualStyle(NeonCyan, NeonCyan, 1f)
    LwflowComponentState.PRESSED ->
      LwflowStateVisualStyle(NeonViolet, NeonViolet, 0.92f)
    LwflowComponentState.ACTIVE,
    LwflowComponentState.SELECTED,
    LwflowComponentState.EXPANDED ->
      LwflowStateVisualStyle(scheme.primary, scheme.primary, 1f)
    LwflowComponentState.DISABLED ->
      LwflowStateVisualStyle(scheme.outline.copy(alpha = 0.3f), scheme.onSurfaceVariant, LwflowOpacity.disabled)
    LwflowComponentState.LOADING ->
      LwflowStateVisualStyle(scheme.primary.copy(alpha = 0.45f), scheme.primary, 0.85f)
    LwflowComponentState.SUCCESS ->
      LwflowStateVisualStyle(EmeraldSecondaryDark, EmeraldSecondaryDark, 1f)
    LwflowComponentState.WARNING ->
      LwflowStateVisualStyle(AmberWarning, AmberWarning, 1f)
    LwflowComponentState.ERROR ->
      LwflowStateVisualStyle(scheme.error, scheme.error, 1f)
    LwflowComponentState.READ_ONLY ->
      LwflowStateVisualStyle(scheme.outlineVariant.copy(alpha = 0.5f), scheme.onSurfaceVariant, 0.88f)
    LwflowComponentState.EMPTY ->
      LwflowStateVisualStyle(scheme.outlineVariant.copy(alpha = 0.4f), scheme.onSurfaceVariant, 0.8f)
  }
}

fun Modifier.lwflowStateRing(
  state: LwflowComponentState,
  shape: Shape,
  focusColor: Color = NeonCyan,
): Modifier =
  when (state) {
    LwflowComponentState.FOCUS -> this.border(BorderStroke(2.dp, focusColor), shape)
    LwflowComponentState.ERROR -> this.border(BorderStroke(1.5.dp, Color(0xFFF87171)), shape)
    LwflowComponentState.SUCCESS -> this.border(BorderStroke(1.5.dp, Color(0xFF34D399)), shape)
    LwflowComponentState.WARNING -> this.border(BorderStroke(1.5.dp, AmberWarning), shape)
    LwflowComponentState.SELECTED,
    LwflowComponentState.ACTIVE -> this.border(BorderStroke(1.5.dp, NeonViolet), shape)
    else -> this
  }

/**
 * Unified async content state wrapper handling Loading (skeleton or spinner), Error + retry,
 * Empty + CTA, and Loaded/Success data cleanly.
 */
@Composable
fun <T> LwflowStatefulContent(
  isLoading: Boolean,
  errorMessage: String? = null,
  data: T?,
  isEmpty: (T) -> Boolean = { false },
  emptyIcon: ImageVector = LwflowIcons.Info,
  emptyTitle: String = "Nothing here yet",
  emptyMessage: String = "Add or sync items to see them here.",
  emptyActionLabel: String? = null,
  onEmptyAction: (() -> Unit)? = null,
  onRetry: (() -> Unit)? = null,
  useSkeletonLoader: Boolean = true,
  modifier: Modifier = Modifier,
  content: @Composable (T) -> Unit,
) {
  Column(modifier = modifier.fillMaxWidth()) {
    when {
      isLoading -> {
        if (useSkeletonLoader) {
          LoadingSkeletonCard(height = 84.dp)
          Spacer(Modifier.height(LwflowSpacing.sm))
          LoadingSkeletonCard(height = 84.dp)
        } else {
          Box(
            modifier = Modifier.fillMaxWidth().padding(LwflowSpacing.xl),
            contentAlignment = Alignment.Center,
          ) {
            CircularProgressIndicator()
          }
        }
      }
      !errorMessage.isNullOrBlank() -> {
        ErrorStateCard(message = errorMessage, onRetry = onRetry)
      }
      data == null || isEmpty(data) -> {
        EmptyStateCard(
          icon = emptyIcon,
          title = emptyTitle,
          message = emptyMessage,
          actionLabel = emptyActionLabel,
          onAction = onEmptyAction,
        )
      }
      else -> content(data)
    }
  }
}
