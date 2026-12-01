package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.domain.model.AuthUiState
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowBrandMark

private enum class LegalDocumentType {
  TERMS,
  PRIVACY,
}

@Composable
fun AuthScreen(
  authState: AuthUiState,
  isFirebaseConfigured: Boolean,
  firebaseConfigError: String? = null,
  onGoogleSignInClick: () -> Unit,
  onRetryClick: () -> Unit,
  onContinueSandboxClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var legalDialog by remember { mutableStateOf<LegalDocumentType?>(null) }

  val isSelectingAccount = authState is AuthUiState.GoogleAccountSelection
  val isAuthenticating = authState is AuthUiState.Authenticating
  val isBusy = isSelectingAccount || isAuthenticating

  val bgBrush =
    Brush.verticalGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f),
          MaterialTheme.colorScheme.background,
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.30f),
        )
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(bgBrush)
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("welcome_sign_in_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 540.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      // Brand Header
      Row(verticalAlignment = Alignment.CenterVertically) {
        LwflowBrandMark(size = 48.dp)
        Spacer(Modifier.width(12.dp))
        Column {
          Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.auth_tagline),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      Text(
        text = stringResource(R.string.auth_welcome_heading),
        style = MaterialTheme.typography.headlineSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(6.dp))
      Text(
        text = stringResource(R.string.auth_welcome_description),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(14.dp))

      // Compact 2x2 Highlight Grid so Sign in with Google remains visible without scrolling
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CompactHighlightCard(
            icon = Icons.Default.AccountTree,
            title = "Visual Workflow Builder",
            subtitle = "Trigger-to-action DAGs",
            modifier = Modifier.weight(1f),
          )
          CompactHighlightCard(
            icon = Icons.Default.Hub,
            title = "MCP Hub & Custom APIs",
            subtitle = "Remote tools & webhooks",
            modifier = Modifier.weight(1f),
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          CompactHighlightCard(
            icon = Icons.Default.AutoAwesome,
            title = "AI Agents & Guardrails",
            subtitle = "Approval-gated runs",
            modifier = Modifier.weight(1f),
          )
          CompactHighlightCard(
            icon = Icons.Default.Shield,
            title = "Secure Credentials Vault",
            subtitle = "Keystore AES-256-GCM",
            modifier = Modifier.weight(1f),
          )
        }
      }

      Spacer(Modifier.height(16.dp))

      // Status / Error Feedback
      when (authState) {
        is AuthUiState.NetworkUnavailable -> {
          Surface(
            modifier = Modifier.fillMaxWidth().testTag("auth_network_error"),
            color = MaterialTheme.colorScheme.errorContainer,
            shape = MaterialTheme.shapes.medium,
          ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.WifiOff,
                  contentDescription = "Network unavailable",
                  tint = MaterialTheme.colorScheme.onErrorContainer,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                  text = authState.message,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onErrorContainer,
                )
              }
              OutlinedButton(
                onClick = onRetryClick,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("auth_retry_button"),
              ) {
                Text("Retry Sign-In")
              }
            }
          }
          Spacer(Modifier.height(12.dp))
        }
        is AuthUiState.AuthenticationFailed -> {
          ErrorStateCard(
            message = authState.message,
            onRetry = if (authState.isRetryable) onRetryClick else null,
            modifier = Modifier.testTag("auth_error_card"),
          )
          Spacer(Modifier.height(12.dp))
        }
        else -> Unit
      }

      // Sign-In Card
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text =
              if (isFirebaseConfigured) "Sign in to your LWflow Workspace"
              else "Workspace Authentication",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text =
              if (isFirebaseConfigured)
                "Choose an account from your device's Google account picker to sync workflows, connections, MCP servers, and execution logs."
              else
                firebaseConfigError?.takeIf { it.isNotBlank() }
                  ?: "Google Sign-In requires a valid Firebase OAuth configuration. You can launch Local Sandbox mode to build and test workflows locally.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(14.dp))

          if (isFirebaseConfigured) {
            GoogleSignInButton(
              isLoading = isBusy,
              loadingLabel =
                if (isSelectingAccount) "Choose a Google account…"
                else "Authenticating with LWflow…",
              onClick = onGoogleSignInClick,
              modifier = Modifier.fillMaxWidth().testTag("google_sign_in_button"),
            )
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
              onClick = onContinueSandboxClick,
              modifier =
                Modifier
                  .fillMaxWidth()
                  .defaultMinSize(minHeight = 48.dp)
                  .testTag("continue_offline_button"),
            ) {
              Text("Continue without an account (Local Sandbox)")
            }
          } else {
            Button(
              onClick = onContinueSandboxClick,
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("continue_offline_button"),
            ) {
              Text("Open Local Sandbox Workspace")
            }
            Spacer(Modifier.height(8.dp))
            GoogleSignInButton(
              isLoading = false,
              enabled = false,
              loadingLabel = "",
              disabledLabel = "Sign in with Google (Config Required)",
              onClick = {},
              modifier = Modifier.fillMaxWidth().testTag("google_sign_in_button"),
            )
          }

          Spacer(Modifier.height(10.dp))

          // Terms of Service & Privacy Policy Links
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            TextButton(
              onClick = { legalDialog = LegalDocumentType.TERMS },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terms_of_service_button"),
            ) {
              Text(
                text = stringResource(R.string.auth_terms_of_service),
                style = MaterialTheme.typography.labelMedium,
              )
            }
            Text(
              text = "•",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(
              onClick = { legalDialog = LegalDocumentType.PRIVACY },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("privacy_policy_button"),
            ) {
              Text(
                text = stringResource(R.string.auth_privacy_policy),
                style = MaterialTheme.typography.labelMedium,
              )
            }
          }
        }
      }
    }
  }

  legalDialog?.let { doc ->
    AlertDialog(
      onDismissRequest = { legalDialog = null },
      title = {
        Text(
          text =
            if (doc == LegalDocumentType.TERMS) stringResource(R.string.auth_terms_of_service)
            else stringResource(R.string.auth_privacy_policy),
          fontWeight = FontWeight.Bold,
        )
      },
      text = {
        Text(
          text =
            if (doc == LegalDocumentType.TERMS) {
              "LWflow provides mobile workflow orchestration, MCP server discovery, Chrome relay testing, and AI agent tools. You remain responsible for external API endpoints, webhooks, and third-party credentials configured in your workspace."
            } else {
              "LWflow authenticates you using Google Sign-In (OpenID Connect) and stores only your profile display name, email, workspace identifiers, and masked credential hints in Firebase Firestore. Raw API keys and session markers are protected on-device with Android Keystore AES-256-GCM encryption and are never logged or shared."
            },
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        TextButton(onClick = { legalDialog = null }) {
          Text("Close")
        }
      },
    )
  }
}

@Composable
private fun GoogleSignInButton(
  isLoading: Boolean,
  loadingLabel: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  disabledLabel: String? = null,
) {
  Surface(
    modifier = modifier.height(52.dp),
    shape = RoundedCornerShape(12.dp),
    color = if (enabled) Color.White else MaterialTheme.colorScheme.surfaceVariant,
    border =
      BorderStroke(
        width = 1.dp,
        color = if (enabled) Color(0xFFDADCE0) else MaterialTheme.colorScheme.outlineVariant,
      ),
    shadowElevation = if (enabled) 2.dp else 0.dp,
  ) {
    Button(
      onClick = onClick,
      enabled = enabled && !isLoading,
      shape = RoundedCornerShape(12.dp),
      colors =
        ButtonDefaults.buttonColors(
          containerColor = Color.Transparent,
          contentColor = Color(0xFF1F1F1F),
          disabledContainerColor = Color.Transparent,
          disabledContentColor = Color(0xFF5F6368),
        ),
      elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
      modifier = Modifier.fillMaxSize(),
    ) {
      if (isLoading) {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.5.dp,
          color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(10.dp))
        Text(
          text = loadingLabel,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      } else {
        GoogleLogoMark(size = 20.dp)
        Spacer(Modifier.width(12.dp))
        Text(
          text = disabledLabel ?: stringResource(R.string.auth_sign_in_with_google),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
private fun GoogleLogoMark(size: Dp) {
  Canvas(modifier = Modifier.size(size)) {
    val strokeWidth = this.size.width * 0.20f
    val inset = strokeWidth / 2f
    val arcSize = Size(this.size.width - strokeWidth, this.size.height - strokeWidth)
    val topLeft = Offset(inset, inset)

    // Blue top-right & crossbar
    drawArc(
      color = Color(0xFF4285F4),
      startAngle = -42f,
      sweepAngle = 84f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Green bottom
    drawArc(
      color = Color(0xFF34A853),
      startAngle = 42f,
      sweepAngle = 104f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Yellow left
    drawArc(
      color = Color(0xFFFBBC05),
      startAngle = 146f,
      sweepAngle = 68f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Red top
    drawArc(
      color = Color(0xFFEA4335),
      startAngle = 214f,
      sweepAngle = 104f,
      useCenter = false,
      topLeft = topLeft,
      size = arcSize,
      style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
    )
    // Horizontal bar of the G
    val midY = this.size.height * 0.5f
    drawLine(
      color = Color(0xFF4285F4),
      start = Offset(this.size.width * 0.52f, midY),
      end = Offset(this.size.width - inset * 0.5f, midY),
      strokeWidth = strokeWidth,
      cap = StrokeCap.Butt,
    )
  }
}

@Composable
private fun CompactHighlightCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
    shape = MaterialTheme.shapes.medium,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Row(
      modifier = Modifier.padding(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = title,
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
