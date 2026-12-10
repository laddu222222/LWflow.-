package com.example.ui.library.buttons

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.library.variants.resolveLwflowVariantStyle

/**
 * Category 04 — Buttons & Actions
 * Single unified LwflowButton supporting Primary, Secondary, Tertiary, Outline, Ghost, Link,
 * Destructive, Soft, Glass, plus IconButton, SplitButton, FloatingAction, and semantic presets
 * (Save, Edit, Delete, Copy, Share, Upload, Download, Undo, Redo).
 */

@Composable
fun LwflowButton(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: LwflowVariant = LwflowVariant.PRIMARY,
  size: LwflowSize = LwflowSize.MD,
  leadingIcon: ImageVector? = null,
  trailingIcon: ImageVector? = null,
  enabled: Boolean = true,
  isLoading: Boolean = false,
) {
  val isClickable = enabled && !isLoading
  val style = resolveLwflowVariantStyle(variant, enabled = isClickable)
  val shape = MaterialTheme.shapes.medium
  val iconSize =
    when (size) {
      LwflowSize.XS, LwflowSize.SM -> LwflowIconSize.SM
      LwflowSize.MD, LwflowSize.LG -> LwflowIconSize.MD
      LwflowSize.XL -> LwflowIconSize.LG
    }

  Button(
    onClick = onClick,
    enabled = isClickable,
    modifier = modifier.defaultMinSize(minHeight = size.minHeight),
    shape = shape,
    border = style.border,
    elevation = ButtonDefaults.buttonElevation(defaultElevation = style.elevation),
    colors =
      ButtonDefaults.buttonColors(
        containerColor = if (style.containerBrush != null) Color.Transparent else style.containerColor,
        contentColor = style.contentColor,
        disabledContainerColor = if (style.containerBrush != null) Color.Transparent else style.containerColor,
        disabledContentColor = style.contentColor,
      ),
    contentPadding = PaddingValues(0.dp),
  ) {
    val boxMod =
      if (style.containerBrush != null) {
        Modifier
          .background(style.containerBrush, shape)
          .defaultMinSize(minHeight = size.minHeight)
          .padding(horizontal = size.horizontalPadding, vertical = size.verticalPadding)
      } else {
        Modifier
          .defaultMinSize(minHeight = size.minHeight)
          .padding(horizontal = size.horizontalPadding, vertical = size.verticalPadding)
      }
    Row(
      modifier = boxMod,
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(iconSize.dp),
          strokeWidth = 2.dp,
          color = style.contentColor,
        )
        Spacer(Modifier.width(LwflowSpacing.sm))
      } else if (leadingIcon != null) {
        LwflowIcon(icon = leadingIcon, contentDescription = null, size = iconSize, tint = style.contentColor)
        Spacer(Modifier.width(LwflowSpacing.sm))
      }
      Text(
        text = label,
        fontSize = size.fontSize,
        fontWeight = FontWeight.SemiBold,
        textDecoration = if (variant == LwflowVariant.LINK) TextDecoration.Underline else null,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      if (!isLoading && trailingIcon != null) {
        Spacer(Modifier.width(LwflowSpacing.sm))
        LwflowIcon(icon = trailingIcon, contentDescription = null, size = iconSize, tint = style.contentColor)
      }
    }
  }
}

@Composable
fun LwflowIconActionButton(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  variant: LwflowVariant = LwflowVariant.GHOST,
  enabled: Boolean = true,
) {
  val style = resolveLwflowVariantStyle(variant, enabled = enabled)
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = style.containerColor,
    border = style.border,
    modifier = modifier.defaultMinSize(48.dp, 48.dp),
  ) {
    IconButton(
      onClick = onClick,
      enabled = enabled,
      modifier = Modifier.defaultMinSize(48.dp, 48.dp),
    ) {
      LwflowIcon(icon = icon, contentDescription = contentDescription, size = LwflowIconSize.MD, tint = style.contentColor)
    }
  }
}

@Composable
fun LwflowSplitButton(
  primaryLabel: String,
  onPrimaryClick: () -> Unit,
  menuActions: List<Pair<String, () -> Unit>>,
  modifier: Modifier = Modifier,
  variant: LwflowVariant = LwflowVariant.PRIMARY,
  enabled: Boolean = true,
) {
  var menuOpen by remember { mutableStateOf(false) }
  Row(
    modifier = modifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    LwflowButton(
      label = primaryLabel,
      onClick = onPrimaryClick,
      variant = variant,
      enabled = enabled,
    )
    Box {
      LwflowIconActionButton(
        icon = LwflowIcons.ChevronDown,
        contentDescription = "More $primaryLabel options",
        onClick = { menuOpen = true },
        variant = variant,
        enabled = enabled && menuActions.isNotEmpty(),
      )
      DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
        menuActions.forEach { (actionLabel, actionCallback) ->
          DropdownMenuItem(
            text = { Text(actionLabel) },
            onClick = {
              menuOpen = false
              actionCallback()
            },
          )
        }
      }
    }
  }
}

@Composable
fun LwflowFloatingAction(
  icon: ImageVector,
  contentDescription: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  label: String? = null,
) {
  FloatingActionButton(
    onClick = onClick,
    containerColor = MaterialTheme.colorScheme.primary,
    contentColor = MaterialTheme.colorScheme.onPrimary,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = if (label.isNullOrBlank()) 0.dp else 16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      LwflowIcon(icon = icon, contentDescription = contentDescription, size = LwflowIconSize.LG)
      if (!label.isNullOrBlank()) {
        Spacer(Modifier.width(LwflowSpacing.sm))
        Text(label, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

object LwflowActionButtons {
  @Composable
  fun Save(onClick: () -> Unit, isLoading: Boolean = false, enabled: Boolean = true, modifier: Modifier = Modifier) =
    LwflowButton("Save", onClick, modifier, LwflowVariant.PRIMARY, leadingIcon = LwflowIcons.Check, isLoading = isLoading, enabled = enabled)

  @Composable
  fun Edit(onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) =
    LwflowButton("Edit", onClick, modifier, LwflowVariant.OUTLINE, leadingIcon = LwflowIcons.Pencil, enabled = enabled)

  @Composable
  fun Delete(onClick: () -> Unit, enabled: Boolean = true, modifier: Modifier = Modifier) =
    LwflowButton("Delete", onClick, modifier, LwflowVariant.DESTRUCTIVE, leadingIcon = LwflowIcons.Trash2, enabled = enabled)

  @Composable
  fun Copy(onClick: () -> Unit, label: String = "Copy", modifier: Modifier = Modifier) =
    LwflowButton(label, onClick, modifier, LwflowVariant.SOFT, leadingIcon = LwflowIcons.Copy)

  @Composable
  fun Share(onClick: () -> Unit, modifier: Modifier = Modifier) =
    LwflowButton("Share", onClick, modifier, LwflowVariant.OUTLINE, leadingIcon = LwflowIcons.Share2)

  @Composable
  fun Upload(onClick: () -> Unit, isLoading: Boolean = false, modifier: Modifier = Modifier) =
    LwflowButton("Upload", onClick, modifier, LwflowVariant.SECONDARY, leadingIcon = LwflowIcons.Upload, isLoading = isLoading)

  @Composable
  fun Download(onClick: () -> Unit, isLoading: Boolean = false, modifier: Modifier = Modifier) =
    LwflowButton("Download", onClick, modifier, LwflowVariant.SECONDARY, leadingIcon = LwflowIcons.Download, isLoading = isLoading)

  @Composable
  fun Undo(onClick: () -> Unit, enabled: Boolean = true) =
    LwflowIconActionButton(LwflowIcons.Undo, "Undo", onClick, enabled = enabled)

  @Composable
  fun Redo(onClick: () -> Unit, enabled: Boolean = true) =
    LwflowIconActionButton(LwflowIcons.Redo, "Redo", onClick, enabled = enabled)
}
