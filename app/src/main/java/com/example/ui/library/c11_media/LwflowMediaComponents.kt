package com.example.ui.library.media

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.ui.components.LwflowGlassCard
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Category 11 — Media Components
 * Zero-permission Photo Picker Upload Zone, Image Viewer, Gallery, Native VideoView & MediaPlayer
 * transport shells, PdfRenderer Document Viewer, Voice Recorder trigger, File Attachment row,
 * and Transfer Progress card.
 */

fun formatMediaDurationMs(ms: Long): String {
  val totalSec = (ms.coerceAtLeast(0L) / 1000L)
  val mins = totalSec / 60L
  val secs = totalSec % 60L
  val minStr = if (mins < 10) "0$mins" else "$mins"
  val secStr = if (secs < 10) "0$secs" else "$secs"
  return "$minStr:$secStr"
}

fun clampPdfPageIndex(requested: Int, pageCount: Int): Int {
  if (pageCount <= 0) return 0
  return requested.coerceIn(0, pageCount - 1)
}

@Composable
fun LwflowMediaUploadZone(
  title: String,
  subtitle: String,
  onPickMedia: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.fillMaxWidth().clickable(onClick = onPickMedia),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(LwflowSpacing.lg),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
    ) {
      LwflowIcon(icon = LwflowIcons.Upload, contentDescription = null, size = LwflowIconSize.XL, tint = MaterialTheme.colorScheme.primary)
      Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      LwflowButton(label = "Choose File", onClick = onPickMedia, variant = LwflowVariant.SOFT)
    }
  }
}

/**
 * Zero-permission Android Photo Picker wrapper built around ActivityResultContracts.PickVisualMedia.
 */
@Composable
fun LwflowPhotoPickerUploadZone(
  title: String = "Pick Image or Video",
  subtitle: String = "Uses Android Photo Picker (no storage permission needed)",
  mediaType: ActivityResultContracts.PickVisualMedia.VisualMediaType =
    ActivityResultContracts.PickVisualMedia.ImageAndVideo,
  onPickedUri: (Uri) -> Unit,
  modifier: Modifier = Modifier,
) {
  val launcher =
    rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
      if (uri != null) onPickedUri(uri)
    }
  LwflowMediaUploadZone(
    title = title,
    subtitle = subtitle,
    onPickMedia = { launcher.launch(PickVisualMediaRequest(mediaType)) },
    modifier = modifier,
  )
}

@Composable
fun LwflowImageViewerCard(
  imageUrl: String,
  title: String,
  modifier: Modifier = Modifier,
  onDownload: (() -> Unit)? = null,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column {
      AsyncImage(
        model = imageUrl,
        contentDescription = title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxWidth().height(180.dp),
      )
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (onDownload != null) {
          IconButton(onClick = onDownload, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
            LwflowIcon(icon = LwflowIcons.Download, contentDescription = "Save image")
          }
        }
      }
    }
  }
}

@Composable
fun LwflowMediaGallery(
  urls: List<String>,
  onSelectUrl: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyRow(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
    items(urls) { url ->
      AsyncImage(
        model = url,
        contentDescription = "Gallery image",
        contentScale = ContentScale.Crop,
        modifier =
          Modifier
            .size(84.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable { onSelectUrl(url) },
      )
    }
  }
}

@Composable
fun LwflowMediaPlayerBar(
  title: String,
  isVideo: Boolean,
  isPlaying: Boolean,
  progress: Float,
  durationLabel: String,
  onTogglePlay: () -> Unit,
  onSeek: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      LwflowSlotRow(
        leading = {
          LwflowIcon(
            icon = if (isVideo) LwflowIcons.Video else LwflowIcons.Volume2,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        trailing = {
          Text(durationLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        },
      ) {
        Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
      }
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onTogglePlay, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
          LwflowIcon(
            icon = if (isPlaying) LwflowIcons.Pause else LwflowIcons.Play,
            contentDescription = if (isPlaying) "Pause" else "Play",
          )
        }
        Slider(
          value = progress.coerceIn(0f, 1f),
          onValueChange = onSeek,
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

/**
 * Native Android MediaPlayer audio player bound to an audio Uri (content:// or https://).
 */
@Composable
fun LwflowBoundAudioPlayer(
  audioUri: Uri?,
  title: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var isPrepared by remember(audioUri) { mutableStateOf(false) }
  var isPlaying by remember(audioUri) { mutableStateOf(false) }
  var durationMs by remember(audioUri) { mutableLongStateOf(0L) }
  var positionMs by remember(audioUri) { mutableLongStateOf(0L) }
  var errorText by remember(audioUri) { mutableStateOf<String?>(null) }

  val player =
    remember(audioUri) {
      if (audioUri == null) null
      else {
        runCatching {
          MediaPlayer().apply {
            setAudioAttributes(
              AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .build(),
            )
            setDataSource(context, audioUri)
            setOnPreparedListener { mp ->
              durationMs = mp.duration.toLong().coerceAtLeast(0L)
              isPrepared = true
            }
            setOnCompletionListener {
              isPlaying = false
              positionMs = durationMs
            }
            setOnErrorListener { _, what, extra ->
              errorText = "Audio playback error ($what/$extra)"
              isPlaying = false
              true
            }
            prepareAsync()
          }
        }.onFailure { err ->
          errorText = err.message ?: "Unable to load audio source"
        }.getOrNull()
      }
    }

  DisposableEffect(player) {
    onDispose {
      runCatching {
        if (player?.isPlaying == true) player.stop()
        player?.release()
      }
    }
  }

  LaunchedEffect(player, isPlaying) {
    while (player != null && isPlaying) {
      positionMs = runCatching { player.currentPosition.toLong() }.getOrDefault(positionMs)
      delay(250L)
    }
  }

  Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
    val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
    val label =
      when {
        audioUri == null -> "No audio loaded"
        !isPrepared && errorText == null -> "Buffering..."
        else -> "${formatMediaDurationMs(positionMs)} / ${formatMediaDurationMs(durationMs)}"
      }
    LwflowMediaPlayerBar(
      title = title,
      isVideo = false,
      isPlaying = isPlaying,
      progress = progress,
      durationLabel = label,
      onTogglePlay = {
        val mp = player ?: return@LwflowMediaPlayerBar
        if (!isPrepared) return@LwflowMediaPlayerBar
        if (mp.isPlaying) {
          mp.pause()
          isPlaying = false
        } else {
          mp.start()
          isPlaying = true
        }
      },
      onSeek = { ratio ->
        val mp = player ?: return@LwflowMediaPlayerBar
        if (isPrepared && durationMs > 0L) {
          val targetMs = (ratio.coerceIn(0f, 1f) * durationMs).toInt()
          mp.seekTo(targetMs)
          positionMs = targetMs.toLong()
        }
      },
    )
    if (!errorText.isNullOrBlank()) {
      Text(
        text = errorText.orEmpty(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.error,
      )
    }
  }
}

/**
 * Native Android VideoView player bound to a video Uri with integrated transport controls.
 */
@Composable
fun LwflowBoundVideoPlayer(
  videoUri: Uri,
  title: String = "Video Preview",
  modifier: Modifier = Modifier,
) {
  var videoViewRef by remember(videoUri) { mutableStateOf<VideoView?>(null) }
  var isPlaying by remember(videoUri) { mutableStateOf(false) }
  var isPrepared by remember(videoUri) { mutableStateOf(false) }
  var durationMs by remember(videoUri) { mutableLongStateOf(0L) }
  var positionMs by remember(videoUri) { mutableLongStateOf(0L) }
  var errorText by remember(videoUri) { mutableStateOf<String?>(null) }

  LaunchedEffect(videoViewRef, isPlaying) {
    while (videoViewRef != null && isPlaying) {
      positionMs = runCatching { videoViewRef?.currentPosition?.toLong() ?: 0L }.getOrDefault(positionMs)
      delay(300L)
    }
  }

  DisposableEffect(videoUri) {
    onDispose {
      runCatching { videoViewRef?.stopPlayback() }
    }
  }

  LwflowGlassCard(modifier = modifier.fillMaxWidth().testTag("lwflow_bound_video_player")) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.medium)
            .background(Color.Black),
        contentAlignment = Alignment.Center,
      ) {
        AndroidView(
          factory = { ctx ->
            VideoView(ctx).apply {
              setVideoURI(videoUri)
              setOnPreparedListener { mp ->
                durationMs = mp.duration.toLong().coerceAtLeast(0L)
                isPrepared = true
                errorText = null
              }
              setOnCompletionListener {
                isPlaying = false
                positionMs = durationMs
              }
              setOnErrorListener { _, what, extra ->
                errorText = "Unable to stream video ($what/$extra)"
                isPlaying = false
                true
              }
              videoViewRef = this
            }
          },
          update = { view -> videoViewRef = view },
          modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f),
        )
        if (!isPrepared && errorText == null) {
          CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
        }
      }
      val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
      val durationText =
        if (isPrepared) "${formatMediaDurationMs(positionMs)} / ${formatMediaDurationMs(durationMs)}"
        else "Loading..."
      LwflowMediaPlayerBar(
        title = title,
        isVideo = true,
        isPlaying = isPlaying,
        progress = progress,
        durationLabel = durationText,
        onTogglePlay = {
          val vv = videoViewRef ?: return@LwflowMediaPlayerBar
          if (!isPrepared) return@LwflowMediaPlayerBar
          if (vv.isPlaying) {
            vv.pause()
            isPlaying = false
          } else {
            vv.start()
            isPlaying = true
          }
        },
        onSeek = { ratio ->
          val vv = videoViewRef ?: return@LwflowMediaPlayerBar
          if (isPrepared && durationMs > 0L) {
            val targetMs = (ratio.coerceIn(0f, 1f) * durationMs).toInt()
            vv.seekTo(targetMs)
            positionMs = targetMs.toLong()
          }
        },
      )
      if (!errorText.isNullOrBlank()) {
        Text(
          text = errorText.orEmpty(),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.error,
        )
      }
    }
  }
}

/**
 * Native Android PdfRenderer document viewer supporting content:// PDF Uris picked via OpenDocument.
 */
@Composable
fun LwflowPdfDocumentViewerCard(
  pdfUri: Uri?,
  title: String = "PDF Document Viewer",
  onPickPdf: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var pageIndex by remember(pdfUri) { mutableIntStateOf(0) }
  var pageCount by remember(pdfUri) { mutableIntStateOf(0) }
  var pageBitmap by remember(pdfUri) { mutableStateOf<Bitmap?>(null) }
  var isLoading by remember(pdfUri) { mutableStateOf(false) }
  var errorMessage by remember(pdfUri) { mutableStateOf<String?>(null) }

  LaunchedEffect(pdfUri, pageIndex) {
    if (pdfUri == null) {
      pageBitmap = null
      pageCount = 0
      errorMessage = null
      return@LaunchedEffect
    }
    isLoading = true
    errorMessage = null
    val result =
      withContext(Dispatchers.IO) {
        runCatching {
          val pfd =
            context.contentResolver.openFileDescriptor(pdfUri, "r")
              ?: error("Cannot open PDF file descriptor")
          pfd.use { descriptor ->
            PdfRenderer(descriptor).use { renderer ->
              val total = renderer.pageCount
              val clamped = clampPdfPageIndex(pageIndex, total)
              if (total <= 0) {
                Pair(0, null)
              } else {
                renderer.openPage(clamped).use { page ->
                  val widthPx = (page.width * 2).coerceIn(320, 1440)
                  val heightPx = ((page.height.toFloat() / page.width.coerceAtLeast(1)) * widthPx).toInt().coerceIn(240, 2048)
                  val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
                  bmp.eraseColor(android.graphics.Color.WHITE)
                  page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  Pair(total, bmp)
                }
              }
            }
          }
        }
      }
    isLoading = false
    result
      .onSuccess { (total, bmp) ->
        pageCount = total
        pageIndex = clampPdfPageIndex(pageIndex, total)
        pageBitmap = bmp
      }
      .onFailure { err ->
        errorMessage = err.message ?: "Failed to render PDF"
      }
  }

  LwflowGlassCard(modifier = modifier.fillMaxWidth().testTag("lwflow_pdf_viewer_card")) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
      LwflowSlotRow(
        leading = { LwflowIcon(icon = LwflowIcons.FileText, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
        trailing = {
          if (pageCount > 0) {
            Text("Page ${pageIndex + 1} / $pageCount", style = MaterialTheme.typography.labelSmall)
          }
        },
      ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        Text(
          pdfUri?.lastPathSegment ?: "Select a local PDF document to render pages",
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      if (isLoading) {
        Box(modifier = Modifier.fillMaxWidth().height(160.dp), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      } else if (!errorMessage.isNullOrBlank()) {
        Text(errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
      } else if (pageBitmap != null) {
        Image(
          bitmap = pageBitmap!!.asImageBitmap(),
          contentDescription = "$title page ${pageIndex + 1}",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxWidth().height(260.dp).clip(MaterialTheme.shapes.medium),
        )
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        if (onPickPdf != null) {
          LwflowButton(
            label = if (pdfUri == null) "Open PDF" else "Change PDF",
            onClick = onPickPdf,
            variant = LwflowVariant.SOFT,
            size = LwflowSize.SM,
            leadingIcon = LwflowIcons.Folder,
            modifier = Modifier.weight(1f),
          )
        }
        if (pageCount > 1) {
          LwflowButton(
            label = "Prev",
            onClick = { pageIndex = clampPdfPageIndex(pageIndex - 1, pageCount) },
            enabled = pageIndex > 0,
            variant = LwflowVariant.OUTLINE,
            size = LwflowSize.SM,
          )
          LwflowButton(
            label = "Next",
            onClick = { pageIndex = clampPdfPageIndex(pageIndex + 1, pageCount) },
            enabled = pageIndex < pageCount - 1,
            variant = LwflowVariant.OUTLINE,
            size = LwflowSize.SM,
          )
        }
      }
    }
  }
}

@Composable
fun LwflowVoiceRecorderControl(
  isRecording: Boolean,
  onToggleRecording: () -> Unit,
  statusText: String = if (isRecording) "Listening..." else "Tap to record voice",
  modifier: Modifier = Modifier,
) {
  val pulse = rememberInfiniteTransition(label = "mic_pulse")
  val scale by
    pulse.animateFloat(
      initialValue = 1f,
      targetValue = if (isRecording) 1.14f else 1f,
      animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
      label = "mic_scale",
    )
  Surface(
    modifier = modifier.fillMaxWidth().clickable(onClick = onToggleRecording),
    shape = MaterialTheme.shapes.medium,
    color = if (isRecording) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
  ) {
    Row(
      modifier = Modifier.padding(LwflowSpacing.md),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
    ) {
      Box(
        modifier =
          Modifier
            .size(48.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(if (isRecording) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center,
      ) {
        LwflowIcon(
          icon = if (isRecording) LwflowIcons.Square else LwflowIcons.Mic,
          contentDescription = statusText,
          tint = MaterialTheme.colorScheme.onPrimary,
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(statusText, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(
          if (isRecording) "Tap to stop capture" else "Voice & speech input trigger",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun LwflowFileAttachmentRow(
  fileName: String,
  fileMeta: String,
  isPdfOrDoc: Boolean = false,
  onPreview: (() -> Unit)? = null,
  onRemove: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth(), onClick = onPreview) {
    Box(modifier = Modifier.padding(LwflowSpacing.md)) {
      LwflowSlotRow(
        leading = {
          LwflowIcon(
            icon = if (isPdfOrDoc) LwflowIcons.FileText else LwflowIcons.Paperclip,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
        },
        trailing = {
          if (onRemove != null) {
            IconButton(onClick = onRemove, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
              LwflowIcon(icon = LwflowIcons.X, contentDescription = "Remove $fileName", size = LwflowIconSize.SM)
            }
          }
        },
      ) {
        Text(fileName, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(fileMeta, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
      }
    }
  }
}

@Composable
fun LwflowTransferProgressCard(
  fileName: String,
  progress: Float,
  isUpload: Boolean,
  modifier: Modifier = Modifier,
) {
  LwflowGlassCard(modifier = modifier.fillMaxWidth()) {
    Column(modifier = Modifier.padding(LwflowSpacing.md), verticalArrangement = Arrangement.spacedBy(LwflowSpacing.xs)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm)) {
        LwflowIcon(
          icon = if (isUpload) LwflowIcons.Upload else LwflowIcons.Download,
          contentDescription = null,
          size = LwflowIconSize.SM,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(fileName, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        Text("${(progress.coerceIn(0f, 1f) * 100).toInt()}%", style = MaterialTheme.typography.labelSmall)
      }
      LinearProgressIndicator(progress = { progress.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
    }
  }
}
