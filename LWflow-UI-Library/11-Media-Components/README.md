# 11. Media Components (`com.example.ui.library.media`)

- **Icon (`LwflowIcons`)**: `image` (`LwflowIcons.Image`)
- **Purpose**: Zero-permission Android Photo Picker upload zone, Coil image viewer & gallery, native `VideoView` & `MediaPlayer` audio/video playback, `PdfRenderer` document viewer, voice capture pulse control, file attachments, and transfer progress.
- **Components**: `LwflowMediaUploadZone`, `LwflowPhotoPickerUploadZone`, `LwflowImageViewerCard`, `LwflowMediaGallery`, `LwflowMediaPlayerBar`, `LwflowBoundAudioPlayer`, `LwflowBoundVideoPlayer`, `LwflowPdfDocumentViewerCard`, `LwflowVoiceRecorderControl`, `LwflowFileAttachmentRow`, `LwflowTransferProgressCard`.
- **Helpers**: `formatMediaDurationMs(ms)`, `clampPdfPageIndex(requested, pageCount)`.
- **Lifecycle & Security**: `DisposableEffect` releases `MediaPlayer` and stops `VideoView` on dispose; `PdfRenderer` renders on `Dispatchers.IO`; media picking uses zero-permission `PickVisualMedia` & `OpenDocument`.
- **Status**: Complete (integrated inline into `AiMediaStudioScreen` and Category 11 Showcase).
