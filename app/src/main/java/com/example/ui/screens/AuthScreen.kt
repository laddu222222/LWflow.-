package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.remote.attemptAutoSignIn
import com.example.data.remote.onGoogleSignInClicked
import com.example.data.remote.safeCredentialManager
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowBrandMark

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
  modifier: Modifier = Modifier,
  isFirebaseConfigured: Boolean = true,
  onContinueOffline: () -> Unit = {},
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { safeCredentialManager(context) }

  var isCheckingAutoSignIn by remember { mutableStateOf(isFirebaseConfigured) }
  var isSigningIn by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  LaunchedEffect(isFirebaseConfigured) {
    if (!isFirebaseConfigured) {
      isCheckingAutoSignIn = false
      return@LaunchedEffect
    }
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {
        isCheckingAutoSignIn = false
        onAuthSuccess()
      },
      onUnauthenticated = { isCheckingAutoSignIn = false },
      scope = scope,
    )
  }

  val bgBrush =
    Brush.verticalGradient(
      colors =
        listOf(
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          MaterialTheme.colorScheme.background,
          MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f),
        )
    )

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(bgBrush)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.Center,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 520.dp)
          .fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp, vertical = 28.dp),
      horizontalAlignment = Alignment.Start,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        LwflowBrandMark(size = 52.dp)
        Spacer(Modifier.width(14.dp))
        Column {
          Text(
            text = "LWflow",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = "Connect apps. Build workflows. Automate work.",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(Modifier.height(26.dp))

      Text(
        text = "Mobile workflow orchestration, MCP servers, and AI agents.",
        style = MaterialTheme.typography.headlineLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text =
          "Design trigger-to-action pipelines, connect SaaS & social apps, test HTTPS webhooks, discover remote MCP tools, and run Gemini agents in your cloud workspace.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(22.dp))

      HighlightRow(
        icon = Icons.Default.AccountTree,
        title = "Visual Workflow Builder",
        subtitle = "Triggers, branching logic, HTTP actions, and DAG validation on mobile & tablet.",
      )
      Spacer(Modifier.height(12.dp))
      HighlightRow(
        icon = Icons.Default.Hub,
        title = "MCP Hub & Custom APIs",
        subtitle = "Connect Streamable HTTP / SSE MCP servers, discover tools, and test live webhooks.",
      )
      Spacer(Modifier.height(12.dp))
      HighlightRow(
        icon = Icons.Default.AutoAwesome,
        title = "Gemini AI Agents & Guardrails",
        subtitle = "Run Firebase AI Logic agents with tool allowlists and approval policies.",
      )
      Spacer(Modifier.height(12.dp))
      HighlightRow(
        icon = Icons.Default.Shield,
        title = "Android Keystore Secrets Vault",
        subtitle = "API keys and tokens stay AES-256-GCM encrypted locally; only masked hints sync.",
      )

      Spacer(Modifier.height(26.dp))

      if (!isFirebaseConfigured) {
        ErrorStateCard(
          message =
            "Cloud sign-in is unavailable because Firebase config (google-services.json) is missing or uses placeholder values. You can launch Local Sandbox mode to build workflows and test live HTTPS/MCP endpoints."
        )
        Spacer(Modifier.height(14.dp))
      } else if (errorMessage != null) {
        ErrorStateCard(message = errorMessage!!)
        Spacer(Modifier.height(14.dp))
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = if (isFirebaseConfigured) "Sign in to your LWflow Workspace" else "Local Sandbox Mode",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text =
              if (isFirebaseConfigured)
                "Authenticate with Google to sync workflows, connections, MCP servers, and execution logs."
              else
                "Build workflows, test HTTPS requests, and connect remote MCP servers locally without Firebase cloud sync.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(16.dp))
          if (isFirebaseConfigured) {
            Button(
              onClick = {
                errorMessage = null
                isSigningIn = true
                onGoogleSignInClicked(
                  context = context,
                  credentialManager = credentialManager,
                  onAuthSuccess = {
                    isSigningIn = false
                    onAuthSuccess()
                  },
                  onAuthError = { msg ->
                    isSigningIn = false
                    errorMessage = msg
                  },
                  scope = scope,
                  onAuthCancelled = { isSigningIn = false },
                )
              },
              enabled = !isSigningIn && !isCheckingAutoSignIn,
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("google_sign_in_button"),
            ) {
              if (isSigningIn || isCheckingAutoSignIn) {
                CircularProgressIndicator(
                  modifier = Modifier.size(22.dp),
                  strokeWidth = 2.5.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(Modifier.width(10.dp))
                Text(if (isCheckingAutoSignIn) "Checking session..." else "Signing in...")
              } else {
                Text("Sign in with Google")
              }
            }
          } else {
            Button(
              onClick = onContinueOffline,
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("continue_offline_button"),
            ) {
              Text("Open Local Sandbox Workspace")
            }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
              onClick = {},
              enabled = false,
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("google_sign_in_button"),
            ) {
              Text("Google Sign-In Unavailable")
            }
          }
        }
      }
    }
  }
}

@Composable
private fun HighlightRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Top,
  ) {
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      shape = MaterialTheme.shapes.small,
      modifier = Modifier.size(40.dp),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
    Spacer(Modifier.width(12.dp))
    Column {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
