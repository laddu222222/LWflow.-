package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.engine.WorkflowGraphValidator
import com.example.domain.model.NodePortSpec
import com.example.domain.model.PortDirection
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.domain.model.AiModelRole
import com.example.domain.model.WorkflowValidationIssue
import com.example.domain.model.WorkflowPortType
import com.example.ui.components.accentColor
import com.example.ui.components.icon
import com.example.ui.components.isDarkSurfaceTheme
import com.example.ui.viewmodel.CanvasNodeRuntimeStatus
import com.example.ui.viewmodel.NodeExecutionDebugSnapshot
import kotlin.math.max
import kotlin.math.roundToInt

enum class N8nNodeArchetype(val badgeLabel: String) {
  TRIGGER("Trigger"),
  AI_AGENT("AI Agent"),
  AI_SUB_NODE("Sub-Node"),
  LOGIC_BRANCH("Logic"),
  ERROR_HANDLER("Error"),
  STANDARD("Action"),
}

fun WorkflowNodeType.n8nArchetype(): N8nNodeArchetype =
  when {
    isTrigger -> N8nNodeArchetype.TRIGGER
    this == WorkflowNodeType.AI_AGENT -> N8nNodeArchetype.AI_AGENT
    this == WorkflowNodeType.AI_MODEL || this == WorkflowNodeType.MEMORY || this == WorkflowNodeType.MCP_TOOL ->
      N8nNodeArchetype.AI_SUB_NODE
    this == WorkflowNodeType.LOGIC_IF ||
      this == WorkflowNodeType.LOGIC_SWITCH ||
      this == WorkflowNodeType.LOGIC_MERGE ||
      this == WorkflowNodeType.LOGIC_LOOP ||
      this == WorkflowNodeType.LOGIC_WAIT ||
      this == WorkflowNodeType.DATA_FILTER -> N8nNodeArchetype.LOGIC_BRANCH
    this == WorkflowNodeType.ERROR_HANDLER -> N8nNodeArchetype.ERROR_HANDLER
    else -> N8nNodeArchetype.STANDARD
  }

data class N8nNodeMetrics(
  val widthDp: Float,
  val bodyHeightDp: Float,
  val totalHeightDp: Float,
)

private val aiAgentBottomPortOrder = listOf("ai_model", "ai_tool", "mcp_tool", "ai_memory", "ai_knowledge")

fun isAiAgentBottomResourcePort(node: WorkflowNode, port: NodePortSpec): Boolean =
  node.type == WorkflowNodeType.AI_AGENT &&
    port.direction == PortDirection.INPUT &&
    port.portId in aiAgentBottomPortOrder

fun isAiSubNodeTopResourcePort(node: WorkflowNode, port: NodePortSpec): Boolean =
  node.type.n8nArchetype() == N8nNodeArchetype.AI_SUB_NODE &&
    port.direction == PortDirection.OUTPUT &&
    port.portType != WorkflowPortType.MAIN

fun n8nNodeMetrics(
  node: WorkflowNode,
  inPorts: List<NodePortSpec>,
  outPorts: List<NodePortSpec>,
): N8nNodeMetrics {
  return when (node.type.n8nArchetype()) {
    N8nNodeArchetype.TRIGGER -> N8nNodeMetrics(widthDp = 166f, bodyHeightDp = 84f, totalHeightDp = 84f)
    N8nNodeArchetype.AI_AGENT -> N8nNodeMetrics(widthDp = 212f, bodyHeightDp = 92f, totalHeightDp = 124f)
    N8nNodeArchetype.AI_SUB_NODE -> N8nNodeMetrics(widthDp = 148f, bodyHeightDp = 72f, totalHeightDp = 108f)
    N8nNodeArchetype.LOGIC_BRANCH,
    N8nNodeArchetype.ERROR_HANDLER,
    N8nNodeArchetype.STANDARD -> {
      val rowCount = max(inPorts.size, outPorts.size).coerceAtLeast(1)
      val height = max(90f, 38f + rowCount * 20f)
      N8nNodeMetrics(widthDp = 182f, bodyHeightDp = height, totalHeightDp = height)
    }
  }
}

fun n8nPortLocalOffsetDp(
  node: WorkflowNode,
  port: NodePortSpec,
  allNodePorts: List<NodePortSpec>,
): Pair<Float, Float> {
  val inPorts = allNodePorts.filter { it.direction == PortDirection.INPUT }
  val outPorts = allNodePorts.filter { it.direction == PortDirection.OUTPUT }
  val metrics = n8nNodeMetrics(node, inPorts, outPorts)

  return when (node.type.n8nArchetype()) {
    N8nNodeArchetype.TRIGGER -> {
      if (port.direction == PortDirection.INPUT) 0f to (metrics.bodyHeightDp / 2f)
      else metrics.widthDp to (metrics.bodyHeightDp / 2f)
    }

    N8nNodeArchetype.AI_AGENT -> {
      when {
        isAiAgentBottomResourcePort(node, port) -> {
          val idx = aiAgentBottomPortOrder.indexOf(port.portId).coerceIn(0, aiAgentBottomPortOrder.lastIndex)
          val x = 28f + idx * 39f
          x to metrics.bodyHeightDp
        }
        port.direction == PortDirection.INPUT -> 0f to (metrics.bodyHeightDp * 0.46f)
        else -> {
          val idx = outPorts.indexOfFirst { it.portId == port.portId }.coerceAtLeast(0)
          val y = 24f + idx * 22f
          metrics.widthDp to y
        }
      }
    }

    N8nNodeArchetype.AI_SUB_NODE -> {
      when {
        isAiSubNodeTopResourcePort(node, port) -> (metrics.widthDp / 2f) to 10f
        port.direction == PortDirection.INPUT -> 0f to 41f
        else -> {
          val sideOuts = outPorts.filter { !isAiSubNodeTopResourcePort(node, it) }
          val idx = sideOuts.indexOfFirst { it.portId == port.portId }.coerceAtLeast(0)
          val y = if (sideOuts.size <= 1) 41f else 30f + idx * 22f
          metrics.widthDp to y
        }
      }
    }

    N8nNodeArchetype.LOGIC_BRANCH,
    N8nNodeArchetype.ERROR_HANDLER,
    N8nNodeArchetype.STANDARD -> {
      if (port.direction == PortDirection.INPUT) {
        val idx = inPorts.indexOfFirst { it.portId == port.portId }.coerceAtLeast(0)
        val y = if (inPorts.size <= 1) metrics.bodyHeightDp / 2f else 36f + idx * 22f
        0f to y
      } else {
        val idx = outPorts.indexOfFirst { it.portId == port.portId }.coerceAtLeast(0)
        val y = if (outPorts.size <= 1) metrics.bodyHeightDp / 2f else 28f + idx * 20f
        metrics.widthDp to y
      }
    }
  }
}

fun n8nShapeForType(type: WorkflowNodeType): Shape =
  when (type.n8nArchetype()) {
    N8nNodeArchetype.TRIGGER -> RoundedCornerShape(topStart = 42.dp, bottomStart = 42.dp, topEnd = 14.dp, bottomEnd = 14.dp)
    N8nNodeArchetype.AI_SUB_NODE -> CircleShape
    N8nNodeArchetype.AI_AGENT -> RoundedCornerShape(16.dp)
    N8nNodeArchetype.LOGIC_BRANCH -> RoundedCornerShape(14.dp)
    N8nNodeArchetype.ERROR_HANDLER -> RoundedCornerShape(14.dp)
    N8nNodeArchetype.STANDARD -> RoundedCornerShape(14.dp)
  }

@Composable
fun N8nNodeTypeBadge(
  nodeType: WorkflowNodeType,
  enabled: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val accent = if (enabled) nodeType.accentColor() else MaterialTheme.colorScheme.onSurfaceVariant
  val archetype = nodeType.n8nArchetype()
  val shape =
    when (archetype) {
      N8nNodeArchetype.TRIGGER -> RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp, topEnd = 8.dp, bottomEnd = 8.dp)
      N8nNodeArchetype.AI_SUB_NODE -> CircleShape
      else -> RoundedCornerShape(10.dp)
    }
  Box(
    modifier =
      modifier
        .size(40.dp)
        .clip(shape)
        .background(accent.copy(alpha = if (enabled) 0.16f else 0.08f))
        .border(1.2.dp, accent.copy(alpha = if (enabled) 0.55f else 0.25f), shape),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = nodeType.icon(),
      contentDescription = null,
      tint = accent,
      modifier = Modifier.size(20.dp),
    )
    if (archetype == N8nNodeArchetype.TRIGGER) {
      Icon(
        imageVector = Icons.Default.Bolt,
        contentDescription = null,
        tint = Color(0xFFFF6D5A),
        modifier = Modifier.align(Alignment.TopEnd).padding(2.dp).size(11.dp),
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun N8nCanvasNodeItem(
  node: WorkflowNode,
  isSelected: Boolean,
  isExpandedTablet: Boolean,
  zoomScale: Float,
  panOffset: Offset,
  dragDeltaPx: Offset,
  runtimeSnap: NodeExecutionDebugSnapshot?,
  validationIssues: List<WorkflowValidationIssue> = emptyList(),
  onQuickAddAgentAttachment: (String, WorkflowNodeType, AiModelRole) -> String? = { _, _, _ -> null },
  connectedOutPorts: Set<String>,
  connectedInPorts: Set<String>,
  hoveredInputTarget: Pair<WorkflowNode, NodePortSpec>?,
  activeWireSource: Pair<String, String>?,
  allNodesById: Map<String, WorkflowNode>,
  contextMenuExpanded: Boolean,
  lineColor: Color,
  errorLineColor: Color,
  portColorResolver: (NodePortSpec) -> Color,
  onSelectOrInspect: () -> Unit,
  onOpenContextMenu: () -> Unit,
  onDismissContextMenu: () -> Unit,
  onDragStart: () -> Unit,
  onDragDelta: (Offset) -> Unit,
  onDragEnd: (deltaDpX: Float, deltaDpY: Float) -> Unit,
  onDragCancel: () -> Unit,
  onInspectNode: () -> Unit,
  onTestSingleNode: () -> Unit,
  onDuplicateNode: () -> Unit,
  onCopyNode: () -> Unit,
  onToggleEnabled: () -> Unit,
  onAddAndConnectNode: () -> Unit,
  onDeleteNode: () -> Unit,
  onTapInputPort: (portId: String) -> Unit,
  onTapOutputPort: (portId: String) -> Unit,
  onStartWireDrag: (portId: String) -> Unit,
  onMoveWireDrag: (Offset) -> Unit,
  onEndWireDrag: () -> Unit,
  onCancelWireDrag: () -> Unit,
) {
  val density = LocalDensity.current
  val isDark = isDarkSurfaceTheme()
  val ports = WorkflowGraphValidator.portsForNode(node)
  val inPorts = ports.filter { it.direction == PortDirection.INPUT }
  val outPorts = ports.filter { it.direction == PortDirection.OUTPUT }
  val archetype = node.type.n8nArchetype()
  val metrics = n8nNodeMetrics(node, inPorts, outPorts)

  val screenX = with(density) { node.posX.dp.toPx() } * zoomScale + panOffset.x + dragDeltaPx.x
  val screenY = with(density) { node.posY.dp.toPx() } * zoomScale + panOffset.y + dragDeltaPx.y

  val accent = if (node.enabled) node.type.accentColor() else MaterialTheme.colorScheme.onSurfaceVariant
  val surfaceBg =
    if (isDark) {
      when (archetype) {
        N8nNodeArchetype.AI_AGENT -> Color(0xFF1F2335)
        N8nNodeArchetype.TRIGGER -> Color(0xFF232735)
        else -> Color(0xFF262A36)
      }
    } else {
      MaterialTheme.colorScheme.surface
    }

  val borderColor =
    when {
      runtimeSnap?.status == CanvasNodeRuntimeStatus.FAILED -> MaterialTheme.colorScheme.error
      validationIssues.any { it.isBlocking } -> MaterialTheme.colorScheme.error
      validationIssues.isNotEmpty() -> MaterialTheme.colorScheme.secondary
      runtimeSnap?.status == CanvasNodeRuntimeStatus.RUNNING -> Color(0xFF06B6D4)
      runtimeSnap?.status == CanvasNodeRuntimeStatus.SUCCEEDED -> Color(0xFF22C55E)
      !node.enabled -> MaterialTheme.colorScheme.outlineVariant
      isSelected -> Color(0xFFFF6D5A) // classic n8n coral-orange selection glow
      else -> if (isDark) Color(0xFF3E4556) else MaterialTheme.colorScheme.outline
    }
  val borderWidth = if (isSelected || runtimeSnap?.status == CanvasNodeRuntimeStatus.RUNNING) 2.2.dp else 1.4.dp

  val parsedCfg = node.parsedConfigObject()
  val noteForFlow =
    if (parsedCfg.optBoolean("displayNoteInFlow", false)) parsedCfg.optString("notes").trim() else ""
  val subtitleText =
    when {
      noteForFlow.isNotBlank() -> noteForFlow
      node.endpointOrExpression.isNotBlank() -> node.endpointOrExpression
      node.configSummary.isNotBlank() -> node.configSummary
      else -> node.type.label
    }

  Box(
    modifier =
      Modifier.offset { IntOffset(screenX.roundToInt(), screenY.roundToInt()) }
        .graphicsLayer {
          transformOrigin = TransformOrigin(0f, 0f)
          scaleX = zoomScale
          scaleY = zoomScale
        }
        .width(metrics.widthDp.dp)
        .height(metrics.totalHeightDp.dp),
  ) {
    val interactiveModifier =
      Modifier.combinedClickable(
        onClick = onSelectOrInspect,
        onLongClick = onOpenContextMenu,
      ).pointerInput(node.id, zoomScale, node.posX, node.posY) {
        detectDragGestures(
          onDragStart = { onDragStart() },
          onDrag = { change, dragAmount ->
            change.consume()
            onDragDelta(dragAmount * zoomScale)
          },
          onDragEnd = { onDragEnd(0f, 0f) },
          onDragCancel = { onDragCancel() },
        )
      }

    when (archetype) {
      N8nNodeArchetype.TRIGGER -> {
        val shape = RoundedCornerShape(topStart = 42.dp, bottomStart = 42.dp, topEnd = 14.dp, bottomEnd = 14.dp)
        Card(
          shape = shape,
          colors = CardDefaults.cardColors(containerColor = surfaceBg),
          border = BorderStroke(borderWidth, borderColor),
          elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 3.dp),
          modifier =
            Modifier.padding(horizontal = 4.dp)
              .fillMaxWidth()
              .height(metrics.bodyHeightDp.dp)
              .then(interactiveModifier)
              .testTag("canvas_node_${node.id}"),
        ) {
          Box(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.horizontalGradient(
                    listOf(accent.copy(alpha = if (isDark) 0.22f else 0.12f), Color.Transparent)
                  )
                )
                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxSize(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(44.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.4.dp, accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = node.type.icon(),
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Icon(
                    imageVector = Icons.Default.Bolt,
                    contentDescription = null,
                    tint = Color(0xFFFF6D5A),
                    modifier = Modifier.size(12.dp),
                  )
                  Text(
                    text = "TRIGGER",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFFFF6D5A),
                    letterSpacing = 0.6.sp,
                  )
                }
                Text(
                  text = node.label + if (!node.enabled) " (Off)" else "",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = subtitleText,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            NodeRuntimeCornerIndicator(
              snapshot = runtimeSnap,
              nodeEnabled = node.enabled,
              modifier = Modifier.align(Alignment.TopEnd),
              validationIssues = validationIssues,
            )
          }
        }
      }

      N8nNodeArchetype.AI_AGENT -> {
        val shape = RoundedCornerShape(16.dp)
        Card(
          shape = shape,
          colors = CardDefaults.cardColors(containerColor = surfaceBg),
          border = BorderStroke(borderWidth, borderColor),
          elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 4.dp),
          modifier =
            Modifier.padding(horizontal = 4.dp)
              .fillMaxWidth()
              .height(metrics.bodyHeightDp.dp)
              .then(interactiveModifier)
              .testTag("canvas_node_${node.id}"),
        ) {
          Column(
            modifier =
              Modifier.fillMaxSize()
                .background(
                  Brush.verticalGradient(
                    listOf(Color(0xFF8B5CF6).copy(alpha = if (isDark) 0.16f else 0.08f), Color.Transparent)
                  )
                )
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                modifier =
                  Modifier.size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.2.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
              ) {
                Icon(node.type.icon(), contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
              }
              Spacer(Modifier.width(8.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = node.label + if (!node.enabled) " (Off)" else "",
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = subtitleText,
                  style = MaterialTheme.typography.labelSmall,
                  fontSize = 10.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              NodeRuntimeCornerIndicator(snapshot = runtimeSnap, nodeEnabled = node.enabled, validationIssues = validationIssues)
            }

            // Bottom n8n sub-node dock labels aligned over the 5 diamond ports
            Row(
              modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 2.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              val dockTags =
                listOf(
                  Triple("ai_model", "Model*", Color(0xFFA855F7)),
                  Triple("ai_tool", "Tool", Color(0xFFF59E0B)),
                  Triple("mcp_tool", "MCP", Color(0xFF06B6D4)),
                  Triple("ai_memory", "Mem", Color(0xFF10B981)),
                  Triple("ai_knowledge", "RAG", Color(0xFFEC4899)),
                )
              dockTags.forEach { (pid, shortLabel, tint) ->
                val isLinked = pid in connectedInPorts
                Text(
                  text = shortLabel,
                  fontSize = 9.sp,
                  fontWeight = if (isLinked) FontWeight.Bold else FontWeight.Medium,
                  color = if (isLinked) tint else MaterialTheme.colorScheme.onSurfaceVariant,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.width(34.dp),
                )
              }
            }
          }

          // N8n-style quick-add controls sit just below each AI Agent sub-node socket.
          aiAgentBottomPortOrder.forEachIndexed { index, portId ->
            val resourceType =
              when (portId) {
                "ai_model" -> WorkflowNodeType.AI_MODEL
                "ai_tool" -> WorkflowNodeType.ACTION_HTTP
                "mcp_tool" -> WorkflowNodeType.MCP_TOOL
                "ai_memory" -> WorkflowNodeType.MEMORY
                else -> null
              }
            if (resourceType != null) {
              val portTint =
                when (portId) {
                  "ai_model" -> Color(0xFFA855F7)
                  "ai_tool" -> Color(0xFFF59E0B)
                  "mcp_tool" -> Color(0xFF06B6D4)
                  else -> Color(0xFF10B981)
                }
              val resourceLabel =
                when (resourceType) {
                  WorkflowNodeType.AI_MODEL -> "AI Model"
                  WorkflowNodeType.ACTION_HTTP -> "Tool"
                  WorkflowNodeType.MCP_TOOL -> "MCP Tool"
                  else -> "Memory"
                }
              Box(
                modifier =
                  Modifier.offset(x = (28f + index * 39f - 11f).dp, y = (metrics.bodyHeightDp + 5f).dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(surfaceBg)
                    .border(1.dp, portTint, CircleShape)
                    .clickable(enabled = node.enabled) {
                      onQuickAddAgentAttachment(node.id, resourceType, AiModelRole.PRIMARY)
                    }
                    .testTag("agent_quick_add_${node.id}_$portId"),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = "Add $resourceLabel node",
                  tint = portTint,
                  modifier = Modifier.size(14.dp),
                )
              }
            }
          }
        }
      }

      N8nNodeArchetype.AI_SUB_NODE -> {
        Column(
          modifier = Modifier.fillMaxSize().padding(top = 10.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier = Modifier.size(58.dp),
            contentAlignment = Alignment.Center,
          ) {
            Surface(
              shape = CircleShape,
              color = surfaceBg,
              border = BorderStroke(borderWidth, if (isSelected) Color(0xFFFF6D5A) else borderColor),
              shadowElevation = if (isSelected) 8.dp else 3.dp,
              modifier = Modifier.fillMaxSize().then(interactiveModifier).testTag("canvas_node_${node.id}"),
            ) {
              Box(
                modifier =
                  Modifier.fillMaxSize()
                    .background(
                      Brush.radialGradient(
                        listOf(accent.copy(alpha = if (isDark) 0.24f else 0.14f), Color.Transparent)
                      )
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = node.type.icon(),
                  contentDescription = null,
                  tint = accent,
                  modifier = Modifier.size(24.dp),
                )
              }
            }
            NodeRuntimeCornerIndicator(
              snapshot = runtimeSnap,
              nodeEnabled = node.enabled,
              modifier = Modifier.align(Alignment.BottomEnd),
              validationIssues = validationIssues,
            )
          }

          Spacer(Modifier.height(4.dp))
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = surfaceBg.copy(alpha = 0.92f),
            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
            modifier = Modifier.padding(horizontal = 4.dp),
          ) {
            Column(
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = node.label + if (!node.enabled) " (Off)" else "",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = subtitleText,
                fontSize = 9.sp,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }

      N8nNodeArchetype.LOGIC_BRANCH,
      N8nNodeArchetype.ERROR_HANDLER,
      N8nNodeArchetype.STANDARD -> {
        val shape = RoundedCornerShape(14.dp)
        Card(
          shape = shape,
          colors = CardDefaults.cardColors(containerColor = surfaceBg),
          border = BorderStroke(borderWidth, borderColor),
          elevation = CardDefaults.cardElevation(defaultElevation = if (isSelected) 8.dp else 3.dp),
          modifier =
            Modifier.padding(horizontal = 4.dp)
              .fillMaxWidth()
              .height(metrics.bodyHeightDp.dp)
              .then(interactiveModifier)
              .testTag("canvas_node_${node.id}"),
        ) {
          Column(modifier = Modifier.fillMaxSize()) {
            // Subtle n8n top color accent strip
            Box(
              modifier =
                Modifier.fillMaxWidth()
                  .height(4.dp)
                  .background(accent.copy(alpha = if (node.enabled) 0.9f else 0.35f)),
            )
            Column(
              modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
              verticalArrangement = Arrangement.SpaceBetween,
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Box(
                  modifier =
                    Modifier.size(34.dp)
                      .clip(RoundedCornerShape(9.dp))
                      .background(accent.copy(alpha = 0.16f))
                      .border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = node.type.icon(),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                  )
                }
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = node.label + if (!node.enabled) " (Off)" else "",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
                NodeRuntimeCornerIndicator(snapshot = runtimeSnap, nodeEnabled = node.enabled, validationIssues = validationIssues)
              }

              // Inline right-aligned branch/port mini-labels for multi-output nodes (True/False, Done/Each, Tool, Err)
              if (outPorts.size > 1) {
                Column(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalAlignment = Alignment.End,
                  verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  outPorts.forEach { outP ->
                    val shortTag =
                      when (outP.portId) {
                        "true" -> "True"
                        "false" -> "False"
                        "loop" -> "Each"
                        "ai_tool" -> "Tool"
                        "error" -> "Err"
                        else -> if (node.type == WorkflowNodeType.LOGIC_LOOP) "Done" else "Main"
                      }
                    val pColor = portColorResolver(outP)
                    Text(
                      text = shortTag,
                      fontSize = 9.sp,
                      fontWeight = FontWeight.SemiBold,
                      color = pColor,
                      maxLines = 1,
                    )
                  }
                }
              } else {
                Text(
                  text = archetype.badgeLabel.uppercase(),
                  fontSize = 9.sp,
                  fontWeight = FontWeight.SemiBold,
                  color = accent.copy(alpha = 0.85f),
                  letterSpacing = 0.5.sp,
                )
              }
            }
          }
        }
      }
    }

    // Long-Press Node Context Menu
    DropdownMenu(
      expanded = contextMenuExpanded,
      onDismissRequest = onDismissContextMenu,
    ) {
      DropdownMenuItem(
        text = { Text("Inspect Node") },
        onClick = {
          onDismissContextMenu()
          onInspectNode()
        },
      )
      DropdownMenuItem(
        text = { Text("Test Single Node") },
        onClick = {
          onDismissContextMenu()
          onTestSingleNode()
        },
      )
      DropdownMenuItem(
        text = { Text("Duplicate Node") },
        onClick = {
          onDismissContextMenu()
          onDuplicateNode()
        },
      )
      DropdownMenuItem(
        text = { Text("Copy Node") },
        onClick = {
          onDismissContextMenu()
          onCopyNode()
        },
      )
      DropdownMenuItem(
        text = { Text(if (node.enabled) "Disable Node" else "Enable Node") },
        onClick = {
          onDismissContextMenu()
          onToggleEnabled()
        },
      )
      DropdownMenuItem(
        text = { Text("Add & Connect Node") },
        onClick = {
          onDismissContextMenu()
          onAddAndConnectNode()
        },
      )
      DropdownMenuItem(
        text = { Text("Delete Node", color = MaterialTheme.colorScheme.error) },
        onClick = {
          onDismissContextMenu()
          onDeleteNode()
        },
      )
    }

    // Interactive Input Port Handles (n8n left vertical socket bar or bottom AI diamond)
    inPorts.forEach { port ->
      val (xDp, yDp) = n8nPortLocalOffsetDp(node, port, ports)
      val pColor = portColorResolver(port)
      val isBottomDiamond = isAiAgentBottomResourcePort(node, port)
      val isHovered = hoveredInputTarget?.let { it.first.id == node.id && it.second.portId == port.portId } == true
      val isHoveredCompat =
        isHovered && activeWireSource?.let { (srcId, srcPort) ->
          allNodesById[srcId]?.let { srcNode ->
            WorkflowGraphValidator.arePortsCompatible(srcNode, srcPort, node, port.portId).compatible
          }
        } == true
      val handleColor =
        when {
          isHovered && isHoveredCompat -> Color(0xFF22C55E)
          isHovered -> errorLineColor
          else -> pColor
        }
      val isConnected = port.portId in connectedInPorts

      if (isBottomDiamond) {
        Box(
          modifier =
            Modifier.offset(x = (xDp - 10f).dp, y = (yDp - 10f).dp)
              .size(20.dp)
              .clickable { onTapInputPort(port.portId) }
              .testTag("port_in_${node.id}_${port.portId}"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(13.dp)
                .rotate(45f)
                .background(if (isConnected || isHovered) handleColor else surfaceBg, RoundedCornerShape(3.dp))
                .border(1.8.dp, handleColor, RoundedCornerShape(3.dp)),
          )
        }
      } else {
        // n8n signature left vertical bar socket
        Box(
          modifier =
            Modifier.offset(x = (xDp - 4f).dp, y = (yDp - 11f).dp)
              .size(width = 14.dp, height = 22.dp)
              .clickable { onTapInputPort(port.portId) }
              .testTag("port_in_${node.id}_${port.portId}"),
          contentAlignment = Alignment.CenterStart,
        ) {
          Box(
            modifier =
              Modifier.size(width = 8.dp, height = 18.dp)
                .background(if (isConnected || isHovered) handleColor else Color(0xFF94A3B8), RoundedCornerShape(4.dp))
                .border(1.5.dp, Color.White, RoundedCornerShape(4.dp)),
          )
        }
      }
    }

    // Interactive Output Port Handles (n8n right circle with '+' or top sub-node diamond)
    outPorts.forEach { port ->
      val (xDp, yDp) = n8nPortLocalOffsetDp(node, port, ports)
      val pColor = portColorResolver(port)
      val isTopDiamond = isAiSubNodeTopResourcePort(node, port)
      val isConnected = port.portId in connectedOutPorts

      if (isTopDiamond) {
        Box(
          modifier =
            Modifier.offset(x = (xDp - 10f).dp, y = (yDp - 10f).dp)
              .size(20.dp)
              .clickable { onTapOutputPort(port.portId) }
              .pointerInput(node.id, port.portId, zoomScale, panOffset) {
                detectDragGestures(
                  onDragStart = { onStartWireDrag(port.portId) },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    onMoveWireDrag(dragAmount)
                  },
                  onDragEnd = { onEndWireDrag() },
                  onDragCancel = { onCancelWireDrag() },
                )
              }
              .testTag("port_out_${node.id}_${port.portId}"),
          contentAlignment = Alignment.Center,
        ) {
          Box(
            modifier =
              Modifier.size(13.dp)
                .rotate(45f)
                .background(pColor, RoundedCornerShape(3.dp))
                .border(1.8.dp, Color.White, RoundedCornerShape(3.dp)),
          )
        }
      } else {
        Box(
          modifier =
            Modifier.offset(x = (xDp - 11f).dp, y = (yDp - 9f).dp)
              .size(18.dp)
              .background(if (isConnected) pColor else surfaceBg, CircleShape)
              .border(1.8.dp, pColor, CircleShape)
              .clickable { onTapOutputPort(port.portId) }
              .pointerInput(node.id, port.portId, zoomScale, panOffset) {
                detectDragGestures(
                  onDragStart = { onStartWireDrag(port.portId) },
                  onDrag = { change, dragAmount ->
                    change.consume()
                    onMoveWireDrag(dragAmount)
                  },
                  onDragEnd = { onEndWireDrag() },
                  onDragCancel = { onCancelWireDrag() },
                )
              }
              .testTag("port_out_${node.id}_${port.portId}"),
          contentAlignment = Alignment.Center,
        ) {
          if (!isConnected) {
            Icon(
              imageVector = Icons.Default.Add,
              contentDescription = null,
              tint = pColor,
              modifier = Modifier.size(11.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun NodeRuntimeCornerIndicator(
  snapshot: NodeExecutionDebugSnapshot?,
  nodeEnabled: Boolean,
  modifier: Modifier = Modifier,
  validationIssues: List<WorkflowValidationIssue> = emptyList(),
) {
  val status =
    when {
      !nodeEnabled -> CanvasNodeRuntimeStatus.DISABLED
      snapshot != null -> snapshot.status
      else -> CanvasNodeRuntimeStatus.IDLE
    }

  if (validationIssues.isNotEmpty() && status != CanvasNodeRuntimeStatus.FAILED) {
    val isBlocking = validationIssues.any { it.isBlocking }
    Icon(
      imageVector = Icons.Default.WarningAmber,
      contentDescription = "${validationIssues.size} configuration issues",
      tint = if (isBlocking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
      modifier = modifier.size(16.dp),
    )
    return
  }
  if (status == CanvasNodeRuntimeStatus.IDLE) return

  when (status) {
    CanvasNodeRuntimeStatus.RUNNING, CanvasNodeRuntimeStatus.WAITING -> {
      CircularProgressIndicator(
        modifier = modifier.size(16.dp),
        strokeWidth = 2.dp,
        color = Color(0xFF06B6D4),
      )
    }
    CanvasNodeRuntimeStatus.SUCCEEDED -> {
      Row(
        modifier =
          modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0xFF22C55E).copy(alpha = 0.18f))
            .border(1.dp, Color(0xFF22C55E), RoundedCornerShape(999.dp))
            .padding(horizontal = 4.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Icon(Icons.Default.Check, contentDescription = "Succeeded", tint = Color(0xFF22C55E), modifier = Modifier.size(10.dp))
        if ((snapshot?.durationMs ?: 0L) > 0L) {
          Text("${snapshot?.durationMs}ms", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
        }
      }
    }
    CanvasNodeRuntimeStatus.FAILED -> {
      Box(
        modifier =
          modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.error),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.Close, contentDescription = "Failed", tint = Color.White, modifier = Modifier.size(10.dp))
      }
    }
    CanvasNodeRuntimeStatus.DISABLED -> {
      Box(
        modifier =
          modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.outlineVariant),
        contentAlignment = Alignment.Center,
      ) {
        Icon(Icons.Default.Pause, contentDescription = "Disabled", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(10.dp))
      }
    }
    else -> Unit
  }
}
