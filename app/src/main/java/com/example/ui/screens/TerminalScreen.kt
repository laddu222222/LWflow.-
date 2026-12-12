package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ClearAll
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.components.LwflowGlassCanvas
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PrimaryGradientButton
import com.example.ui.theme.CodeSurfaceDark
import com.example.ui.theme.CodeTextLight
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.NeonVioletBright
import com.example.ui.viewmodel.TerminalSandboxState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TerminalScreen(
  state: TerminalSandboxState,
  onLoadInfo: () -> Unit,
  onRunCommand: (String) -> Unit,
  onClearConsole: () -> Unit = {},
  onRefreshFiles: (String) -> Unit,
  onReadFile: (String) -> Unit,
  onSaveFile: (String, String) -> Unit,
  onDeleteFile: (String) -> Unit,
  onRunGit: (String, String?, String?) -> Unit,
  onRequestAiAssist: (String) -> Unit,
  onOpenServerSettings: () -> Unit,
  onBack: (() -> Unit)? = null,
  isPrimaryTab: Boolean = false,
) {
  val context = LocalContext.current
  var selectedSubSection by rememberSaveable { mutableStateOf("Terminal") }
  var selectedSessionIndex by rememberSaveable { mutableIntStateOf(0) }
  var commandInput by rememberSaveable { mutableStateOf("") }
  var newFileName by rememberSaveable { mutableStateOf("") }
  var fileEditorPath by remember(state.openedFilePath) { mutableStateOf(state.openedFilePath) }
  var fileEditorContent by remember(state.openedFilePath, state.openedFileContent) { mutableStateOf(state.openedFileContent) }
  var commitMessage by rememberSaveable { mutableStateOf("Update workspace script") }
  var branchName by rememberSaveable { mutableStateOf("") }
  var aiGoalInput by rememberSaveable { mutableStateOf("") }
  var isExpanded by rememberSaveable { mutableStateOf(false) }
  var pendingDangerousCommand by remember { mutableStateOf<Pair<String, String>?>(null) }

  fun submitSafeCommand(rawCmd: String) {
    val clean = rawCmd.trim()
    if (clean.isEmpty() || state.isBusy) return
    val check = com.example.domain.engine.TerminalCommandSafety.evaluateCommand(clean)
    if (check.verdict == com.example.domain.engine.TerminalSafetyVerdict.REQUIRES_CONFIRMATION) {
      pendingDangerousCommand = clean to check.reason
    } else {
      onRunCommand(clean)
    }
  }

  val sessions = listOf(
    Triple("Session 1", Icons.Default.Terminal, NeonCyan),
    Triple("Python", Icons.Default.Description, Color(0xFFFACC15)),
    Triple("Node.js", Icons.Default.Description, Color(0xFF4ADE80)),
  )

  val navItems = listOf(
    "Terminal" to Icons.Default.Terminal,
    "Sessions" to Icons.Default.Terminal,
    "Files" to Icons.Default.Folder,
    "Processes" to Icons.Default.Speed,
    "Environment" to Icons.Default.Settings,
    "Git" to Icons.Default.Description,
    "Ports & Servers" to Icons.Default.CloudOff,
    "Settings" to Icons.Default.Settings,
  )

  LaunchedEffect(Unit) {
    onLoadInfo()
  }

  LwflowGlassCanvas {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useRail = maxWidth >= 840.dp
      val imeVisible = WindowInsets.isImeVisible
      val showBottomBarClearance = isPrimaryTab && !useRail && !imeVisible

      Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = if (isPrimaryTab) WindowInsets(0, 0, 0, 0) else ScaffoldDefaults.contentWindowInsets,
        topBar = {
          TopAppBar(
            title = {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(10.dp),
                  color = NeonViolet.copy(alpha = 0.25f),
                  border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.5f)),
                  modifier = Modifier.size(36.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(20.dp))
                  }
                }
                Column {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("LWflow", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Terminal", style = MaterialTheme.typography.titleMedium, color = NeonCyan, fontWeight = FontWeight.SemiBold)
                  }
                  Text(
                    text = if (state.isConnected) "cwd: /${state.cwd.ifBlank { "" }} • git: ${state.gitBranch.ifBlank { "none" }}" else "Disconnected",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                  )
                }
              }
            },
            navigationIcon = {
              if (!isPrimaryTab && onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.defaultMinSize(48.dp, 48.dp)) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
              }
            },
            actions = {
              PrimaryGradientButton(
                onClick = { selectedSessionIndex = sessions.size },
                modifier = Modifier.padding(end = 8.dp).height(36.dp).testTag("terminal_new_session_btn"),
              ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("New Session", style = MaterialTheme.typography.labelMedium)
              }
              IconButton(
                onClick = onOpenServerSettings,
                modifier = Modifier.defaultMinSize(48.dp, 48.dp).testTag("terminal_settings_btn"),
              ) {
                Icon(Icons.Default.Settings, contentDescription = "Settings", tint = MaterialTheme.colorScheme.onSurface)
              }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
          )
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding)
            .padding(bottom = if (showBottomBarClearance) 84.dp else 0.dp)
            .navigationBarsPadding()
            .imePadding(),
        ) {
          // Left Navigation Rail (for wide layouts or toggleable)
          if (useRail) {
            Surface(
              modifier = Modifier.width(200.dp).fillMaxHeight().padding(start = 12.dp, bottom = 12.dp),
              shape = RoundedCornerShape(16.dp),
              color = CodeSurfaceDark.copy(alpha = 0.85f),
              border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.3f)),
            ) {
              Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                navItems.forEach { (label, icon) ->
                  val selected = selectedSubSection == label
                  Surface(
                    onClick = {
                      selectedSubSection = label
                      if (label == "Settings") onOpenServerSettings()
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (selected) NeonViolet.copy(alpha = 0.35f) else Color.Transparent,
                    border = if (selected) BorderStroke(1.dp, NeonCyan.copy(alpha = 0.45f)) else null,
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) NeonCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                      )
                      Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                      )
                    }
                  }
                }
              }
            }
            Spacer(Modifier.width(12.dp))
          }

          // Right Workspace Content
          Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            // Session Tabs Strip
            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              sessions.forEachIndexed { idx, (title, icon, badgeColor) ->
                val selected = selectedSessionIndex == idx
                Surface(
                  onClick = { selectedSessionIndex = idx },
                  shape = RoundedCornerShape(12.dp),
                  color = if (selected) NeonViolet.copy(alpha = 0.4f) else CodeSurfaceDark.copy(alpha = 0.6f),
                  border = BorderStroke(1.dp, if (selected) NeonCyan.copy(alpha = 0.5f) else NeonViolet.copy(alpha = 0.2f)),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                  ) {
                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(16.dp))
                    Text(
                      text = title,
                      style = MaterialTheme.typography.labelMedium,
                      color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(badgeColor))
                  }
                }
              }
              IconButton(onClick = { selectedSessionIndex = sessions.size }) {
                Icon(Icons.Default.Add, contentDescription = "Add session", tint = NeonCyan)
              }
            }

            // Connection & Resource Status Row
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = CodeSurfaceDark.copy(alpha = 0.7f),
              border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.25f)),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  Box(
                    modifier =
                      Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (state.isConnected) Color(0xFF22C55E) else Color(0xFFF59E0B)),
                  )
                  Text(
                    text = if (state.isConnected) "Connected • Linux Sandbox" else "Local Diagnostics • Server Optional",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isConnected) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                    fontWeight = FontWeight.Medium,
                  )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = NeonCyan, modifier = Modifier.size(14.dp))
                    Text("${state.history.size} cmds", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                  }
                  Text("•", color = MaterialTheme.colorScheme.outline)
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(Icons.Default.Memory, contentDescription = null, tint = NeonVioletBright, modifier = Modifier.size(14.dp))
                    Text(
                      if (state.isConnected) "${state.allowedBinaries.size} bins" else "Safe Mode",
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            // Sub-section Routing
            when (selectedSubSection) {
              "Files" -> {
                Column(
                  modifier = Modifier.weight(1f).fillMaxWidth().background(CodeSurfaceDark, RoundedCornerShape(16.dp)).border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text("Workspace Files (/${state.cwd})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onRefreshFiles(state.cwd) }) { Text("Refresh") }
                  }
                  LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    items(state.files) { entry ->
                      Row(
                        modifier = Modifier
                          .fillMaxWidth()
                          .defaultMinSize(minHeight = 44.dp)
                          .clickable {
                            if (entry.isDirectory) onRefreshFiles(entry.path)
                            else onReadFile(entry.path)
                          }
                          .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Icon(
                          imageVector = if (entry.isDirectory) Icons.Default.Folder else Icons.Default.Description,
                          contentDescription = null,
                          tint = if (entry.isDirectory) NeonViolet else NeonCyan,
                          modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(entry.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (!entry.isDirectory) {
                          IconButton(onClick = { onDeleteFile(entry.path) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                          }
                        }
                      }
                    }
                  }
                }
              }

              "Git" -> {
                Column(
                  modifier = Modifier.weight(1f).fillMaxWidth().background(CodeSurfaceDark, RoundedCornerShape(16.dp)).border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(14.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Text("Git Repository Management", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf("status", "diff", "log", "branch").forEach { act ->
                      OutlinedButton(onClick = { onRunGit(act, null, null) }) { Text(act.uppercase()) }
                    }
                  }
                  OutlinedTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Commit Message") },
                    singleLine = true,
                  )
                  PrimaryGradientButton(
                    onClick = { onRunGit("commit", commitMessage, null) },
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Text("Commit Changes")
                  }
                  if (state.gitOutput.isNotBlank()) {
                    Surface(
                      modifier = Modifier.weight(1f).fillMaxWidth(),
                      shape = RoundedCornerShape(10.dp),
                      color = Color.Black.copy(alpha = 0.5f),
                    ) {
                      Text(
                        state.gitOutput,
                        modifier = Modifier.padding(10.dp),
                        fontFamily = FontFamily.Monospace,
                        color = CodeTextLight,
                        style = MaterialTheme.typography.bodySmall,
                      )
                    }
                  }
                }
              }

              "Environment", "Settings" -> {
                Column(
                  modifier = Modifier.weight(1f).fillMaxWidth().background(CodeSurfaceDark, RoundedCornerShape(16.dp)).border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(16.dp)).padding(16.dp),
                  verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  Text("Sandbox Environment & Settings", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("Connected Server: LWflow NestJS Backend", style = MaterialTheme.typography.bodyMedium)
                  PrimaryGradientButton(onClick = onOpenServerSettings, modifier = Modifier.fillMaxWidth()) {
                    Text("Configure Server & Credentials")
                  }
                }
              }

              else -> {
                // Main Terminal Console view
                Column(
                  modifier = Modifier.weight(1f).fillMaxWidth(),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  LazyColumn(
                    modifier = Modifier
                      .weight(1f)
                      .fillMaxWidth()
                      .background(CodeSurfaceDark, RoundedCornerShape(16.dp))
                      .border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                      .padding(12.dp)
                      .testTag("terminal_console_log"),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    if (state.history.isEmpty()) {
                      item {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                          Text("LWflow Terminal v1.0.0", color = NeonCyan, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
                          Text("Type 'help' or click quick commands below to see available sandbox features.", color = CodeTextLight.copy(alpha = 0.8f), fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                        }
                      }
                    } else {
                      items(state.history, key = { it.id }) { line ->
                        Column(modifier = Modifier.fillMaxWidth()) {
                          Text(
                            text = "$ ${line.command}  [exit ${line.exitCode} • ${line.durationMs}ms]",
                            color = NeonCyan,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelMedium,
                          )
                          if (line.stdout.isNotBlank()) {
                            Text(
                              text = line.stdout,
                              color = CodeTextLight,
                              fontFamily = FontFamily.Monospace,
                              style = MaterialTheme.typography.bodySmall,
                            )
                          }
                          if (line.stderr.isNotBlank()) {
                            Text(
                              text = line.stderr,
                              color = MaterialTheme.colorScheme.error,
                              fontFamily = FontFamily.Monospace,
                              style = MaterialTheme.typography.bodySmall,
                            )
                          }
                        }
                      }
                    }
                  }

                  // Action Toolbar: Run, Copy, Paste, Clear, Expand
                  Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CodeSurfaceDark.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, NeonViolet.copy(alpha = 0.25f)),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.SpaceAround,
                    ) {
                      TextButton(onClick = { submitSafeCommand(if (state.isConnected) "ls -la" else "help") }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp), tint = NeonCyan)
                        Spacer(Modifier.width(4.dp))
                        Text("Run", style = MaterialTheme.typography.labelMedium)
                      }
                      HorizontalDivider(modifier = Modifier.height(18.dp).width(1.dp), color = MaterialTheme.colorScheme.outlineVariant)
                      TextButton(onClick = {
                        val allText = state.history.joinToString("\n") { "$ ${it.command}\n${it.stdout}" }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Terminal Output", allText))
                      }) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Copy", style = MaterialTheme.typography.labelMedium)
                      }
                      HorizontalDivider(modifier = Modifier.height(18.dp).width(1.dp), color = MaterialTheme.colorScheme.outlineVariant)
                      TextButton(onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val pasteData = clipboard.primaryClip?.getItemAt(0)?.text?.toString().orEmpty()
                        if (pasteData.isNotBlank()) commandInput += pasteData
                      }) {
                        Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Paste", style = MaterialTheme.typography.labelMedium)
                      }
                      HorizontalDivider(modifier = Modifier.height(18.dp).width(1.dp), color = MaterialTheme.colorScheme.outlineVariant)
                      TextButton(
                        onClick = onClearConsole,
                        modifier = Modifier.testTag("terminal_clear_button"),
                      ) {
                        Icon(Icons.Default.ClearAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Clear", style = MaterialTheme.typography.labelMedium)
                      }
                      HorizontalDivider(modifier = Modifier.height(18.dp).width(1.dp), color = MaterialTheme.colorScheme.outlineVariant)
                      TextButton(onClick = { isExpanded = !isExpanded }) {
                        Icon(Icons.Default.Fullscreen, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Expand", style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }

                  // Command Input Row
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedTextField(
                      value = commandInput,
                      onValueChange = { commandInput = it },
                      modifier = Modifier.weight(1f).testTag("terminal_command_input"),
                      placeholder = { Text(if (state.isConnected) "Type a command..." else "Type 'help', 'status', or connect server...") },
                      singleLine = true,
                      leadingIcon = {
                        IconButton(onClick = { onRequestAiAssist(commandInput) }) {
                          Icon(Icons.Default.AutoAwesome, contentDescription = "AI Sparkle", tint = NeonVioletBright)
                        }
                      },
                      keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                      keyboardActions = KeyboardActions(
                        onSend = {
                          if (commandInput.isNotBlank() && !state.isBusy) {
                            val cmd = commandInput
                            commandInput = ""
                            submitSafeCommand(cmd)
                          }
                        },
                      ),
                      shape = RoundedCornerShape(14.dp),
                    )
                    IconButton(
                      onClick = {
                        val cmd = commandInput
                        commandInput = ""
                        submitSafeCommand(cmd)
                      },
                      enabled = commandInput.isNotBlank() && !state.isBusy,
                      modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(NeonViolet, NeonCyan)))
                        .testTag("terminal_run_button"),
                    ) {
                      if (state.isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = Color.White)
                      } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute command", tint = Color.White)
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
  }

  pendingDangerousCommand?.let { (cmd, reason) ->
    androidx.compose.material3.AlertDialog(
      onDismissRequest = { pendingDangerousCommand = null },
      title = { Text("Confirm Terminal Command", fontWeight = FontWeight.Bold) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(reason, style = MaterialTheme.typography.bodyMedium)
          Surface(
            color = CodeSurfaceDark,
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = "$ $cmd",
              fontFamily = FontFamily.Monospace,
              color = NeonCyan,
              style = MaterialTheme.typography.bodySmall,
              modifier = Modifier.padding(10.dp),
            )
          }
        }
      },
      confirmButton = {
        androidx.compose.material3.Button(
          onClick = {
            pendingDangerousCommand = null
            onRunCommand(cmd)
          },
        ) {
          Text("Execute Command")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDangerousCommand = null }) {
          Text("Cancel")
        }
      },
    )
  }
}
