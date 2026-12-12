package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.remote.ai.AiProviderRegistry
import com.example.data.remote.ai.SaveModelOutcome
import com.example.domain.model.AiAuthScheme
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiModelConnectionStatus
import com.example.domain.model.AiProtocol
import com.example.ui.components.PillTone
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.components.StatusPill
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.theme.GlassMidnightMid
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import androidx.compose.material.icons.filled.Tune

internal fun capabilityTone(capability: AiCapability): PillTone =
  when (capability) {
    AiCapability.CHAT -> PillTone.PRIMARY
    AiCapability.CODING -> PillTone.VIOLET
    AiCapability.VISION -> PillTone.PRIMARY
    AiCapability.IMAGE -> PillTone.VIOLET
    AiCapability.VIDEO -> PillTone.WARNING
    AiCapability.AUDIO -> PillTone.SUCCESS
    AiCapability.EMBEDDING -> PillTone.NEUTRAL
    AiCapability.RERANK -> PillTone.NEUTRAL
  }

internal fun statusPillTone(status: AiModelConnectionStatus): PillTone =
  when (status) {
    AiModelConnectionStatus.CONNECTED -> PillTone.SUCCESS
    AiModelConnectionStatus.FAILED -> PillTone.ERROR
    AiModelConnectionStatus.TESTING -> PillTone.PRIMARY
    AiModelConnectionStatus.DISCONNECTED -> PillTone.WARNING
    AiModelConnectionStatus.NOT_TESTED -> PillTone.NEUTRAL
  }

@Composable
internal fun ModelBadgeIcon(sizeDp: Int = 40) {
  Box(
    modifier =
      Modifier.size(sizeDp.dp)
        .clip(RoundedCornerShape(12.dp))
        .background(
          Brush.linearGradient(
            listOf(NeonCyan.copy(alpha = 0.22f), NeonViolet.copy(alpha = 0.16f))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = Icons.Default.Tune,
      contentDescription = null,
      tint = if (isDarkSurfaceTheme()) NeonCyan else MaterialTheme.colorScheme.primary,
      modifier = Modifier.size((sizeDp * 0.55f).dp),
    )
  }
}

@Composable
internal fun ValidationErrorBanner(message: String, tag: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
    modifier = Modifier.fillMaxWidth().testTag(tag),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Default.ErrorOutline,
        contentDescription = "Validation error",
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(18.dp),
      )
      Text(
        text = message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onErrorContainer,
      )
    }
  }
}

@Composable
internal fun SaveAndTestButtonLabel(isTesting: Boolean) {
  if (isTesting) {
    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
    Spacer(Modifier.width(8.dp))
    Text("Testing Model...", fontWeight = FontWeight.Bold)
  } else {
    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
    Spacer(Modifier.width(8.dp))
    Text("Save & Test", fontWeight = FontWeight.Bold)
  }
}

internal class HeaderDraft(
  initialKey: String = "",
  initialValue: String = "",
) {
  var key by mutableStateOf(initialKey)
  var value by mutableStateOf(initialValue)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun EditModelSheet(
  editingConfig: AiModelConfig,
  isBusy: Boolean,
  isTesting: Boolean,
  onDismiss: () -> Unit,
  onSaveAndTest: (
    editingModelId: String,
    customLabel: String,
    modelName: String,
    rawApiKey: String,
    rawBaseUrl: String,
    apiFormat: AiProtocol,
    authScheme: AiAuthScheme,
    capabilities: Set<AiCapability>,
    customHeaders: Map<String, String>,
    onCompleted: (SaveModelOutcome) -> Unit,
  ) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val availableFormats =
    remember(editingConfig.id) {
      buildList {
        addAll(AiProtocol.manualFormats())
        if (AiProtocol.GOOGLE_GEMINI !in this) add(AiProtocol.GOOGLE_GEMINI)
        if (editingConfig.resolvedProtocol !in this) add(editingConfig.resolvedProtocol)
      }
    }
  var apiFormat by rememberSaveable(editingConfig.id) {
    mutableStateOf(editingConfig.resolvedProtocol)
  }
  var authScheme by rememberSaveable(editingConfig.id) {
    mutableStateOf(editingConfig.authScheme)
  }
  var customLabel by rememberSaveable(editingConfig.id) {
    mutableStateOf(editingConfig.resolvedProviderName)
  }
  var modelName by rememberSaveable(editingConfig.id) {
    mutableStateOf(editingConfig.modelName)
  }
  var baseUrl by rememberSaveable(editingConfig.id) {
    mutableStateOf(editingConfig.baseUrl)
  }
  var selectedCaps by remember(editingConfig.id) {
    mutableStateOf(editingConfig.capabilities.ifEmpty { setOf(AiCapability.CHAT) })
  }
  var apiKey by rememberSaveable(editingConfig.id) { mutableStateOf("") }
  var keyVisible by rememberSaveable { mutableStateOf(false) }
  var validationError by remember(editingConfig.id) { mutableStateOf<String?>(null) }

  val headers = remember(editingConfig.id) {
    mutableStateListOf<HeaderDraft>().apply {
      editingConfig.customHeaders.forEach { (k, v) -> add(HeaderDraft(k, v)) }
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = if (isDarkSurfaceTheme()) GlassMidnightMid else MaterialTheme.colorScheme.surface,
    contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
    modifier = Modifier.statusBarsPadding().testTag("ai_edit_model_sheet"),
  ) {
    com.example.ui.components.ImeFirstBackHandler()
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .navigationBarsPadding()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Edit AI Model",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "Update model configuration, credentials, or headers and re-verify live connectivity.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      OutlinedTextField(
        value = modelName,
        onValueChange = {
          modelName = it
          validationError = null
        },
        label = { Text("Model Name / Model ID") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_edit_model_input"),
      )

      OutlinedTextField(
        value = baseUrl,
        onValueChange = {
          baseUrl = it
          validationError = null
        },
        label = { Text("Base URL") },
        placeholder = { Text("https://api.example.com/v1") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        modifier = Modifier.fillMaxWidth().testTag("ai_edit_url_input"),
      )

      if (authScheme != AiAuthScheme.NONE) {
        OutlinedTextField(
          value = apiKey,
          onValueChange = {
            apiKey = it
            validationError = null
          },
          label = {
            Text(
              if (editingConfig.hasKey)
                "API Key (${editingConfig.maskedKeyHint} — enter to replace)"
              else "API Key"
            )
          },
          singleLine = true,
          visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
          trailingIcon = {
            IconButton(
              onClick = { keyVisible = !keyVisible },
              modifier = Modifier.testTag("ai_edit_key_visibility_toggle"),
            ) {
              Icon(
                imageVector = if (keyVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                contentDescription = if (keyVisible) "Hide API Key" else "Show API Key",
              )
            }
          },
          modifier = Modifier.fillMaxWidth().testTag("ai_edit_key_input"),
        )
      }

      OutlinedTextField(
        value = customLabel,
        onValueChange = { customLabel = it },
        label = { Text("Connection Label (Optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("ai_edit_label_input"),
      )

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "API Format",
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          availableFormats.forEach { format ->
            FilterChip(
              selected = apiFormat == format,
              onClick = {
                apiFormat = format
                authScheme = AiProtocol.defaultAuthSchemeFor(format)
                validationError = null
              },
              label = { Text(format.displayLabel) },
              modifier = Modifier.testTag("ai_edit_format_${format.wireValue}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Authentication Scheme",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val schemes = (AiAuthScheme.manualSchemes() + authScheme).distinct()
          items(schemes) { scheme ->
            FilterChip(
              selected = authScheme == scheme,
              onClick = {
                authScheme = scheme
                validationError = null
              },
              label = { Text(scheme.displayLabel) },
              modifier = Modifier.testTag("ai_edit_auth_${scheme.wireValue}"),
            )
          }
        }
      }

      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Capabilities",
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.SemiBold,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          AiCapability.entries.forEach { cap ->
            val selected = cap in selectedCaps
            FilterChip(
              selected = selected,
              onClick = {
                selectedCaps =
                  if (selected && selectedCaps.size > 1) selectedCaps - cap
                  else selectedCaps + cap
              },
              label = { Text(cap.label) },
              modifier = Modifier.testTag("ai_edit_cap_${cap.wireValue}"),
            )
          }
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth().testTag("ai_edit_headers_section"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Custom Headers (Optional)",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
          )
          TextButton(
            onClick = { headers.add(HeaderDraft()) },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("ai_edit_add_header_button"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Add Header")
          }
        }

        headers.forEachIndexed { index, draft ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = draft.key,
              onValueChange = {
                draft.key = it
                validationError = null
              },
              label = { Text("Header") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("ai_edit_header_key_$index"),
            )
            OutlinedTextField(
              value = draft.value,
              onValueChange = {
                draft.value = it
                validationError = null
              },
              label = { Text("Value") },
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("ai_edit_header_value_$index"),
            )
            IconButton(
              onClick = { headers.removeAt(index) },
              modifier = Modifier.testTag("ai_edit_remove_header_$index"),
            ) {
              Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Remove header",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        }
      }

      validationError?.let { err ->
        ValidationErrorBanner(message = err, tag = "ai_edit_validation_error")
      }

      PrimaryGradientButton(
        onClick = {
          val headersMap =
            buildMap {
              headers.forEach { item ->
                if (item.key.isNotBlank() || item.value.isNotBlank()) {
                  put(item.key, item.value)
                }
              }
            }
          onSaveAndTest(
            editingConfig.id,
            customLabel,
            modelName,
            apiKey,
            baseUrl,
            apiFormat,
            authScheme,
            selectedCaps,
            headersMap,
          ) { outcome ->
            val err = outcome.validationError ?: outcome.testResult?.takeIf { !it.ok }?.errorMessage
            if (err != null) {
              validationError = err
            } else {
              onDismiss()
            }
          }
        },
        enabled = !isBusy,
        modifier = Modifier.fillMaxWidth().testTag("ai_edit_save_test_button"),
      ) {
        SaveAndTestButtonLabel(isTesting = isTesting)
      }
    }
  }
}
