package com.example.ui.library.showcase

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.model.ApiAvailabilityTier
import com.example.domain.model.IntegrationCategory
import com.example.domain.model.IntegrationDefinition
import com.example.domain.model.WorkflowNode
import com.example.domain.model.WorkflowNodeType
import com.example.ui.components.PillTone
import com.example.ui.library.ai.LwflowAiComposer
import com.example.ui.library.ai.LwflowAiMessageBubble
import com.example.ui.library.ai.LwflowAiModelConnectionCard
import com.example.ui.library.ai.LwflowPromptSuggestionsBar
import com.example.ui.library.ai.LwflowTokenCounterPill
import com.example.ui.library.ai.LwflowToolExecutionCard
import com.example.ui.library.browser.LwflowBrowserAutomationGateCard
import com.example.ui.library.browser.LwflowBrowserTabChip
import com.example.ui.library.browser.LwflowBrowserToolbar
import com.example.ui.library.buttons.LwflowActionButtons
import com.example.ui.library.buttons.LwflowButton
import com.example.ui.library.buttons.LwflowFloatingAction
import com.example.ui.library.buttons.LwflowSplitButton
import com.example.ui.library.charts.LwflowBarChart
import com.example.ui.library.charts.LwflowChartContainer
import com.example.ui.library.charts.LwflowChartPoint
import com.example.ui.library.charts.LwflowFunnelChart
import com.example.ui.library.charts.LwflowGaugeChart
import com.example.ui.library.charts.LwflowHeatmap
import com.example.ui.library.charts.LwflowLineAreaChart
import com.example.ui.library.charts.LwflowPieOrDonutChart
import com.example.ui.library.charts.LwflowRadarChart
import com.example.ui.library.charts.LwflowScatterChart
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.display.LwflowAccordion
import com.example.ui.library.display.LwflowAvatar
import com.example.ui.library.display.LwflowBadge
import com.example.ui.library.display.LwflowCarousel
import com.example.ui.library.display.LwflowDataTable
import com.example.ui.library.display.LwflowListItem
import com.example.ui.library.display.LwflowProgressIndicator
import com.example.ui.library.display.LwflowTag
import com.example.ui.library.display.LwflowTimeline
import com.example.ui.library.display.LwflowTimelineEntry
import com.example.ui.library.display.LwflowTooltip
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowAutocomplete
import com.example.ui.library.inputs.LwflowCheckboxItem
import com.example.ui.library.inputs.LwflowDropdown
import com.example.ui.library.inputs.LwflowFormValidator
import com.example.ui.library.inputs.LwflowPasswordField
import com.example.ui.library.inputs.LwflowPickerTriggerField
import com.example.ui.library.inputs.LwflowRadioGroup
import com.example.ui.library.inputs.LwflowSearchInput
import com.example.ui.library.inputs.LwflowSliderField
import com.example.ui.library.inputs.LwflowTextArea
import com.example.ui.library.inputs.LwflowTextField
import com.example.ui.library.inputs.LwflowToggleRow
import com.example.ui.library.layout.LwflowCard
import com.example.ui.library.layout.LwflowDivider
import com.example.ui.library.layout.LwflowGrid
import com.example.ui.library.layout.LwflowPanel
import com.example.ui.library.layout.LwflowResizablePanel
import com.example.ui.library.layout.LwflowSection
import com.example.ui.library.layout.LwflowSplitLayout
import com.example.ui.library.media.LwflowBoundAudioPlayer
import com.example.ui.library.media.LwflowBoundVideoPlayer
import com.example.ui.library.media.LwflowFileAttachmentRow
import com.example.ui.library.media.LwflowImageViewerCard
import com.example.ui.library.media.LwflowMediaPlayerBar
import com.example.ui.library.media.LwflowPdfDocumentViewerCard
import com.example.ui.library.media.LwflowPhotoPickerUploadZone
import com.example.ui.library.media.LwflowTransferProgressCard
import com.example.ui.library.media.LwflowVoiceRecorderControl
import com.example.ui.library.navigation.LwflowBreadcrumbs
import com.example.ui.library.navigation.LwflowExpandableMenu
import com.example.ui.library.navigation.LwflowNavDestination
import com.example.ui.library.navigation.LwflowPagination
import com.example.ui.library.navigation.LwflowStepper
import com.example.ui.library.navigation.LwflowTabs
import com.example.ui.library.navigation.LwflowTopBar
import com.example.ui.library.overlays.LwflowBanner
import com.example.ui.library.overlays.LwflowBannerTone
import com.example.ui.library.overlays.LwflowBottomSheet
import com.example.ui.library.overlays.LwflowCommandItem
import com.example.ui.library.overlays.LwflowCommandPalette
import com.example.ui.library.overlays.LwflowConfirmDialog
import com.example.ui.library.overlays.LwflowPopover
import com.example.ui.library.plugin.LwflowMcpServerCard
import com.example.ui.library.plugin.LwflowPluginCard
import com.example.ui.library.plugin.LwflowPluginCategoryFilter
import com.example.ui.library.plugin.LwflowPluginPermissionRow
import com.example.ui.library.registry.UiCategoryId
import com.example.ui.library.states.LwflowComponentState
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import com.example.ui.library.workflow.LwflowCanvasZoomBar
import com.example.ui.library.workflow.LwflowConnectionCurvePreview
import com.example.ui.library.workflow.LwflowWorkflowExecutionBar
import com.example.ui.library.workflow.LwflowWorkflowMiniMap
import com.example.ui.library.workflow.LwflowWorkflowNodeCard

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UiShowcaseDemosPart1(
  category: UiCategoryId,
  selectedVariant: LwflowVariant,
  selectedSize: LwflowSize,
  selectedState: LwflowComponentState,
  onStatusToast: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md)) {
    when (category) {
      UiCategoryId.C01_LAYOUT -> {
        LwflowSection(
          title = "Section & Card (${selectedVariant.label})",
          subtitle = "State: ${selectedState.label}",
          icon = LwflowIcons.Layers,
          variant = selectedVariant,
        ) {
          LwflowCard(
            variant = selectedVariant,
            state = selectedState,
            onClick = { onStatusToast("LwflowCard clicked") },
            header = { Text("Card Header Slot", fontWeight = FontWeight.Bold) },
            footer = { Text("Card Footer Slot", style = MaterialTheme.typography.labelSmall) },
          ) {
            Text("Body slot adapts to ${selectedVariant.label} border and ${selectedState.label} ring.")
          }
        }
        LwflowDivider(label = "Grid & Split Layout")
        LwflowGrid(
          columns = 2,
          items =
            listOf(
              { LwflowPanel { Text("Grid Cell 1") } },
              { LwflowPanel { Text("Grid Cell 2") } },
            ),
        )
        LwflowSplitLayout(
          primary = { LwflowPanel { Text("Primary Pane (>=600dp side-by-side)") } },
          secondary = { LwflowPanel { Text("Secondary Pane") } },
        )
        LwflowResizablePanel(
          height = 120.dp,
          leadingPane = {
            Box(
              Modifier.fillMaxSize().background(Color(0xFF1F1638)).padding(12.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              Text("Drag divider ->")
            }
          },
          trailingPane = {
            Box(
              Modifier.fillMaxSize().background(Color(0xFF112138)).padding(12.dp),
              contentAlignment = Alignment.CenterEnd,
            ) {
              Text("<- Resizable")
            }
          },
        )
      }

      UiCategoryId.C02_NAVIGATION -> {
        var tabIdx by remember { mutableIntStateOf(0) }
        var page by remember { mutableIntStateOf(2) }
        var stepIdx by remember { mutableIntStateOf(1) }
        var selectedNav by remember { mutableStateOf("wf_list") }

        LwflowTopBar(
          title = "Embedded TopBar",
          subtitle = "Subtitle preview",
          onBack = { onStatusToast("TopBar Back tapped") },
        )
        LwflowTabs(
          tabs = listOf("Overview", "Nodes", "Logs", "Security"),
          selectedIndex = tabIdx,
          onSelectTab = { tabIdx = it },
          scrollable = true,
        )
        LwflowBreadcrumbs(
          items = listOf("Workspace", "Automation", "Weekly Digest"),
          onClickCrumb = { idx -> onStatusToast("Crumb $idx clicked") },
        )
        LwflowStepper(
          steps = listOf("Trigger", "AI Transform", "Slack Notify"),
          activeStepIndex = stepIdx,
          onSelectStep = { stepIdx = it },
        )
        LwflowPagination(currentPage = page, totalPages = 5, onPageChange = { page = it })
        LwflowExpandableMenu(
          destinations =
            listOf(
              LwflowNavDestination("wf_list", "Workflows", LwflowIcons.Workflow),
              LwflowNavDestination(
                id = "ai_group",
                label = "AI Suite",
                icon = LwflowIcons.Sparkles,
                children =
                  listOf(
                    LwflowNavDestination("ai_chat", "AI Chat", LwflowIcons.Bot),
                    LwflowNavDestination("ai_models", "Model Connections", LwflowIcons.Cpu),
                  ),
              ),
            ),
          selectedId = selectedNav,
          onSelectDestination = {
            selectedNav = it.id
            onStatusToast("Selected ${it.label}")
          },
        )
      }

      UiCategoryId.C03_INPUTS_FORMS -> {
        var email by remember { mutableStateOf("architect@lwflow.dev") }
        var pass by remember { mutableStateOf("Lwflow@2026") }
        var search by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("Sync Stripe invoices every Monday") }
        var provider by remember { mutableStateOf("Gemini 2.5 Flash") }
        var nodeHint by remember { mutableStateOf("HTTP") }
        var checked by remember { mutableStateOf(true) }
        var radio by remember { mutableStateOf("Auto-Approve Safe") }
        var toggle by remember { mutableStateOf(true) }
        var timeoutSec by remember { mutableFloatStateOf(30f) }

        val emailError = LwflowFormValidator.validateEmail(email)
        LwflowTextField(
          value = email,
          onValueChange = { email = it },
          label = "Workspace Email",
          leadingIcon = LwflowIcons.AtSign,
          errorText = emailError,
          helperText = "Validated live via LwflowFormValidator.validateEmail",
        )
        LwflowPasswordField(value = pass, onValueChange = { pass = it }, label = "API Secret / Password")
        LwflowSearchInput(query = search, onQueryChange = { search = it }, placeholder = "Search nodes or plugins...")
        LwflowTextArea(value = notes, onValueChange = { notes = it }, label = "Workflow Description")
        LwflowDropdown(
          label = "AI Model Provider",
          options = listOf("Gemini 2.5 Flash", "OpenAI GPT-4o", "Custom Endpoint"),
          selectedOption = provider,
          optionLabel = { it },
          onSelectOption = { provider = it },
        )
        LwflowAutocomplete(
          label = "Node Type Autocomplete",
          value = nodeHint,
          suggestions = listOf("HTTP Request", "Webhook Trigger", "AI Agent", "IF Condition", "MCP Tool"),
          onValueChange = { nodeHint = it },
        )
        LwflowCheckboxItem(label = "Enable retry on 5xx errors", checked = checked, onCheckedChange = { checked = it })
        LwflowRadioGroup(
          options = listOf("Require Human Approval", "Auto-Approve Safe"),
          selectedOption = radio,
          onSelectOption = { radio = it },
        )
        LwflowToggleRow(title = "Automatic Draft Saving", subtitle = "Snapshots edits on canvas", checked = toggle, onCheckedChange = { toggle = it })
        LwflowSliderField(label = "Node Timeout", value = timeoutSec, onValueChange = { timeoutSec = it }, valueRange = 5f..120f, unitSuffix = "s")
        LwflowPickerTriggerField(
          label = "Execution Schedule",
          displayValue = "Every Monday • 09:00 UTC",
          icon = LwflowIcons.Calendar,
          onClick = { onStatusToast("Date/Time picker triggered") },
        )
      }

      UiCategoryId.C04_BUTTONS_ACTIONS -> {
        var loading by remember { mutableStateOf(false) }
        LwflowButton(
          label = "Configured ${selectedVariant.label} (${selectedSize.label})",
          onClick = {
            loading = !loading
            onStatusToast("Toggled loading=$loading")
          },
          variant = selectedVariant,
          size = selectedSize,
          leadingIcon = LwflowIcons.Sparkles,
          enabled = selectedState != LwflowComponentState.DISABLED,
          isLoading = loading || selectedState == LwflowComponentState.LOADING,
          modifier = Modifier.fillMaxWidth().testTag("showcase_primary_button"),
        )
        LwflowSplitButton(
          primaryLabel = "Execute Draft",
          onPrimaryClick = { onStatusToast("Executed workflow draft") },
          menuActions =
            listOf(
              "Test Preview" to { onStatusToast("Test Preview chosen") },
              "Export JSON" to { onStatusToast("Export JSON chosen") },
            ),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LwflowActionButtons.Save(onClick = { onStatusToast("Saved") })
          LwflowActionButtons.Edit(onClick = { onStatusToast("Editing") })
          LwflowActionButtons.Delete(onClick = { onStatusToast("Delete requested") })
          LwflowActionButtons.Copy(onClick = { onStatusToast("Copied") })
          LwflowActionButtons.Share(onClick = { onStatusToast("Shared") })
          LwflowActionButtons.Upload(onClick = { onStatusToast("Upload") })
          LwflowActionButtons.Download(onClick = { onStatusToast("Download") })
          LwflowActionButtons.Undo(onClick = { onStatusToast("Undo") })
          LwflowActionButtons.Redo(onClick = { onStatusToast("Redo") })
        }
        LwflowFloatingAction(
          icon = LwflowIcons.Plus,
          contentDescription = "New Workflow",
          label = "New Flow",
          onClick = { onStatusToast("FAB clicked") },
        )
      }

      UiCategoryId.C05_DISPLAY_DATA -> {
        var chipSelected by remember { mutableStateOf(true) }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
          LwflowAvatar(name = "LW Architect", badgeOnline = true)
          LwflowBadge("Connected", PillTone.SUCCESS)
          LwflowTooltip(tooltipText = "Long-press tooltip active!") {
            LwflowTag(label = "Tooltip Chip", selected = chipSelected, onClick = { chipSelected = !chipSelected }, leadingIcon = LwflowIcons.Info)
          }
        }
        LwflowProgressIndicator(progress = 0.72f, label = "Syncing MCP Tools")
        LwflowDataTable(
          headers = listOf("Node", "Status", "Latency"),
          rows = listOf(listOf("Webhook", "Succeeded", "42ms"), listOf("Gemini Agent", "Succeeded", "610ms")),
          onRowClick = { rowIdx -> onStatusToast("Clicked row $rowIdx") },
        )
        LwflowListItem(
          title = "Slack #alerts Integration",
          subtitle = "OAuth connected • 4 actions",
          leadingIcon = LwflowIcons.Plug,
          trailingBadge = "Active",
          onClick = { onStatusToast("List item tapped") },
        )
        LwflowAccordion(title = "Execution Timeline & Carousel", subtitle = "Tap to expand", initiallyExpanded = true) {
          LwflowTimeline(
            entries =
              listOf(
                LwflowTimelineEntry("Trigger Fired", "10:42:01", "Webhook POST received", PillTone.PRIMARY),
                LwflowTimelineEntry("Agent Summarized", "10:42:03", "Gemini generated digest", PillTone.SUCCESS),
              ),
          )
        }
        LwflowCarousel(items = listOf("Template A", "Template B", "Template C")) { title ->
          LwflowPanel { Text(title, fontWeight = FontWeight.Bold) }
        }
      }

      UiCategoryId.C06_OVERLAYS_FEEDBACK -> {
        var showConfirm by remember { mutableStateOf(false) }
        var showSheet by remember { mutableStateOf(false) }
        var showPopover by remember { mutableStateOf(false) }
        var showCommand by remember { mutableStateOf(false) }

        LwflowBanner(
          message = "Workflow draft autosaved locally.",
          tone = LwflowBannerTone.SUCCESS,
          actionLabel = "Undo",
          onAction = { onStatusToast("Banner Undo clicked") },
        )
        LwflowBanner(
          message = "Approval required before browser DOM click.",
          tone = LwflowBannerTone.WARNING,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
          LwflowButton("Confirm Dialog", onClick = { showConfirm = true }, variant = LwflowVariant.DESTRUCTIVE, size = LwflowSize.SM)
          LwflowButton("Bottom Sheet", onClick = { showSheet = true }, variant = LwflowVariant.OUTLINE, size = LwflowSize.SM)
          Box {
            LwflowButton("Popover", onClick = { showPopover = !showPopover }, variant = LwflowVariant.SOFT, size = LwflowSize.SM)
            LwflowPopover(expanded = showPopover, onDismiss = { showPopover = false }) {
              Text("Anchored Popover Content", fontWeight = FontWeight.SemiBold)
            }
          }
          LwflowButton("Command Palette", onClick = { showCommand = true }, variant = LwflowVariant.PRIMARY, size = LwflowSize.SM)
        }
        LwflowConfirmDialog(
          visible = showConfirm,
          title = "Revoke API Token?",
          message = "Workflows using this credential will pause until reconnected.",
          destructive = true,
          onConfirm = {
            showConfirm = false
            onStatusToast("Confirmed")
          },
          onDismiss = { showConfirm = false },
        )
        LwflowBottomSheet(visible = showSheet, title = "Node Inspector Sheet", onDismiss = { showSheet = false }) {
          Text("Bottom sheets compose with LwflowDragHandle() and adaptive padding.")
          LwflowButton("Done", onClick = { showSheet = false }, modifier = Modifier.fillMaxWidth())
        }
        LwflowCommandPalette(
          visible = showCommand,
          commands =
            listOf(
              LwflowCommandItem("cmd_wf", "New Workflow", "Workflow", LwflowIcons.Workflow, "Ctrl+N") { onStatusToast("New Workflow") },
              LwflowCommandItem("cmd_mcp", "Sync MCP Servers", "Plugins", LwflowIcons.Server, "Ctrl+M") { onStatusToast("Sync MCP") },
            ),
          onDismiss = { showCommand = false },
        )
      }

      UiCategoryId.C07_AI_COMPONENTS -> {
        var composerText by remember { mutableStateOf("") }
        LwflowAiModelConnectionCard(
          modelName = "Gemini 2.5 Flash",
          providerLabel = "Google Gemini",
          isConnected = true,
          latencyMs = 148,
          onTest = { onStatusToast("Model connection tested") },
          onSelect = { onStatusToast("Selected Gemini 2.5 Flash") },
        )
        LwflowAiMessageBubble(
          text = "@slack Summarize today's alerts without creating a workflow.",
          isUser = true,
        )
        LwflowAiMessageBubble(
          text = "Checked connected @slack channel #ops: 3 resolved incidents, 0 critical open.",
          isUser = false,
          modelLabel = "Gemini 2.5 Flash",
          isStreaming = false,
          onCopy = { onStatusToast("Copied AI response") },
          onFeedback = { helpful -> onStatusToast("Feedback helpful=$helpful") },
        )
        LwflowToolExecutionCard(
          toolName = "@slack.read_messages",
          statusLabel = "Verified",
          tone = PillTone.SUCCESS,
          outputSummary = "Read 12 messages from #ops with user permission.",
        )
        LwflowTokenCounterPill(tokensUsed = 1280, tokenBudget = 8192)
        LwflowPromptSuggestionsBar(
          suggestions = listOf("@github list PRs", "Summarize emails", "Check MCP status"),
          onSelectSuggestion = { composerText = it },
        )
        LwflowAiComposer(
          value = composerText,
          onValueChange = { composerText = it },
          onSend = {
            onStatusToast("Sent: $composerText")
            composerText = ""
          },
          onAttachClick = { onStatusToast("Attachment picker") },
          onEnhancePrompt = { composerText = "Detailed: $composerText" },
        )
      }

      UiCategoryId.C08_WORKFLOW_COMPONENTS -> {
        var zoom by remember { mutableIntStateOf(100) }
        var running by remember { mutableStateOf(false) }
        var paused by remember { mutableStateOf(false) }
        val demoNodes =
          remember {
            listOf(
              WorkflowNode(
                id = "n1",
                type = WorkflowNodeType.TRIGGER_WEBHOOK,
                label = "Stripe Webhook",
                configSummary = "POST /hooks/stripe",
                posX = 40f,
                posY = 80f,
              ),
              WorkflowNode(
                id = "n2",
                type = WorkflowNodeType.AI_AGENT,
                label = "Triage Agent",
                configSummary = "Classify & route priority",
                posX = 280f,
                posY = 160f,
              ),
            )
          }
        LwflowWorkflowExecutionBar(
          isRunning = running,
          isPaused = paused,
          onRunOrResume = {
            running = true
            paused = false
          },
          onPause = { paused = true },
          onStop = {
            running = false
            paused = false
          },
        )
        demoNodes.forEachIndexed { idx, node ->
          LwflowWorkflowNodeCard(
            node = node,
            isSelected = idx == 1,
            statusLabel = if (running) "Running" else "Ready",
            statusTone = if (running) PillTone.PRIMARY else PillTone.SUCCESS,
            onClick = { onStatusToast("Inspect ${node.label}") },
          )
        }
        LwflowConnectionCurvePreview()
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          LwflowCanvasZoomBar(
            zoomPercent = zoom,
            onZoomOut = { zoom = (zoom - 15).coerceAtLeast(50) },
            onResetZoom = { zoom = 100 },
            onZoomIn = { zoom = (zoom + 15).coerceAtMost(200) },
          )
          LwflowWorkflowMiniMap(nodes = demoNodes, selectedNodeId = "n2")
        }
      }

      UiCategoryId.C09_PLUGIN_COMPONENTS -> {
        var selectedCat by remember { mutableStateOf<IntegrationCategory?>(null) }
        var scopeGranted by remember { mutableStateOf(true) }
        val demoPlugin =
          remember {
            IntegrationDefinition(
              id = "slack",
              name = "Slack",
              category = IntegrationCategory.COMMUNICATION,
              summary = "Send messages, read channels, and trigger flows on mentions.",
              authType = "OAuth 2.0",
              requiredScopes = listOf("channels:read", "chat:write"),
              triggers = listOf("New Mention"),
              actions = listOf("Post Message"),
              availability = ApiAvailabilityTier.OAUTH_BACKEND_REQUIRED,
              docsHint = "Configure Slack App OAuth scopes.",
            )
          }
        LwflowPluginCategoryFilter(selectedCategory = selectedCat, onSelectCategory = { selectedCat = it })
        LwflowPluginCard(
          plugin = demoPlugin,
          isInstalled = true,
          isConnected = true,
          onPrimaryAction = { onStatusToast("Tested Slack connection") },
          onOpenDetails = { onStatusToast("Opened Slack details") },
        )
        LwflowPluginPermissionRow(
          scopeName = "chat:write",
          scopeDescription = "Allow AI Chat @slack or workflows to post messages",
          granted = scopeGranted,
          onToggle = { scopeGranted = it },
        )
        LwflowMcpServerCard(
          serverName = "Filesystem MCP",
          endpointUrl = "https://mcp.lwflow.local/sse",
          toolCount = 6,
          isHealthy = true,
          onSync = { onStatusToast("MCP tools synced") },
        )
      }

      UiCategoryId.C10_BROWSER_COMPONENTS -> {
        var url by remember { mutableStateOf("https://docs.lwflow.dev") }
        var approved by remember { mutableStateOf(false) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          LwflowBrowserTabChip(title = "LWflow Docs", isSelected = true, onSelect = {}, onClose = { onStatusToast("Closed tab 1") })
          LwflowBrowserTabChip(title = "GitHub PRs", isSelected = false, onSelect = { url = "https://github.com" }, onClose = { onStatusToast("Closed tab 2") })
        }
        LwflowBrowserToolbar(
          urlText = url,
          onUrlChange = { url = it },
          onNavigate = { onStatusToast("Navigated to $url") },
          onBack = { onStatusToast("Browser Back") },
          onForward = { onStatusToast("Browser Forward") },
          onReload = { onStatusToast("Reloaded $url") },
        )
        LwflowBrowserAutomationGateCard(
          targetUrl = url,
          isApproved = approved,
          onRequestApproval = { approved = true },
          onRevokeApproval = { approved = false },
        )
      }

      UiCategoryId.C11_MEDIA_COMPONENTS -> {
        val context = LocalContext.current
        var pickedMediaUri by remember { mutableStateOf<Uri?>(null) }
        var pickedPdfUri by remember { mutableStateOf<Uri?>(null) }
        var pickedAudioUri by remember { mutableStateOf<Uri?>(null) }
        var playing by remember { mutableStateOf(false) }
        var progress by remember { mutableFloatStateOf(0.35f) }
        var recording by remember { mutableStateOf(false) }

        val pdfLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) pickedPdfUri = uri
          }
        val audioLauncher =
          rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) pickedAudioUri = uri
          }

        LwflowPhotoPickerUploadZone(
          title = "Pick Image or Video",
          subtitle = "Zero-permission Android Photo Picker",
          onPickedUri = { uri ->
            pickedMediaUri = uri
            onStatusToast("Selected media: ${uri.lastPathSegment ?: "item"}")
          },
        )
        if (pickedMediaUri != null) {
          val mime = remember(pickedMediaUri) { context.contentResolver.getType(pickedMediaUri!!).orEmpty() }
          if (mime.startsWith("video/")) {
            LwflowBoundVideoPlayer(videoUri = pickedMediaUri!!, title = "Picked Video")
          } else {
            LwflowImageViewerCard(
              imageUrl = pickedMediaUri.toString(),
              title = pickedMediaUri?.lastPathSegment ?: "Picked Image",
              onDownload = { onStatusToast("Saved image action triggered") },
            )
          }
        }
        LwflowPdfDocumentViewerCard(
          pdfUri = pickedPdfUri,
          title = "Native PdfRenderer Document Viewer",
          onPickPdf = { pdfLauncher.launch(arrayOf("application/pdf")) },
        )
        if (pickedAudioUri != null) {
          LwflowBoundAudioPlayer(
            audioUri = pickedAudioUri,
            title = pickedAudioUri?.lastPathSegment ?: "Audio Track",
          )
        } else {
          LwflowMediaPlayerBar(
            title = "Execution Audio Summary.mp3 (Tap folder below to load audio)",
            isVideo = false,
            isPlaying = playing,
            progress = progress,
            durationLabel = "01:42",
            onTogglePlay = { playing = !playing },
            onSeek = { progress = it },
          )
        }
        LwflowButton(
          label = "Open Device Audio File (MediaPlayer)",
          onClick = { audioLauncher.launch(arrayOf("audio/*")) },
          variant = LwflowVariant.OUTLINE,
          size = LwflowSize.SM,
          leadingIcon = LwflowIcons.Volume2,
          modifier = Modifier.fillMaxWidth(),
        )
        LwflowVoiceRecorderControl(isRecording = recording, onToggleRecording = { recording = !recording })
        LwflowFileAttachmentRow(
          fileName = "workflow_backup_v4.json",
          fileMeta = "JSON • 48 KB",
          isPdfOrDoc = true,
          onPreview = { onStatusToast("Preview attachment") },
          onRemove = { onStatusToast("Removed attachment") },
        )
        LwflowTransferProgressCard(fileName = "dataset_export.csv", progress = 0.68f, isUpload = false)
      }

      UiCategoryId.C12_CHARTS_VISUALIZATION -> {
        var filterIdx by remember { mutableIntStateOf(0) }
        val points =
          remember {
            listOf(
              LwflowChartPoint("Mon", 34f, 18f),
              LwflowChartPoint("Tue", 52f, 29f),
              LwflowChartPoint("Wed", 46f, 38f),
              LwflowChartPoint("Thu", 78f, 44f),
              LwflowChartPoint("Fri", 65f, 52f),
            )
          }
        LwflowChartContainer(
          title = "Workflow Executions (Tap Bars for Tooltip)",
          filterOptions = listOf("7D", "30D", "90D"),
          selectedFilterIndex = filterIdx,
          onSelectFilter = { filterIdx = it },
          onExportCsv = { onStatusToast("Exported chart CSV") },
        ) {
          LwflowBarChart(points = points)
        }
        LwflowChartContainer(title = "Latency Trend (Line & Area)") {
          LwflowLineAreaChart(points = points, fillArea = true)
        }
        LwflowChartContainer(title = "Distribution (Donut & Gauge)") {
          LwflowPieOrDonutChart(points = points.take(4), donut = true)
          LwflowGaugeChart(value = 94f, maxValue = 100f, label = "SLA Uptime")
        }
        LwflowChartContainer(title = "Scatter, Radar, Funnel & Activity Heatmap") {
          LwflowScatterChart(points = points)
          LwflowRadarChart(points = points)
          LwflowFunnelChart(stages = listOf(LwflowChartPoint("Triggered", 100f), LwflowChartPoint("Validated", 84f), LwflowChartPoint("Completed", 78f)))
          LwflowHeatmap(
            matrix =
              listOf(
                listOf(1f, 3f, 8f, 4f, 6f),
                listOf(5f, 9f, 2f, 7f, 3f),
              ),
          )
        }
      }

      else -> Unit
    }
  }
}
