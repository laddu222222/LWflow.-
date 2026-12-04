package com.example.ui.screens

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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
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
import com.example.ui.viewmodel.TerminalSandboxState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TerminalScreen(
  state: TerminalSandboxState,
  onLoadInfo: () -> Unit,
  onRunCommand: (String) -> Unit,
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
  var selectedTab by rememberSaveable { mutableIntStateOf(0) }
  var commandInput by rememberSaveable { mutableStateOf("") }
  var newFileName by rememberSaveable { mutableStateOf("") }
  var fileEditorPath by remember(state.openedFilePath) { mutableStateOf(state.openedFilePath) }
  var fileEditorContent by remember(state.openedFilePath, state.openedFileContent) { mutableStateOf(state.openedFileContent) }
  var commitMessage by rememberSaveable { mutableStateOf("Update workspace script") }
  var branchName by rememberSaveable { mutableStateOf("") }
  var aiGoalInput by rememberSaveable { mutableStateOf("") }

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
              Column {
                Text(
                  "Linux Terminal Sandbox",
                  style = MaterialTheme.typography.titleMedium,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text =
                    if (state.isConnected) "cwd: /${state.cwd.ifBlank { "" }} • git: ${state.gitBranch.ifBlank { "none" }}"
                    else "Connect LWflow Server to run isolated sandbox commands",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            },
            navigationIcon = {
              if (!isPrimaryTab && onBack != null) {
                IconButton(
                  onClick = onBack,
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("terminal_back_button"),
                ) {
                  Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
              }
            },
            actions = {
              IconButton(
                onClick = onLoadInfo,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("terminal_refresh_button"),
              ) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh sandbox status")
              }
              IconButton(
                onClick = onOpenServerSettings,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("terminal_server_settings_button"),
              ) {
                Icon(Icons.Default.Settings, contentDescription = "Server connection settings")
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
              .padding(bottom = if (showBottomBarClearance) 84.dp else 0.dp)
              .imePadding(),
        ) {
        if (!state.isConnected) {
          LwflowGlassCard(
            highlightBorder = true,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("terminal_disconnected_card"),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Icon(Icons.Default.CloudOff, contentDescription = "Sandbox disconnected", tint = NeonCyan)
              Column(modifier = Modifier.weight(1f)) {
                Text("Backend Sandbox Not Connected", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                  state.errorMessage ?: "Sign in to your LWflow Server in Profile Settings to enable isolated Linux commands, files, and Git.",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              OutlinedButton(
                onClick = onOpenServerSettings,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terminal_open_server_btn"),
              ) {
                Text("Connect")
              }
            }
          }
        } else if (!state.errorMessage.isNullOrBlank()) {
          Surface(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
          ) {
            Text(
              state.errorMessage,
              modifier = Modifier.padding(12.dp),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onErrorContainer,
            )
          }
        }

        val tabs = listOf("Console", "Files", "Git", "AI Assist")
        TabRow(
          selectedTabIndex = selectedTab,
          containerColor = Color.Transparent,
          contentColor = NeonCyan,
        ) {
          tabs.forEachIndexed { idx, label ->
            Tab(
              selected = selectedTab == idx,
              onClick = { selectedTab = idx },
              modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terminal_tab_$idx"),
              text = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            )
          }
        }

        when (selectedTab) {
          0 -> {
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf("pwd", "ls -la", "node -v", "python3 --version", "git status").forEach { quickCmd ->
                  FilterChip(
                    selected = false,
                    onClick = { onRunCommand(quickCmd) },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    label = { Text(quickCmd, fontFamily = FontFamily.Monospace) },
                  )
                }
              }
              Spacer(Modifier.height(8.dp))
              LazyColumn(
                modifier =
                  Modifier.weight(1f)
                    .fillMaxWidth()
                    .background(CodeSurfaceDark, RoundedCornerShape(16.dp))
                    .border(1.dp, NeonViolet.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                    .padding(12.dp)
                    .testTag("terminal_console_log"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                if (state.history.isEmpty()) {
                  item {
                    Text(
                      text =
                        if (state.isConnected) "Sandbox ready. Run allowlisted Linux, Node.js, Python, or Git commands below."
                        else "Connect LWflow Server in Profile Settings to run commands in your workspace Linux sandbox.",
                      color = CodeTextLight.copy(alpha = 0.72f),
                      fontFamily = FontFamily.Monospace,
                      style = MaterialTheme.typography.bodySmall,
                    )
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
              Spacer(Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = commandInput,
                  onValueChange = { commandInput = it },
                  modifier = Modifier.weight(1f).testTag("terminal_command_input"),
                  placeholder = { Text("node -e \"console.log(1+1)\" or ls -la") },
                  singleLine = true,
                  leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null, tint = NeonCyan) },
                  keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                  keyboardActions =
                    KeyboardActions(
                      onSend = {
                        if (commandInput.isNotBlank() && !state.isBusy) {
                          val cmd = commandInput
                          commandInput = ""
                          onRunCommand(cmd)
                        }
                      },
                    ),
                )
                IconButton(
                  onClick = {
                    val cmd = commandInput
                    commandInput = ""
                    onRunCommand(cmd)
                  },
                  enabled = commandInput.isNotBlank() && !state.isBusy,
                  modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp).testTag("terminal_run_button"),
                ) {
                  if (state.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                  } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Execute command", tint = NeonCyan)
                  }
                }
              }
            }
          }

          1 -> {
            Column(
              modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = newFileName,
                  onValueChange = { newFileName = it },
                  modifier = Modifier.weight(1f).testTag("terminal_new_filename_input"),
                  label = { Text("New or existing relative path") },
                  placeholder = { Text("scripts/hello.js") },
                  singleLine = true,
                )
                OutlinedButton(
                  onClick = {
                    val target = newFileName.trim().ifBlank { "hello.js" }
                    fileEditorPath = target
                    if (fileEditorContent.isBlank()) {
                      fileEditorContent = "// LWflow sandbox script\nconsole.log('Ready');\n"
                    }
                    onSaveFile(target, fileEditorContent)
                  },
                  enabled = !state.isBusy,
                  modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terminal_create_file_btn"),
                ) {
                  Icon(Icons.Default.Add, contentDescription = "Create file")
                  Spacer(Modifier.width(4.dp))
                  Text("Create")
                }
              }

              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      "Workspace Files (/${state.cwd.ifBlank { "" }})",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.SemiBold,
                    )
                    Row {
                      if (state.cwd.isNotBlank()) {
                        TextButton(onClick = { onRefreshFiles(state.cwd.substringBeforeLast('/', "")) }) {
                          Text("Up")
                        }
                      }
                      TextButton(onClick = { onRefreshFiles(state.cwd) }) {
                        Text("Refresh")
                      }
                    }
                  }
                  if (state.files.isEmpty()) {
                    Text(
                      "No files in this directory yet. Create one above to write Node/Python scripts.",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  } else {
                    state.files.forEach { entry ->
                      Row(
                        modifier =
                          Modifier.fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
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
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                          Text(entry.name, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                          Text(
                            if (entry.isDirectory) "Directory" else "${entry.sizeBytes} bytes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                        }
                        if (!entry.isDirectory) {
                          IconButton(
                            onClick = { onDeleteFile(entry.path) },
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                          ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${entry.name}")
                          }
                        }
                      }
                    }
                  }
                }
              }

              if (fileEditorPath.isNotBlank()) {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                      modifier = Modifier.fillMaxWidth(),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Text("Editing: $fileEditorPath", style = MaterialTheme.typography.titleSmall, fontFamily = FontFamily.Monospace)
                      PrimaryGradientButton(
                        onClick = { onSaveFile(fileEditorPath, fileEditorContent) },
                        enabled = !state.isBusy,
                        modifier = Modifier.testTag("terminal_save_file_btn"),
                      ) {
                        Icon(Icons.Default.Save, contentDescription = "Save file")
                        Spacer(Modifier.width(6.dp))
                        Text("Save")
                      }
                    }
                    OutlinedTextField(
                      value = fileEditorContent,
                      onValueChange = { fileEditorContent = it },
                      modifier = Modifier.fillMaxWidth().height(200.dp).testTag("terminal_file_editor_input"),
                      textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    )
                  }
                }
              }
            }
          }

          2 -> {
            Column(
              modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Text("Repository Actions", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    listOf("init", "status", "diff", "log", "branch", "add").forEach { action ->
                      OutlinedButton(
                        onClick = { onRunGit(action, null, null) },
                        enabled = !state.isBusy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terminal_git_$action"),
                      ) {
                        Text(action.uppercase())
                      }
                    }
                  }
                  OutlinedTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    modifier = Modifier.fillMaxWidth().testTag("terminal_git_commit_input"),
                    label = { Text("Commit Message") },
                    singleLine = true,
                  )
                  PrimaryGradientButton(
                    onClick = { onRunGit("commit", commitMessage.trim(), null) },
                    enabled = commitMessage.isNotBlank() && !state.isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("terminal_git_commit_btn"),
                  ) {
                    Text("Commit Staged Changes")
                  }
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    OutlinedTextField(
                      value = branchName,
                      onValueChange = { branchName = it },
                      modifier = Modifier.weight(1f),
                      label = { Text("Branch Name") },
                      placeholder = { Text("feature/automation") },
                      singleLine = true,
                    )
                    OutlinedButton(
                      onClick = { onRunGit("checkout", null, branchName.trim()) },
                      enabled = branchName.isNotBlank() && !state.isBusy,
                      modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                      Text("Checkout")
                    }
                  }
                }
              }

              if (state.gitOutput.isNotBlank()) {
                Surface(
                  modifier = Modifier.fillMaxWidth(),
                  shape = RoundedCornerShape(14.dp),
                  color = CodeSurfaceDark,
                ) {
                  Text(
                    state.gitOutput,
                    modifier = Modifier.padding(14.dp),
                    color = CodeTextLight,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodySmall,
                  )
                }
              }
            }
          }

          else -> {
            Column(
              modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              LwflowGlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = NeonViolet)
                    Text("AI Terminal Assistant", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                  }
                  Text(
                    "Describe what you want to run, inspect, debug, or script inside this sandbox. Suggested commands only use allowlisted safe binaries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  OutlinedTextField(
                    value = aiGoalInput,
                    onValueChange = { aiGoalInput = it },
                    modifier = Modifier.fillMaxWidth().testTag("terminal_ai_goal_input"),
                    label = { Text("What would you like to do?") },
                    placeholder = { Text("Find all JS files and inspect syntax with node") },
                    minLines = 2,
                  )
                  PrimaryGradientButton(
                    onClick = { onRequestAiAssist(aiGoalInput) },
                    enabled = aiGoalInput.isNotBlank() && !state.isBusy,
                    modifier = Modifier.fillMaxWidth().testTag("terminal_ai_suggest_btn"),
                  ) {
                    Text(if (state.isBusy) "Thinking..." else "Suggest Command")
                  }
                }
              }

              if (state.aiSuggestedCommand.isNotBlank() || state.aiExplanation.isNotBlank()) {
                LwflowGlassCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                      "Suggested Command (${state.aiModelUsed.ifBlank { "AI" }})",
                      style = MaterialTheme.typography.labelLarge,
                      color = NeonCyan,
                    )
                    if (state.aiSuggestedCommand.isNotBlank()) {
                      Surface(shape = RoundedCornerShape(10.dp), color = CodeSurfaceDark, modifier = Modifier.fillMaxWidth()) {
                        Text(
                          "$ ${state.aiSuggestedCommand}",
                          modifier = Modifier.padding(10.dp),
                          color = CodeTextLight,
                          fontFamily = FontFamily.Monospace,
                          style = MaterialTheme.typography.bodySmall,
                        )
                      }
                      OutlinedButton(
                        onClick = {
                          val cmd = state.aiSuggestedCommand
                          selectedTab = 0
                          onRunCommand(cmd)
                        },
                        enabled = state.isConnected && !state.isBusy,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp).testTag("terminal_ai_run_suggested_btn"),
                      ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Run in Console")
                      }
                    }
                    if (state.aiExplanation.isNotBlank()) {
                      Text(state.aiExplanation, style = MaterialTheme.typography.bodySmall)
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
}
