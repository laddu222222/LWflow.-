package com.example.ui.library.typography

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.AppFontChoice
import com.example.ui.components.JsonCodeBlock
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.inputs.LwflowDropdown
import com.example.ui.theme.MonoFontFamily

/**
 * Category 13 — Typography Components
 * Headings (H1..H4), Paragraph, Label, Caption, InlineCode, CodeBlock (via JsonCodeBlock),
 * Blockquote, TextLink, HighlightedRichText, and FontSelector.
 */

enum class LwflowHeadingLevel { H1, H2, H3, H4 }

@Composable
fun LwflowHeading(
  text: String,
  level: LwflowHeadingLevel = LwflowHeadingLevel.H2,
  textAlign: TextAlign = TextAlign.Start,
  maxLines: Int = 2,
  modifier: Modifier = Modifier,
) {
  val style =
    when (level) {
      LwflowHeadingLevel.H1 -> MaterialTheme.typography.headlineLarge
      LwflowHeadingLevel.H2 -> MaterialTheme.typography.headlineSmall
      LwflowHeadingLevel.H3 -> MaterialTheme.typography.titleLarge
      LwflowHeadingLevel.H4 -> MaterialTheme.typography.titleMedium
    }
  Text(
    text = text,
    style = style,
    fontWeight = FontWeight.Bold,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

@Composable
fun LwflowParagraph(
  text: String,
  muted: Boolean = false,
  textAlign: TextAlign = TextAlign.Start,
  maxLines: Int = Int.MAX_VALUE,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.bodyMedium,
    color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = TextOverflow.Ellipsis,
    modifier = modifier,
  )
}

@Composable
fun LwflowCaption(
  text: String,
  modifier: Modifier = Modifier,
) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelSmall,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier = modifier,
  )
}

@Composable
fun LwflowInlineCode(
  code: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = MaterialTheme.shapes.extraSmall,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Text(
      text = code,
      fontFamily = MonoFontFamily,
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
fun LwflowCodeBlock(
  title: String,
  code: String,
  onCopied: () -> Unit,
  modifier: Modifier = Modifier,
) = JsonCodeBlock(title = title, code = code, onCopied = onCopied, modifier = modifier)

@Composable
fun LwflowBlockquote(
  quote: String,
  attribution: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = LwflowSpacing.xs),
    horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
  ) {
    Box(
      modifier =
        Modifier
          .width(4.dp)
          .fillMaxHeight()
          .background(MaterialTheme.colorScheme.primary),
    )
    Column(verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
      Text(
        text = quote,
        style = MaterialTheme.typography.bodyMedium,
        fontStyle = FontStyle.Italic,
      )
      if (!attribution.isNullOrBlank()) {
        LwflowCaption("— $attribution")
      }
    }
  }
}

@Composable
fun LwflowTextLink(
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Text(
    text = label,
    style = MaterialTheme.typography.labelLarge,
    color = MaterialTheme.colorScheme.primary,
    textDecoration = TextDecoration.Underline,
    modifier = modifier.clickable(onClick = onClick).padding(vertical = 4.dp),
  )
}

@Composable
fun LwflowRichText(
  prefix: String,
  highlighted: String,
  suffix: String = "",
  modifier: Modifier = Modifier,
) {
  val annotated: AnnotatedString =
    buildAnnotatedString {
      append(prefix)
      withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontFamily = FontFamily.SansSerif)) {
        append(highlighted)
      }
      append(suffix)
    }
  Text(text = annotated, style = MaterialTheme.typography.bodyMedium, modifier = modifier)
}

@Composable
fun LwflowFontSelector(
  selected: AppFontChoice,
  onSelect: (AppFontChoice) -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowDropdown(
    label = "Workspace Font Family",
    options = AppFontChoice.entries,
    selectedOption = selected,
    optionLabel = { it.label },
    onSelectOption = onSelect,
    modifier = modifier,
  )
}
