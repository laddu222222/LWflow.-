# 08. Workflow Components (`com.example.ui.library.workflow`)

- **Icon (`LwflowIcons`)**: `workflow` (`LwflowIcons.Workflow`)
- **Purpose**: Automation graph node cards, typed input/output port chips, cubic Bezier edge previews, zoom toolbar, mini-map, and Run/Pause/Stop execution bar.
- **Components**: `LwflowWorkflowNodeCard`, `LwflowWorkflowPortChip`, `LwflowConnectionCurvePreview`, `LwflowCanvasZoomBar`, `LwflowWorkflowMiniMap`, `LwflowWorkflowExecutionBar` (paired with `WorkflowCanvasNodeItem`).
- **States**: `Idle`, `Running`, `Paused`, `Success`, `Failed`, `Selected`.
- **Status**: Complete & Reused.

```kotlin
LwflowWorkflowExecutionBar(isRunning = running, isPaused = paused, onRunOrResume = onRun, onPause = onPause, onStop = onStop)
```
