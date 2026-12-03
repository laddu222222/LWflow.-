package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.domain.engine.AiConversationMessage
import com.example.domain.model.AiChatConversation
import com.example.domain.model.AiHistoryItem
import com.example.domain.model.AiHistoryType
import com.example.domain.model.AiWorkflowConversation
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.LwflowGlassCard
import com.example.ui.components.PillTone
import com.example.ui.components.StatusPill
import com.example.ui.theme.NeonCyan
import com.example.ui.viewmodel.LwflowViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTimestamp(epochMs: Long): String {
  return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(epochMs))
}

/**
 * AI Chat History Screen - Searchable list of AI chat conversations.
 * Supports rename, delete, archive, pin, and continue.
 * Completely separate from AI Workflow history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiChatHistoryScreen(
  viewModel: LwflowViewModel,
  onBack: () -> Unit,
  onOpenConversation: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  LaunchedEffect(Unit) {
    viewModel.loadAiChatHistory()
  }

  var searchQuery by remember { mutableStateOf("") }
  var showArchived by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<AiChatConversation?>(null) }
  var renameInput by remember { mutableStateOf("") }
  var deleteTarget by remember { mutableStateOf<AiChatConversation?>(null) }

  val activeConversations by viewModel.aiChatActiveConversations.collectAsStateWithLifecycle()
  val archivedConversations by viewModel.aiChatArchivedConversations.collectAsStateWithLifecycle()

  val filteredActive = remember(activeConversations, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) activeConversations
    else activeConversations.filter { c ->
      c.title.lowercase().contains(q)
    }
  }

  val filteredArchived = remember(archivedConversations, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) archivedConversations
    else archivedConversations.filter { c ->
      c.title.lowercase().contains(q)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Column {
            Text("AI Chat History", fontWeight = FontWeight.Bold)
            val displayedList = if (showArchived) filteredArchived else filteredActive
            Text(
              text = "${displayedList.size} conversation${if (displayedList.size != 1) "s" else ""}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (showArchived) {
            TextButton(onClick = { showArchived = false }, modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_chat_history_show_active")) {
              Text("Show Active")
            }
          } else {
            TextButton(onClick = { showArchived = true }, modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_chat_history_show_archived")) {
              Text("Show Archived")
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .imePadding(),
    ) {
      // Search bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        label = { Text("Search chat conversations") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_chat_history_search"),
      )
      Spacer(Modifier.height(12.dp))

      val conversations = if (showArchived) filteredArchived else filteredActive
      val sectionTitle = if (showArchived) "Archived" else "Active"

      if (conversations.isEmpty()) {
        EmptyStateCard(
          icon = if (showArchived) Icons.Default.Archive else Icons.Default.History,
          title = if (showArchived) "No archived chats" else "No chat history yet",
          message =
            if (showArchived)
              "Archived chats will appear here. Tap Archive on a conversation to hide it from the active list."
            else
              "Start a new AI Chat conversation to build your history. Chats are saved automatically.",
          modifier = Modifier.fillMaxWidth(),
        )
      } else {
        Text(
          text = sectionTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(conversations, key = { it.conversationId }) { conversation ->
            AiChatHistoryItemRow(
              conversation = conversation,
              isArchived = showArchived,
              onClick = { onOpenConversation(conversation.conversationId) },
              onRename = {
                renameTarget = conversation
                renameInput = conversation.title
              },
              onArchive = {
                if (showArchived) {
                  viewModel.unarchiveAiChatConversation(conversation.conversationId)
                } else {
                  viewModel.archiveAiChatConversation(conversation.conversationId)
                }
              },
              onPin = {
                if (conversation.isPinned) {
                  viewModel.unpinAiChatConversation(conversation.conversationId)
                } else {
                  viewModel.pinAiChatConversation(conversation.conversationId)
                }
              },
              onDelete = { deleteTarget = conversation },
            )
          }
        }
      }
    }
  }

  // Rename dialog
  renameTarget?.let { conversation ->
    AlertDialog(
      onDismissRequest = { renameTarget = null; renameInput = "" },
      title = { Text("Rename Chat Conversation") },
      text = {
        OutlinedTextField(
          value = renameInput,
          onValueChange = { renameInput = it },
          label = { Text("New name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.renameAiChatConversation(conversation.conversationId, renameInput)
            renameTarget = null
            renameInput = ""
          },
          enabled = renameInput.isNotBlank(),
          modifier = Modifier.testTag("ai_chat_history_rename_confirm"),
        ) { Text("Rename") }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null; renameInput = "" }) { Text("Cancel") }
      },
    )
  }

  // Delete confirmation dialog
  deleteTarget?.let { conversation ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Chat Conversation?") },
      text = {
        Text(
          "This will permanently delete '${conversation.title}' and all its messages. This cannot be undone.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteAiChatConversation(conversation.conversationId)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("ai_chat_history_delete_confirm"),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
  }
}

/**
 * Single row item for AI Chat History.
 */
@Composable
private fun AiChatHistoryItemRow(
  conversation: AiChatConversation,
  isArchived: Boolean,
  onClick: () -> Unit,
  onRename: () -> Unit,
  onArchive: () -> Unit,
  onPin: () -> Unit,
  onDelete: () -> Unit,
) {
  val isPinned = conversation.isPinned
  val displayTitle = conversation.title.ifBlank { "Untitled Chat" }
  val subtitle = "${conversation.messageCount} message${if (conversation.messageCount != 1) "s" else ""} • ${formatTimestamp(conversation.updatedAtEpochMs)}"

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(
      containerColor = if (isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
    ),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).testTag("ai_chat_history_item_${conversation.conversationId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isPinned) {
            Icon(
              imageVector = Icons.Default.Pin,
              contentDescription = "Pinned",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
          }
          if (isArchived) {
            Icon(
              imageVector = Icons.Default.Archive,
              contentDescription = "Archived",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onRename,
          modifier = Modifier.testTag("ai_chat_history_rename_${conversation.conversationId}"),
        ) {
          Icon(Icons.Default.Edit, contentDescription = "Rename", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
          onClick = onPin,
          modifier = Modifier.testTag("ai_chat_history_pin_${conversation.conversationId}"),
        ) {
          Icon(
            if (isPinned) Icons.Default.Pin else Icons.Default.Pin,
            contentDescription = if (isPinned) "Unpin" else "Pin",
            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onArchive,
          modifier = Modifier.testTag("ai_chat_history_archive_${conversation.conversationId}"),
        ) {
          Icon(
            if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
            contentDescription = if (isArchived) "Unarchive" else "Archive",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("ai_chat_history_delete_${conversation.conversationId}"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}

/**
 * AI Workflow History Screen - Searchable list of AI workflow conversations.
 * Supports rename, delete, archive, and continue.
 * Completely separate from AI Chat history.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiWorkflowHistoryScreen(
  viewModel: LwflowViewModel,
  onBack: () -> Unit,
  onOpenConversation: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  LaunchedEffect(Unit) {
    viewModel.loadAiWorkflowHistory()
  }

  var searchQuery by remember { mutableStateOf("") }
  var showArchived by remember { mutableStateOf(false) }
  var renameTarget by remember { mutableStateOf<AiWorkflowConversation?>(null) }
  var renameInput by remember { mutableStateOf("") }
  var deleteTarget by remember { mutableStateOf<AiWorkflowConversation?>(null) }

  val activeConversations by viewModel.aiWorkflowActiveConversations.collectAsStateWithLifecycle()
  val archivedConversations by viewModel.aiWorkflowArchivedConversations.collectAsStateWithLifecycle()

  val filteredActive = remember(activeConversations, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) activeConversations
    else activeConversations.filter { c ->
      c.title.lowercase().contains(q)
    }
  }

  val filteredArchived = remember(archivedConversations, searchQuery) {
    val q = searchQuery.trim().lowercase()
    if (q.isEmpty()) archivedConversations
    else archivedConversations.filter { c ->
      c.title.lowercase().contains(q)
    }
  }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        title = {
          Column {
            Text("AI Workflow History", fontWeight = FontWeight.Bold)
            val displayedList = if (showArchived) filteredArchived else filteredActive
            Text(
              text = "${displayedList.size} conversation${if (displayedList.size != 1) "s" else ""}",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.minimumInteractiveComponentSize()) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (showArchived) {
            TextButton(onClick = { showArchived = false }, modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_workflow_history_show_active")) {
              Text("Show Active")
            }
          } else {
            TextButton(onClick = { showArchived = true }, modifier = Modifier.minimumInteractiveComponentSize().testTag("ai_workflow_history_show_archived")) {
              Text("Show Archived")
            }
          }
        },
      )
    },
  ) { innerPadding ->
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(innerPadding)
          .padding(horizontal = 16.dp, vertical = 12.dp)
          .imePadding(),
    ) {
      // Search bar
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        label = { Text("Search workflow conversations") },
        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Default.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("ai_workflow_history_search"),
      )
      Spacer(Modifier.height(12.dp))

      val conversations = if (showArchived) filteredArchived else filteredActive
      val sectionTitle = if (showArchived) "Archived" else "Active"

      if (conversations.isEmpty()) {
        EmptyStateCard(
          icon = if (showArchived) Icons.Default.Archive else Icons.Default.History,
          title = if (showArchived) "No archived workflows" else "No workflow history yet",
          message =
            if (showArchived)
              "Archived workflows will appear here. Tap Archive on a conversation to hide it from the active list."
            else
              "Create AI workflows to build your history. Workflows are saved with versions automatically.",
          modifier = Modifier.fillMaxWidth(),
        )
      } else {
        Text(
          text = sectionTitle,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(bottom = 8.dp),
        )
        LazyColumn(
          modifier = Modifier.fillMaxWidth().weight(1f),
          contentPadding = PaddingValues(bottom = 24.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(conversations, key = { it.conversationId }) { conversation ->
            AiWorkflowHistoryItemRow(
              conversation = conversation,
              isArchived = showArchived,
              onClick = { onOpenConversation(conversation.conversationId) },
              onRename = {
                renameTarget = conversation
                renameInput = conversation.title
              },
              onArchive = {
                if (showArchived) {
                  viewModel.unarchiveAiWorkflowConversation(conversation.conversationId)
                } else {
                  viewModel.archiveAiWorkflowConversation(conversation.conversationId)
                }
              },
              onPin = {
                if (conversation.isPinned) {
                  viewModel.unpinAiWorkflowConversation(conversation.conversationId)
                } else {
                  viewModel.pinAiWorkflowConversation(conversation.conversationId)
                }
              },
              onDelete = { deleteTarget = conversation },
            )
          }
        }
      }
    }
  }

  // Rename dialog
  renameTarget?.let { conversation ->
    AlertDialog(
      onDismissRequest = { renameTarget = null; renameInput = "" },
      title = { Text("Rename Workflow Conversation") },
      text = {
        OutlinedTextField(
          value = renameInput,
          onValueChange = { renameInput = it },
          label = { Text("New name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.renameAiWorkflowConversation(conversation.conversationId, renameInput)
            renameTarget = null
            renameInput = ""
          },
          enabled = renameInput.isNotBlank(),
          modifier = Modifier.testTag("ai_workflow_history_rename_confirm"),
        ) { Text("Rename") }
      },
      dismissButton = {
        TextButton(onClick = { renameTarget = null; renameInput = "" }) { Text("Cancel") }
      },
    )
  }

  // Delete confirmation dialog
  deleteTarget?.let { conversation ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("Delete Workflow Conversation?") },
      text = {
        Text(
          "This will permanently delete '${conversation.title}' and all its messages and versions. This cannot be undone.",
        )
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteAiWorkflowConversation(conversation.conversationId)
            deleteTarget = null
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
          modifier = Modifier.testTag("ai_workflow_history_delete_confirm"),
        ) { Text("Delete") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
      },
    )
  }
}

/**
 * Single row item for AI Workflow History.
 */
@Composable
private fun AiWorkflowHistoryItemRow(
  conversation: AiWorkflowConversation,
  isArchived: Boolean,
  onClick: () -> Unit,
  onRename: () -> Unit,
  onArchive: () -> Unit,
  onPin: () -> Unit,
  onDelete: () -> Unit,
) {
  val isPinned = conversation.isPinned
  val displayTitle = conversation.title.ifBlank { "Untitled Workflow" }
  val subtitle = "${conversation.messageCount} msg${if (conversation.messageCount != 1) "s" else ""} • ${conversation.versionCount} ver${if (conversation.versionCount != 1) "s" else ""} • ${formatTimestamp(conversation.updatedAtEpochMs)}"

  Card(
    onClick = onClick,
    colors = CardDefaults.cardColors(
      containerColor = if (isPinned) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surface,
    ),
    shape = MaterialTheme.shapes.medium,
    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 64.dp).testTag("ai_workflow_history_item_${conversation.conversationId}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = displayTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          if (isPinned) {
            Icon(
              imageVector = Icons.Default.Pin,
              contentDescription = "Pinned",
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
          }
          if (isArchived) {
            Icon(
              imageVector = Icons.Default.Archive,
              contentDescription = "Archived",
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(14.dp),
            )
          }
        }
        Text(
          text = subtitle,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        IconButton(
          onClick = onRename,
          modifier = Modifier.testTag("ai_workflow_history_rename_${conversation.conversationId}"),
        ) {
          Icon(Icons.Default.Edit, contentDescription = "Rename", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        IconButton(
          onClick = onPin,
          modifier = Modifier.testTag("ai_workflow_history_pin_${conversation.conversationId}"),
        ) {
          Icon(
            if (isPinned) Icons.Default.Pin else Icons.Default.Pin,
            contentDescription = if (isPinned) "Unpin" else "Pin",
            tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onArchive,
          modifier = Modifier.testTag("ai_workflow_history_archive_${conversation.conversationId}"),
        ) {
          Icon(
            if (isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
            contentDescription = if (isArchived) "Unarchive" else "Archive",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(
          onClick = onDelete,
          modifier = Modifier.testTag("ai_workflow_history_delete_${conversation.conversationId}"),
        ) {
          Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.error)
        }
      }
    }
  }
}
