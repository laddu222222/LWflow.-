package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.Webhook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassPanelDark
import com.example.ui.theme.GlassPanelElevatedDark
import com.example.ui.theme.GlassPanelTranslucentDark
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright

internal enum class ConnectionMethod(val label: String) {
  GOOGLE_OAUTH("Continue with Google"),
  HTTP("HTTP Endpoint"),
  API_KEY("API Key"),
}

internal fun allowedConnectionMethodsForIntegration(definition: IntegrationDefinition): List<String> =
  allowedConnectionMethods(definition).map { it.name }

internal val GOOGLE_OAUTH_INTEGRATION_IDS = setOf("gmail", "google_workspace", "youtube", "google_drive")

internal fun allowedConnectionMethods(definition: IntegrationDefinition): List<ConnectionMethod> =
  when {
    definition.id in GOOGLE_OAUTH_INTEGRATION_IDS ->
      listOf(ConnectionMethod.GOOGLE_OAUTH, ConnectionMethod.API_KEY)
    definition.id == "http_custom" || definition.authType == "custom_headers" ->
      listOf(ConnectionMethod.HTTP, ConnectionMethod.API_KEY)
    definition.authType == "oauth2" || definition.authType == "google_oauth" ->
      listOf(ConnectionMethod.API_KEY, ConnectionMethod.HTTP)
    else ->
      listOf(ConnectionMethod.API_KEY, ConnectionMethod.HTTP)
  }

internal fun defaultConnectionMethod(definition: IntegrationDefinition): ConnectionMethod =
  allowedConnectionMethods(definition).first()

internal fun authRequirementDisplay(definition: IntegrationDefinition): Pair<String, String> =
  when {
    definition.id in GOOGLE_OAUTH_INTEGRATION_IDS ->
      "Google Account" to "Google OAuth 2.0 or API token"
    definition.id == "google_gemini" ->
      "Firebase AI Logic" to "App Check & workspace AI routing"
    definition.authType == "custom_headers" ->
      "HTTP / Webhook Endpoint" to "Custom HTTPS URL & request headers"
    definition.authType == "oauth2" ->
      "Provider Token / Endpoint" to "API key or authorized HTTPS gateway"
    else ->
      "API Key / Bearer Token" to "Encrypted locally via Android Keystore"
  }

internal fun plainLanguageScopeReason(scope: String, pluginName: String): String {
  val clean = scope.trim().lowercase()
  return when {
    clean.contains("readonly") || clean.contains("read") ->
      "Read and inspect authorized $pluginName records"
    clean.contains("send") || clean.contains("write") || clean.contains("create") || clean.contains("update") ->
      "Create and update items in $pluginName when workflows run"
    clean.contains("drive") || clean.contains("file") || clean.contains("s3") ->
      "Access and manage permitted files and folders"
    clean.contains("webhook") ->
      "Register and receive real-time webhook trigger events"
    clean.contains("repo") || clean.contains("workflow") ->
      "Trigger repository actions and manage issue workflows"
    else ->
      "Authorize '$scope' capability for $pluginName automation steps"
  }
}

internal tailrec fun Context.findIntegrationActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findIntegrationActivity()
    else -> null
  }

internal fun integrationVectorIcon(definition: IntegrationDefinition): ImageVector =
  when (definition.id) {
    "gmail" -> Icons.Default.Email
    "google_workspace" -> Icons.Default.FolderShared
    "http_custom" -> Icons.Default.Webhook
    "slack", "discord", "telegram", "bluesky", "mastodon" -> Icons.AutoMirrored.Filled.Chat
    "youtube" -> Icons.Default.PlayArrow
    "github" -> Icons.Default.Code
    "google_gemini", "openai" -> Icons.Default.AutoAwesome
    "postgres", "pinecone" -> Icons.Default.Storage
    "aws_s3" -> Icons.Default.Cloud
    "stripe" -> Icons.Default.AccountBalance
    "shopify" -> Icons.Default.ShoppingBag
    "zendesk" -> Icons.Default.SupportAgent
    "pagerduty" -> Icons.Default.NotificationsActive
    "calendly" -> Icons.Default.CalendarMonth
    "typeform", "docusign", "notion" -> Icons.Default.Description
    else ->
      when (definition.category) {
        IntegrationCategory.COMMUNICATION, IntegrationCategory.SOCIAL_MEDIA -> Icons.Default.Forum
        IntegrationCategory.AI_ML, IntegrationCategory.AI_AGENTS -> Icons.Default.AutoAwesome
        IntegrationCategory.DATABASES, IntegrationCategory.VECTOR_SEARCH -> Icons.Default.Storage
        IntegrationCategory.CLOUD_STORAGE, IntegrationCategory.CLOUD_INFRA -> Icons.Default.Cloud
        IntegrationCategory.DEVOPS -> Icons.Default.Code
        IntegrationCategory.CUSTOM_INTEGRATIONS -> Icons.Default.Webhook
        else -> Icons.Default.Extension
      }
  }

internal data class PluginVisualStyle(
  val tileBg: Color,
  val iconTint: Color,
  val accentGlow: Color,
)

@Composable
internal fun pluginVisualStyle(definition: IntegrationDefinition): PluginVisualStyle {
  val isDark = isDarkSurfaceTheme()
  return when (definition.id) {
    "google_drive" -> PluginVisualStyle(Color(0xFF0F172A), Color(0xFF38BDF8), Color(0xFF34D399))
    "gmail" -> PluginVisualStyle(Color(0xFFF8FAFC), Color(0xFFEA4335), Color(0xFFEA4335))
    "google_workspace" -> PluginVisualStyle(Color(0xFFF8FAFC), Color(0xFF0F9D58), Color(0xFF4285F4))
    "youtube" -> PluginVisualStyle(Color(0xFFDC2626), Color.White, Color(0xFFEF4444))
    "slack" -> PluginVisualStyle(Color(0xFF2B123F), Color(0xFF36C5F0), Color(0xFFE01E5A))
    "discord" -> PluginVisualStyle(Color(0xFF4F5DDF), Color.White, Color(0xFF5865F2))
    "telegram" -> PluginVisualStyle(Color(0xFF0284C7), Color.White, Color(0xFF38BDF8))
    "notion" -> PluginVisualStyle(Color(0xFFF8FAFC), Color(0xFF0F172A), Color(0xFFA78BFA))
    "github" -> PluginVisualStyle(Color(0xFF1E293B), Color.White, Color(0xFF818CF8))
    "google_gemini" -> PluginVisualStyle(Color(0xFF1D2452), Color(0xFF60A5FA), Color(0xFF8B5CF6))
    "openai" -> PluginVisualStyle(Color(0xFF0F2E28), Color(0xFF34D399), Color(0xFF10B981))
    "stripe" -> PluginVisualStyle(Color(0xFF312E81), Color(0xFFA5B4FC), Color(0xFF635BFF))
    "shopify" -> PluginVisualStyle(Color(0xFF064E3B), Color(0xFF6EE7B7), Color(0xFF10B981))
    "jira", "linear" -> PluginVisualStyle(Color(0xFF172554), Color(0xFF60A5FA), Color(0xFF3B82F6))
    "hubspot" -> PluginVisualStyle(Color(0xFF431407), Color(0xFFFB923C), Color(0xFFF97316))
    "aws_s3", "postgres", "pinecone" -> PluginVisualStyle(Color(0xFF0F2942), Color(0xFF38BDF8), Color(0xFF0EA5E9))
    "http_custom" -> PluginVisualStyle(Color(0xFF2E1065), Color(0xFFC084FC), NeonViolet)
    else ->
      if (isDark) {
        PluginVisualStyle(Color(0xFF1E1B4B), NeonVioletBright, NeonViolet)
      } else {
        PluginVisualStyle(
          MaterialTheme.colorScheme.primaryContainer,
          MaterialTheme.colorScheme.primary,
          MaterialTheme.colorScheme.primary,
        )
      }
  }
}

@Composable
internal fun GoogleDriveLogo(modifier: Modifier = Modifier, size: Dp = 28.dp) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height

    val yellowPath = Path().apply {
      moveTo(w * 0.50f, h * 0.12f)
      lineTo(w * 0.72f, h * 0.50f)
      lineTo(w * 0.50f, h * 0.86f)
      lineTo(w * 0.28f, h * 0.50f)
      close()
    }
    drawPath(yellowPath, Color(0xFFFFBA00))

    val greenPath = Path().apply {
      moveTo(w * 0.28f, h * 0.50f)
      lineTo(w * 0.50f, h * 0.86f)
      lineTo(w * 0.86f, h * 0.86f)
      lineTo(w * 0.64f, h * 0.50f)
      close()
    }
    drawPath(greenPath, Color(0xFF00AC47))

    val bluePath = Path().apply {
      moveTo(w * 0.50f, h * 0.12f)
      lineTo(w * 0.14f, h * 0.86f)
      lineTo(w * 0.36f, h * 0.86f)
      lineTo(w * 0.72f, h * 0.12f)
      close()
    }
    drawPath(bluePath, Color(0xFF0066DA))
  }
}

@Composable
internal fun PluginIconTile(
  definition: IntegrationDefinition,
  size: Dp = 44.dp,
  cornerRadius: Dp = 12.dp,
  modifier: Modifier = Modifier,
) {
  when (definition.id) {
    "google_drive" -> {
      Box(
        modifier =
          modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF1E293B).copy(alpha = 0.85f))
            .border(
              width = 1.dp,
              color = Color(0xFF38BDF8).copy(alpha = 0.42f),
              shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
      ) {
        GoogleDriveLogo(size = size * 0.62f)
      }
    }
    "youtube" -> {
      Box(
        modifier =
          modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFFDC2626))
            .border(
              width = 1.dp,
              color = Color(0xFFEF4444).copy(alpha = 0.5f),
              shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.PlayArrow,
          contentDescription = null,
          tint = Color.White,
          modifier = Modifier.size(size * 0.65f),
        )
      }
    }
    "notion" -> {
      Box(
        modifier =
          modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color.White)
            .border(
              width = 1.dp,
              color = Color(0xFFA78BFA).copy(alpha = 0.5f),
              shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = "N",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.ExtraBold,
          color = Color(0xFF0F172A),
        )
      }
    }
    else -> {
      val style = pluginVisualStyle(definition)
      Box(
        modifier =
          modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(style.tileBg)
            .border(
              width = 1.dp,
              color = style.accentGlow.copy(alpha = 0.42f),
              shape = RoundedCornerShape(cornerRadius),
            ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = integrationVectorIcon(definition),
          contentDescription = null,
          tint = style.iconTint,
          modifier = Modifier.size(size * 0.52f),
        )
      }
    }
  }
}

@Composable
internal fun PluginGlassCard(
  modifier: Modifier = Modifier,
  isHighlighted: Boolean = false,
  highlightColor: Color = NeonCyan,
  cornerRadius: Dp = 18.dp,
  onClick: (() -> Unit)? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val bg =
    if (isDark) GlassPanelTranslucentDark
    else MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
  val borderColor =
    when {
      isHighlighted -> highlightColor.copy(alpha = 0.55f)
      isDark -> Color(0x407C5CFF)
      else -> MaterialTheme.colorScheme.outlineVariant
    }
  val shape = RoundedCornerShape(cornerRadius)
  if (onClick != null) {
    Card(
      onClick = onClick,
      modifier = modifier,
      shape = shape,
      colors = CardDefaults.cardColors(containerColor = bg),
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(content = content)
    }
  } else {
    Card(
      modifier = modifier,
      shape = shape,
      colors = CardDefaults.cardColors(containerColor = bg),
      border = BorderStroke(1.dp, borderColor),
    ) {
      Column(content = content)
    }
  }
}

@Composable
internal fun PluginPrimaryGradientButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  minHeight: Dp = 44.dp,
  cornerRadius: Dp = 14.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val shape = RoundedCornerShape(cornerRadius)
  val gradient =
    if (enabled) {
      Brush.horizontalGradient(
        listOf(
          if (isDark) Color(0xFF7C3AED) else MaterialTheme.colorScheme.primary,
          if (isDark) Color(0xFF4F46E5) else ElectricBlue,
        )
      )
    } else {
      Brush.horizontalGradient(
        listOf(
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        )
      )
    }
  androidx.compose.material3.Surface(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = minHeight),
    shape = shape,
    color = Color.Transparent,
    contentColor = if (enabled) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
  ) {
    Box(
      modifier =
        Modifier
          .defaultMinSize(minHeight = minHeight)
          .background(gradient, shape)
          .padding(contentPadding),
      contentAlignment = Alignment.Center,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        content = content,
      )
    }
  }
}

@Composable
internal fun PluginGlassOutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  minHeight: Dp = 44.dp,
  cornerRadius: Dp = 14.dp,
  borderColor: Color? = null,
  content: @Composable RowScope.() -> Unit,
) {
  val isDark = isDarkSurfaceTheme()
  val resolvedBorder =
    borderColor ?: if (isDark) Color(0x557C5CFF) else MaterialTheme.colorScheme.outline
  OutlinedButton(
    onClick = onClick,
    enabled = enabled,
    modifier = modifier.defaultMinSize(minHeight = minHeight),
    shape = RoundedCornerShape(cornerRadius),
    border = BorderStroke(1.dp, resolvedBorder),
    colors =
      ButtonDefaults.outlinedButtonColors(
        containerColor = if (isDark) GlassPanelElevatedDark.copy(alpha = 0.68f) else Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
      ),
    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
    content = content,
  )
}

@Composable
internal fun PluginConnectionStatusDot(
  isConnected: Boolean,
  isInstalled: Boolean,
  labelOverride: String? = null,
) {
  val isDark = isDarkSurfaceTheme()
  val dotColor =
    when {
      isConnected -> Color(0xFF22C55E)
      isInstalled -> if (isDark) Color(0xFFA5B4CF) else MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
    }
  val textColor =
    when {
      isConnected -> Color(0xFF4ADE80)
      isInstalled -> MaterialTheme.colorScheme.onSurfaceVariant
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  val text =
    labelOverride ?: when {
      isConnected -> "Connected"
      isInstalled -> "Installed"
      else -> "Not Installed"
    }
  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = textColor,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Glowing 3D-inspired puzzle emblem matching Screen 1 (Plugin Store) header.
 */
@Composable
internal fun LwflowPuzzleEmblem(
  modifier: Modifier = Modifier,
  size: Dp = 56.dp,
) {
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.size(size)) {
      val w = this.size.width
      val h = this.size.height
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(NeonViolet.copy(alpha = 0.48f), ElectricBlue.copy(alpha = 0.16f), Color.Transparent),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = w * 0.58f,
          ),
        radius = w * 0.58f,
        center = Offset(w * 0.5f, h * 0.5f),
      )

      val left = w * 0.18f
      val top = h * 0.22f
      val right = w * 0.80f
      val bottom = h * 0.84f
      val midX = (left + right) * 0.5f
      val midY = (top + bottom) * 0.5f
      val knob = w * 0.11f

      val path =
        Path().apply {
          moveTo(left + w * 0.08f, top)
          lineTo(midX - knob * 0.65f, top)
          cubicTo(
            midX - knob * 1.15f, top - knob * 1.45f,
            midX + knob * 1.15f, top - knob * 1.45f,
            midX + knob * 0.65f, top,
          )
          lineTo(right - w * 0.08f, top)
          quadraticTo(right, top, right, top + h * 0.08f)
          lineTo(right, midY - knob * 0.65f)
          cubicTo(
            right + knob * 1.45f, midY - knob * 1.15f,
            right + knob * 1.45f, midY + knob * 1.15f,
            right, midY + knob * 0.65f,
          )
          lineTo(right, bottom - h * 0.08f)
          quadraticTo(right, bottom, right - w * 0.08f, bottom)
          lineTo(left + w * 0.08f, bottom)
          quadraticTo(left, bottom, left, bottom - h * 0.08f)
          lineTo(left, top + h * 0.08f)
          quadraticTo(left, top, left + w * 0.08f, top)
          close()
        }

      drawPath(
        path = path,
        brush =
          Brush.linearGradient(
            colors = listOf(Color(0xFFA855F7), Color(0xFF6366F1), Color(0xFF38BDF8)),
            start = Offset(left, top),
            end = Offset(right, bottom),
          ),
      )
      drawPath(
        path = path,
        color = Color.White.copy(alpha = 0.42f),
        style = Stroke(width = w * 0.03f, cap = StrokeCap.Round, join = StrokeJoin.Round),
      )
    }
  }
}

/**
 * Celebratory glowing emerald checkmark ring matching Screen 4 (Connection Success).
 */
@Composable
internal fun SuccessCheckEmblem(
  modifier: Modifier = Modifier,
  size: Dp = 112.dp,
) {
  Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
    Canvas(modifier = Modifier.size(size)) {
      val w = this.size.width
      val h = this.size.height
      val center = Offset(w * 0.5f, h * 0.5f)
      drawCircle(
        brush =
          Brush.radialGradient(
            colors = listOf(Color(0xFF22C55E).copy(alpha = 0.42f), Color(0xFF10B981).copy(alpha = 0.14f), Color.Transparent),
            center = center,
            radius = w * 0.52f,
          ),
        radius = w * 0.52f,
        center = center,
      )
      drawCircle(
        brush = Brush.linearGradient(listOf(Color(0xFF4ADE80), Color(0xFF10B981))),
        radius = w * 0.30f,
        center = center,
        style = Stroke(width = w * 0.055f),
      )
      drawCircle(
        color = Color(0xFF16A34A).copy(alpha = 0.22f),
        radius = w * 0.27f,
        center = center,
      )
      // Confetti dots
      drawCircle(NeonCyan, radius = w * 0.025f, center = Offset(w * 0.14f, h * 0.26f))
      drawCircle(Color(0xFFFACC15), radius = w * 0.028f, center = Offset(w * 0.85f, h * 0.22f))
      drawCircle(NeonVioletBright, radius = w * 0.024f, center = Offset(w * 0.87f, h * 0.68f))
      drawCircle(Color(0xFF4ADE80), radius = w * 0.022f, center = Offset(w * 0.16f, h * 0.74f))
    }
    Icon(
      imageVector = Icons.Default.Check,
      contentDescription = "Connected",
      tint = Color(0xFF4ADE80),
      modifier = Modifier.size(size * 0.36f),
    )
  }
}

/**
 * Isometric stacked glowing server block matching Screen 7 (MCP Server Support hero card).
 */
@Composable
internal fun McpServerCubeGraphic(
  modifier: Modifier = Modifier,
  size: Dp = 84.dp,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    drawCircle(
      brush =
        Brush.radialGradient(
          colors = listOf(NeonViolet.copy(alpha = 0.38f), NeonCyan.copy(alpha = 0.15f), Color.Transparent),
          center = Offset(w * 0.5f, h * 0.5f),
          radius = w * 0.54f,
        ),
      radius = w * 0.54f,
      center = Offset(w * 0.5f, h * 0.5f),
    )

    val layers = 3
    for (idx in (layers - 1) downTo 0) {
      val topY = h * (0.20f + idx * 0.20f)
      val midX = w * 0.5f
      val halfW = w * 0.34f
      val halfH = h * 0.12f
      val depth = h * 0.11f

      val topDiamond =
        Path().apply {
          moveTo(midX, topY)
          lineTo(midX + halfW, topY + halfH)
          lineTo(midX, topY + halfH * 2f)
          lineTo(midX - halfW, topY + halfH)
          close()
        }
      val leftFace =
        Path().apply {
          moveTo(midX - halfW, topY + halfH)
          lineTo(midX, topY + halfH * 2f)
          lineTo(midX, topY + halfH * 2f + depth)
          lineTo(midX - halfW, topY + halfH + depth)
          close()
        }
      val rightFace =
        Path().apply {
          moveTo(midX, topY + halfH * 2f)
          lineTo(midX + halfW, topY + halfH)
          lineTo(midX + halfW, topY + halfH + depth)
          lineTo(midX, topY + halfH * 2f + depth)
          close()
        }

      drawPath(
        path = leftFace,
        color = Color(0xFF312E81),
      )
      drawPath(
        path = rightFace,
        color = Color(0xFF1E1B4B),
      )
      drawPath(
        path = topDiamond,
        brush = Brush.horizontalGradient(listOf(NeonViolet, ElectricBlue)),
      )
      drawPath(
        path = topDiamond,
        color = NeonCyan.copy(alpha = 0.55f),
        style = Stroke(width = w * 0.02f),
      )
      drawRoundRect(
        color = NeonCyan,
        topLeft = Offset(midX + halfW * 0.32f, topY + halfH * 1.65f),
        size = Size(w * 0.07f, h * 0.03f),
        cornerRadius = CornerRadius(4f, 4f),
      )
    }
  }
}



