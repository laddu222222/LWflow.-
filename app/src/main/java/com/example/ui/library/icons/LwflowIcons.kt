package com.example.ui.library.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CallSplit
import androidx.compose.material.icons.automirrored.filled.MergeType
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AlternateEmail
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Animation
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Loop
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ThumbDown
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material.icons.outlined.ViewSidebar
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Standardized icon sizes mapped across all LWflow-UI-Library components.
 */
enum class LwflowIconSize(val dp: Dp) {
  XS(14.dp),
  SM(16.dp),
  MD(20.dp),
  LG(24.dp),
  XL(32.dp),
}

/**
 * Centralized Icon Registry using Lucide icon naming semantics mapped deterministically
 * to Material Icons Outlined / AutoMirrored vectors compatible with offline Compose builds.
 */
object LwflowIcons {
  // Layout & Navigation
  val LayoutDashboard: ImageVector = Icons.Outlined.Dashboard
  val PanelLeft: ImageVector = Icons.Outlined.ViewSidebar
  val Menu: ImageVector = Icons.Outlined.Menu
  val Layers: ImageVector = Icons.Outlined.Layers
  val Maximize2: ImageVector = Icons.Outlined.Fullscreen
  val Minimize2: ImageVector = Icons.Outlined.FullscreenExit
  val ChevronRight: ImageVector = Icons.Outlined.ChevronRight
  val ChevronDown: ImageVector = Icons.Outlined.ExpandMore
  val ChevronUp: ImageVector = Icons.Outlined.ExpandLess
  val ArrowLeft: ImageVector = Icons.AutoMirrored.Filled.ArrowBack
  val ArrowRight: ImageVector = Icons.AutoMirrored.Filled.ArrowForward

  // Actions & Controls
  val Plus: ImageVector = Icons.Outlined.Add
  val X: ImageVector = Icons.Outlined.Close
  val Check: ImageVector = Icons.Outlined.Check
  val CheckCircle: ImageVector = Icons.Outlined.CheckCircle
  val Pencil: ImageVector = Icons.Outlined.Edit
  val Trash2: ImageVector = Icons.Outlined.DeleteOutline
  val Copy: ImageVector = Icons.Outlined.ContentCopy
  val Share2: ImageVector = Icons.Outlined.Share
  val Upload: ImageVector = Icons.Outlined.CloudUpload
  val Download: ImageVector = Icons.Outlined.CloudDownload
  val Undo: ImageVector = Icons.AutoMirrored.Filled.Undo
  val Redo: ImageVector = Icons.AutoMirrored.Filled.Redo
  val Play: ImageVector = Icons.Outlined.PlayArrow
  val Pause: ImageVector = Icons.Outlined.Pause
  val Square: ImageVector = Icons.Outlined.Stop
  val RefreshCw: ImageVector = Icons.Outlined.Refresh
  val MoreVertical: ImageVector = Icons.Outlined.MoreVert
  val Search: ImageVector = Icons.Outlined.Search
  val Sliders: ImageVector = Icons.Outlined.Tune
  val Filter: ImageVector = Icons.Outlined.FilterList
  val Send: ImageVector = Icons.AutoMirrored.Filled.Send

  // AI & Workflow
  val Sparkles: ImageVector = Icons.Outlined.AutoAwesome
  val Wand2: ImageVector = Icons.Outlined.AutoFixHigh
  val Bot: ImageVector = Icons.Outlined.SmartToy
  val Cpu: ImageVector = Icons.Outlined.Memory
  val Workflow: ImageVector = Icons.Outlined.AccountTree
  val GitBranch: ImageVector = Icons.AutoMirrored.Filled.CallSplit
  val GitMerge: ImageVector = Icons.AutoMirrored.Filled.MergeType
  val Repeat: ImageVector = Icons.Outlined.Loop
  val Plug: ImageVector = Icons.Outlined.Extension
  val Webhook: ImageVector = Icons.Outlined.Hub
  val AtSign: ImageVector = Icons.Outlined.AlternateEmail
  val ThumbsUp: ImageVector = Icons.Outlined.ThumbUp
  val ThumbsDown: ImageVector = Icons.Outlined.ThumbDown

  // Browser, Media & Files
  val Globe: ImageVector = Icons.Outlined.Language
  val Bookmark: ImageVector = Icons.Outlined.Bookmark
  val BookmarkOutline: ImageVector = Icons.Outlined.BookmarkBorder
  val History: ImageVector = Icons.Outlined.History
  val ExternalLink: ImageVector = Icons.Outlined.OpenInNew
  val Paperclip: ImageVector = Icons.Outlined.AttachFile
  val FileText: ImageVector = Icons.Outlined.Description
  val Folder: ImageVector = Icons.Outlined.Folder
  val Image: ImageVector = Icons.Outlined.Image
  val Video: ImageVector = Icons.Outlined.VideoLibrary
  val Mic: ImageVector = Icons.Outlined.Mic
  val Volume2: ImageVector = Icons.Outlined.VolumeUp
  val AudioWaveform: ImageVector = Icons.Outlined.GraphicEq

  // Charts, System, Security & Accessibility
  val BarChart2: ImageVector = Icons.Outlined.BarChart
  val LineChart: ImageVector = Icons.Outlined.ShowChart
  val PieChart: ImageVector = Icons.Outlined.PieChart
  val Activity: ImageVector = Icons.Outlined.Analytics
  val Type: ImageVector = Icons.Outlined.TextFields
  val Palette: ImageVector = Icons.Outlined.Palette
  val SparkleMotion: ImageVector = Icons.Outlined.Animation
  val Hand: ImageVector = Icons.Outlined.TouchApp
  val Accessibility: ImageVector = Icons.Outlined.AccessibilityNew
  val Contrast: ImageVector = Icons.Outlined.Contrast
  val Shield: ImageVector = Icons.Outlined.Shield
  val ShieldCheck: ImageVector = Icons.Outlined.VerifiedUser
  val Lock: ImageVector = Icons.Outlined.Lock
  val Unlock: ImageVector = Icons.Outlined.LockOpen
  val Key: ImageVector = Icons.Outlined.Key
  val Eye: ImageVector = Icons.Outlined.Visibility
  val EyeOff: ImageVector = Icons.Outlined.VisibilityOff
  val Fingerprint: ImageVector = Icons.Outlined.Fingerprint
  val Terminal: ImageVector = Icons.Outlined.Terminal
  val Code: ImageVector = Icons.Outlined.Code
  val Server: ImageVector = Icons.Outlined.Dns
  val Database: ImageVector = Icons.Outlined.Storage
  val Wifi: ImageVector = Icons.Outlined.Wifi
  val WifiOff: ImageVector = Icons.Outlined.WifiOff
  val Bell: ImageVector = Icons.Outlined.Notifications
  val Calendar: ImageVector = Icons.Outlined.CalendarToday
  val Clock: ImageVector = Icons.Outlined.Schedule
  val AlertTriangle: ImageVector = Icons.Outlined.WarningAmber
  val AlertCircle: ImageVector = Icons.Outlined.ErrorOutline
  val Info: ImageVector = Icons.Outlined.Info
  val Settings: ImageVector = Icons.Outlined.Settings
  val Security: ImageVector = Icons.Outlined.Security
  val ZoomIn: ImageVector = Icons.Outlined.ZoomIn
  val ZoomOut: ImageVector = Icons.Outlined.ZoomOut

  val registryByName: Map<String, ImageVector> =
    mapOf(
      "layout-dashboard" to LayoutDashboard,
      "panel-left" to PanelLeft,
      "menu" to Menu,
      "layers" to Layers,
      "maximize-2" to Maximize2,
      "minimize-2" to Minimize2,
      "chevron-right" to ChevronRight,
      "chevron-down" to ChevronDown,
      "chevron-up" to ChevronUp,
      "arrow-left" to ArrowLeft,
      "arrow-right" to ArrowRight,
      "plus" to Plus,
      "x" to X,
      "check" to Check,
      "check-circle" to CheckCircle,
      "pencil" to Pencil,
      "trash-2" to Trash2,
      "copy" to Copy,
      "share-2" to Share2,
      "upload" to Upload,
      "download" to Download,
      "undo" to Undo,
      "redo" to Redo,
      "play" to Play,
      "pause" to Pause,
      "square" to Square,
      "refresh-cw" to RefreshCw,
      "more-vertical" to MoreVertical,
      "search" to Search,
      "sliders" to Sliders,
      "filter" to Filter,
      "send" to Send,
      "sparkles" to Sparkles,
      "wand-2" to Wand2,
      "bot" to Bot,
      "cpu" to Cpu,
      "workflow" to Workflow,
      "git-branch" to GitBranch,
      "git-merge" to GitMerge,
      "repeat" to Repeat,
      "plug" to Plug,
      "webhook" to Webhook,
      "at-sign" to AtSign,
      "thumbs-up" to ThumbsUp,
      "thumbs-down" to ThumbsDown,
      "globe" to Globe,
      "bookmark" to Bookmark,
      "history" to History,
      "external-link" to ExternalLink,
      "paperclip" to Paperclip,
      "file-text" to FileText,
      "folder" to Folder,
      "image" to Image,
      "video" to Video,
      "mic" to Mic,
      "volume-2" to Volume2,
      "audio-waveform" to AudioWaveform,
      "bar-chart-2" to BarChart2,
      "line-chart" to LineChart,
      "pie-chart" to PieChart,
      "activity" to Activity,
      "type" to Type,
      "palette" to Palette,
      "animation" to SparkleMotion,
      "hand" to Hand,
      "accessibility" to Accessibility,
      "contrast" to Contrast,
      "shield" to Shield,
      "shield-check" to ShieldCheck,
      "lock" to Lock,
      "unlock" to Unlock,
      "key" to Key,
      "eye" to Eye,
      "eye-off" to EyeOff,
      "fingerprint" to Fingerprint,
      "terminal" to Terminal,
      "code" to Code,
      "server" to Server,
      "database" to Database,
      "wifi" to Wifi,
      "wifi-off" to WifiOff,
      "bell" to Bell,
      "calendar" to Calendar,
      "clock" to Clock,
      "alert-triangle" to AlertTriangle,
      "alert-circle" to AlertCircle,
      "info" to Info,
      "settings" to Settings,
      "security" to Security,
      "zoom-in" to ZoomIn,
      "zoom-out" to ZoomOut,
    )

  fun resolve(lucideName: String): ImageVector = registryByName[lucideName] ?: Info
}

@Composable
fun LwflowIcon(
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  size: LwflowIconSize = LwflowIconSize.MD,
  tint: Color = LocalContentColor.current,
) {
  Icon(
    imageVector = icon,
    contentDescription = contentDescription,
    tint = tint,
    modifier = modifier.size(size.dp),
  )
}
