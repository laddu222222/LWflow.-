package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Quiz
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
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
          MaterialTheme.colorScheme.background,
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.24f),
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
            text = "Learn · Build · Automate",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }

      Spacer(Modifier.height(28.dp))

      Text(
        text = "Master workflow automation from first trigger to AI agents.",
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
      Spacer(Modifier.height(10.dp))
      Text(
        text =
          "Follow a structured 10-category, 50-milestone, 500-section curriculum with guided JSON examples, knowledge checks, and synced cloud progress.",
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(Modifier.height(24.dp))

      HighlightRow(
        icon = Icons.Default.AccountTree,
        title = "500 Structured Sections",
        subtitle = "10 progressive categories from fundamentals to production projects.",
      )
      Spacer(Modifier.height(12.dp))
      HighlightRow(
        icon = Icons.Default.Quiz,
        title = "Hands-On Practice & Quizzes",
        subtitle = "Step-by-step walkthroughs, copyable payloads, and knowledge checks.",
      )
      Spacer(Modifier.height(12.dp))
      HighlightRow(
        icon = Icons.Default.CloudSync,
        title = "Synced Across Devices",
        subtitle = "Your completed sections, bookmarks, and private notes stay in sync.",
      )

      Spacer(Modifier.height(28.dp))

      if (!isFirebaseConfigured) {
        ErrorStateCard(
          message =
            "Cloud sign-in is unavailable because Firebase (google-services.json) is missing or uses placeholder values. You can still browse all 500 sections offline."
        )
        Spacer(Modifier.height(16.dp))
      } else if (errorMessage != null) {
        ErrorStateCard(message = errorMessage!!)
        Spacer(Modifier.height(16.dp))
      }

      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = if (isFirebaseConfigured) "Sign in to start learning" else "Offline curriculum mode",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(Modifier.height(4.dp))
          Text(
            text =
              if (isFirebaseConfigured)
                "Use your Google account to save progress, bookmarks, notes, and quiz scores."
              else
                "Explore all 10 categories, 50 milestones, 500 sections, and local progress without cloud sync.",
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
              Text("Explore Curriculum Offline")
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
