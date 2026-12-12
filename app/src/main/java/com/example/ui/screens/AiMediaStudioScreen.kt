package com.example.ui.screens

import android.content.ContentValues
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.model.AiCapability
import com.example.domain.model.AiModelConfig
import com.example.domain.model.AiProtocol
import com.example.ui.components.LwflowGlassCanvas
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.library.media.LwflowBoundVideoPlayer
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.viewmodel.AiMediaStudioState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiMediaStudioScreen(
  mediaState: AiMediaStudioState,
  configuredModels: List<AiModelConfig>,
  selectedModelName: String,
  onGenerateImage: (prompt: String, aspectRatio: String, size: String, modelIdOrName: String?) -> Unit,
  onGenerateVideo: (prompt: String, aspectRatio: String, durationSeconds: Int, modelIdOrName: String?) -> Unit,
  onPollVideoStatus: (modelIdOrName: String?) -> Unit,
  onClearError: () -> Unit,
  onOpenAiModels: () -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var imagePrompt by rememberSaveable { mutableStateOf("") }
  var imageAspect by rememberSaveable { mutableStateOf("1:1") }
  var videoPrompt by rememberSaveable { mutableStateOf("") }
  var videoAspect by rememberSaveable { mutableStateOf("16:9") }
  var videoDuration by rememberSaveable { mutableIntStateOf(5) }
  var savedGalleryStatus by remember { mutableStateOf<String?>(null) }

  val imageModels =
    remember(configuredModels) {
      configuredModels.filter {
        it.isUsableForInference &&
          (it.supports(AiCapability.IMAGE) ||
            it.resolvedProtocol in setOf(AiProtocol.GOOGLE_GEMINI, AiProtocol.GOOGLE_AI_STUDIO, AiProtocol.OPENAI_COMPATIBLE))
      }
    }
  val videoModels =
    remember(configuredModels) {
      configuredModels.filter {
        it.isUsableForInference &&
          (it.supports(AiCapability.VIDEO) ||
            it.resolvedProtocol in setOf(AiProtocol.GOOGLE_GEMINI, AiProtocol.GOOGLE_AI_STUDIO))
      }
    }

  var chosenImageModelId by remember(imageModels, selectedModelName) {
    mutableStateOf(
      imageModels.firstOrNull { it.supports(AiCapability.IMAGE) }?.id
        ?: imageModels.firstOrNull { it.modelName == selectedModelName }?.id
        ?: imageModels.firstOrNull()?.id
    )
  }
  var chosenVideoModelId by remember(videoModels, selectedModelName) {
    mutableStateOf(
      videoModels.firstOrNull { it.supports(AiCapability.VIDEO) }?.id
        ?: videoModels.firstOrNull { it.modelName == selectedModelName }?.id
        ?: videoModels.firstOrNull()?.id
    )
  }

  val usableCount = configuredModels.count { it.isUsableForInference }
  val activeTabModelLabel =
    if (selectedTab == 0) {
      imageModels.firstOrNull { it.id == chosenImageModelId }?.let { "${it.resolvedProviderName}: ${it.modelName}" }
    } else {
      videoModels.firstOrNull { it.id == chosenVideoModelId }?.let { "${it.resolvedProviderName}: ${it.modelName}" }
    }

  LwflowGlassCanvas {
    Scaffold(
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets(0, 0, 0, 0),
      topBar = {
        TopAppBar(
          title = {
            Column {
              Text("AI Media Studio", style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                text =
                  activeTabModelLabel
                    ?: if (usableCount > 0) "Active: ${selectedModelName.ifBlank { "Connected" }}"
                    else "Configure Image/Video provider in AI Models",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          },
          navigationIcon = {
            IconButton(
              onClick = onBack,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("media_studio_back_button"),
            ) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
          },
          actions = {
            IconButton(
              onClick = onOpenAiModels,
              modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("media_studio_models_button"),
            ) {
              Icon(Icons.Default.Settings, contentDescription = "Configure AI Models")
            }
          },
          colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
      },
    ) { innerPadding ->
      Column(
        modifier =
          Modifier.fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        TabRow(selectedTabIndex = selectedTab, containerColor = Color.Transparent, contentColor = NeonCyan) {
          Tab(
            selected = selectedTab == 0,
            onClick = { selectedTab = 0 },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("media_tab_image"),
            icon = { Icon(Icons.Default.Image, contentDescription = null) },
            text = { Text("Image Gen") },
          )
          Tab(
            selected = selectedTab == 1,
            onClick = { selectedTab = 1 },
            modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("media_tab_video"),
            icon = { Icon(Icons.Default.Movie, contentDescription = null) },
            text = { Text("Video Gen") },
          )
        }

        if (!mediaState.errorMessage.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.9f),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(
                mediaState.errorMessage,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              OutlinedButton(onClick = onClearError) { Text("Dismiss") }
            }
          }
        }

        if (selectedTab == 0) {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("AI Image Generation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Generates images via connected image providers (Black Forest Labs FLUX, Stability AI, Ideogram, fal.ai, OpenAI, Google Gemini, AI Studio).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (imageModels.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(imageModels.size) { idx ->
                    val m = imageModels[idx]
                    FilterChip(
                      selected = chosenImageModelId == m.id,
                      onClick = { chosenImageModelId = m.id },
                      label = { Text("${m.modelName} (${m.resolvedProviderName})") },
                    )
                  }
                }
              }
              OutlinedTextField(
                value = imagePrompt,
                onValueChange = { imagePrompt = it },
                modifier = Modifier.fillMaxWidth().testTag("media_image_prompt_input"),
                label = { Text("Describe the image") },
                placeholder = { Text("Clean isometric illustration of an automated data pipeline glowing with cyan and violet light") },
                minLines = 3,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("1:1" to "1024x1024", "16:9" to "1792x1024", "9:16" to "1024x1792").forEach { (ratio, _) ->
                  FilterChip(
                    selected = imageAspect == ratio,
                    onClick = { imageAspect = ratio },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(ratio) },
                  )
                }
              }
              PrimaryGradientButton(
                onClick = {
                  val size =
                    when (imageAspect) {
                      "16:9" -> "1792x1024"
                      "9:16" -> "1024x1792"
                      else -> "1024x1024"
                    }
                  savedGalleryStatus = null
                  onGenerateImage(imagePrompt, imageAspect, size, chosenImageModelId)
                },
                enabled = imagePrompt.isNotBlank() && !mediaState.isGeneratingImage,
                modifier = Modifier.fillMaxWidth().testTag("media_generate_image_btn"),
              ) {
                if (mediaState.isGeneratingImage) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                  Spacer(Modifier.width(8.dp))
                  Text("Generating Image...")
                } else {
                  Text("Generate Image")
                }
              }
            }
          }

          val imgResult = mediaState.generatedImage
          if (imgResult != null) {
            val bitmap =
              remember(imgResult.dataBase64) {
                runCatching {
                  val bytes = Base64.decode(imgResult.dataBase64, Base64.DEFAULT)
                  BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
              }
            LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth().testTag("media_image_result_card")) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                  "Generated by ${imgResult.modelUsed} (${imgResult.latencyMs}ms)",
                  style = MaterialTheme.typography.labelLarge,
                  color = NeonCyan,
                )
                if (bitmap != null) {
                  Image(
                    bitmap = bitmap,
                    contentDescription = "AI generated image preview",
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit,
                  )
                }
                OutlinedButton(
                  onClick = {
                    val saved =
                      runCatching {
                        val bytes = Base64.decode(imgResult.dataBase64, Base64.DEFAULT)
                        val name = "lwflow_${System.currentTimeMillis()}.png"
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                          val values =
                            ContentValues().apply {
                              put(MediaStore.Images.Media.DISPLAY_NAME, name)
                              put(MediaStore.Images.Media.MIME_TYPE, imgResult.mimeType)
                              put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/LWflow")
                            }
                          val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                          if (uri != null) {
                            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                            true
                          } else {
                            false
                          }
                        } else {
                          false
                        }
                      }.getOrDefault(false)
                    savedGalleryStatus = if (saved) "Saved image to Pictures/LWflow" else "Image preview ready"
                  },
                  modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("media_save_image_btn"),
                ) {
                  Icon(Icons.Default.Download, contentDescription = null)
                  Spacer(Modifier.width(6.dp))
                  Text("Save to Pictures")
                }
                savedGalleryStatus?.takeIf { it.isNotBlank() }?.let { statusText ->
                  Text(statusText, style = MaterialTheme.typography.labelSmall, color = NeonViolet)
                }
              }
            }
          }
        } else {
          LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Text("AI Video Generation", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
              Text(
                "Starts an asynchronous video generation job via connected video providers (Gemini Veo, Google AI Studio, Runway, Luma, Kling, Replicate).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              if (videoModels.isNotEmpty()) {
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(videoModels.size) { idx ->
                    val m = videoModels[idx]
                    FilterChip(
                      selected = chosenVideoModelId == m.id,
                      onClick = { chosenVideoModelId = m.id },
                      label = { Text("${m.modelName} (${m.resolvedProviderName})") },
                    )
                  }
                }
              }
              OutlinedTextField(
                value = videoPrompt,
                onValueChange = { videoPrompt = it },
                modifier = Modifier.fillMaxWidth().testTag("media_video_prompt_input"),
                label = { Text("Describe the video scene") },
                placeholder = { Text("Smooth orbital camera flythrough over a futuristic dark glass data center") },
                minLines = 3,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("16:9", "9:16").forEach { ratio ->
                  FilterChip(
                    selected = videoAspect == ratio,
                    onClick = { videoAspect = ratio },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(ratio) },
                  )
                }
                listOf(4, 5, 8).forEach { secs ->
                  FilterChip(
                    selected = videoDuration == secs,
                    onClick = { videoDuration = secs },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text("${secs}s") },
                  )
                }
              }
              PrimaryGradientButton(
                onClick = { onGenerateVideo(videoPrompt, videoAspect, videoDuration, chosenVideoModelId) },
                enabled = videoPrompt.isNotBlank() && !mediaState.isGeneratingVideo,
                modifier = Modifier.fillMaxWidth().testTag("media_generate_video_btn"),
              ) {
                if (mediaState.isGeneratingVideo) {
                  CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                  Spacer(Modifier.width(8.dp))
                  Text("Submitting Job...")
                } else {
                  Text("Start Video Generation")
                }
              }
            }
          }

          val job = mediaState.videoJob
          if (job != null) {
            LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth().testTag("media_video_job_card")) {
              Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Video Job Status: ${job.status}", style = MaterialTheme.typography.titleSmall, color = NeonCyan)
                Text(
                  "Operation: ${job.operationName}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!job.errorMessage.isNullOrBlank()) {
                  Text(job.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (job.status == "PROCESSING") {
                  OutlinedButton(
                    onClick = { onPollVideoStatus(chosenVideoModelId) },
                    enabled = !mediaState.isPollingVideo,
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("media_poll_video_btn"),
                  ) {
                    Icon(Icons.Default.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(if (mediaState.isPollingVideo) "Checking..." else "Check Video Status")
                  }
                }
                if (!job.videoUri.isNullOrBlank()) {
                  val parsedUri = remember(job.videoUri) { Uri.parse(job.videoUri) }
                  Text("Video URI Ready", style = MaterialTheme.typography.labelMedium, color = NeonViolet)
                  LwflowBoundVideoPlayer(
                    videoUri = parsedUri,
                    title = "Generated Video Preview",
                    modifier = Modifier.fillMaxWidth(),
                  )
                  OutlinedButton(
                    onClick = {
                      runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, parsedUri))
                      }
                    },
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("media_open_video_btn"),
                  ) {
                    Icon(Icons.Default.OpenInBrowser, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Open Generated Video")
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}
