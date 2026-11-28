package com.example.auth.presentation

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.auth.domain.model.AuthUiState
import com.example.ui.components.LwflowBrandMark

@Composable
fun AccountSetupScreen(
  authState: AuthUiState,
  modifier: Modifier = Modifier,
) {
  val isLoadingWorkspace = authState is AuthUiState.LoadingWorkspace
  val headline =
    if (isLoadingWorkspace) "Loading your LWflow workspace"
    else "Setting up your LWflow account"
  val subtitle =
    if (isLoadingWorkspace) "Restoring active workspace, workflows, and integration settings..."
    else "Verifying Google profile and provisioning your default workspace..."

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
        .windowInsetsPadding(WindowInsets.safeDrawing)
        .testTag("account_setup_screen"),
    contentAlignment = Alignment.Center,
  ) {
    Card(
      modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(24.dp),
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
      Column(
        modifier = Modifier.fillMaxWidth().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          LwflowBrandMark(size = 44.dp)
          Spacer(Modifier.width(12.dp))
          Column {
            Text(
              text = headline,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
              text = subtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        SetupStepRow(
          label = "Google identity verified",
          completed = true,
          inProgress = false,
        )
        SetupStepRow(
          label = "Account & operator profile",
          completed = isLoadingWorkspace,
          inProgress = !isLoadingWorkspace,
        )
        SetupStepRow(
          label = "Workspace & preferences",
          completed = false,
          inProgress = isLoadingWorkspace,
        )

        Spacer(Modifier.height(2.dp))
      }
    }
  }
}

@Composable
private fun SetupStepRow(
  label: String,
  completed: Boolean,
  inProgress: Boolean,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    when {
      completed -> {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = "Completed",
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(20.dp),
        )
      }
      inProgress -> {
        CircularProgressIndicator(
          modifier = Modifier.size(20.dp),
          strokeWidth = 2.5.dp,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      else -> {
        Box(modifier = Modifier.size(20.dp))
      }
    }
    Spacer(Modifier.width(12.dp))
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color =
        if (completed || inProgress) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
      fontWeight = if (inProgress) FontWeight.SemiBold else FontWeight.Normal,
    )
  }
}
