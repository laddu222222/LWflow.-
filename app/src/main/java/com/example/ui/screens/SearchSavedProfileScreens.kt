package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumRepository
import com.example.domain.model.SearchHit
import com.example.domain.model.SearchHitType
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.UserNote
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.StatusChip
import com.example.ui.viewmodel.LearningSnapshot

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
  query: String,
  results: List<SearchHit>,
  recentSearches: List<String>,
  onQueryChange: (String) -> Unit,
  onSaveSearch: (String) -> Unit,
  onClearRecent: () -> Unit,
  onOpenCategory: (String) -> Unit,
  onOpenMilestone: (String) -> Unit,
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var filterType by remember { mutableStateOf<SearchHitType?>(null) }
  val suggestedTerms = listOf("Webhook", "JSON", "Triggers", "Google Sheets", "AI Agent", "Error Handling")

  val filteredResults =
    if (filterType == null) results else results.filter { it.type == filterType }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = { TopAppBar(title = { Text("Search Curriculum", style = MaterialTheme.typography.titleLarge) }) },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item {
          OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = { Text("Search 10 categories, 50 milestones, 500 sections...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
              if (query.isNotEmpty()) {
                IconButton(
                  onClick = { onQueryChange("") },
                  modifier = Modifier.testTag("clear_search_button"),
                ) {
                  Icon(Icons.Default.Clear, contentDescription = "Clear search")
                }
              }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("search_input"),
          )
        }

        if (query.isBlank()) {
          item {
            Text("Suggested Topics", style = MaterialTheme.typography.titleSmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              suggestedTerms.forEach { term ->
                AssistChip(
                  onClick = {
                    onQueryChange(term)
                    onSaveSearch(term)
                  },
                  label = { Text(term) },
                )
              }
            }
          }

          if (recentSearches.isNotEmpty()) {
            item {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text("Recent Searches", style = MaterialTheme.typography.titleSmall)
                TextButton(onClick = onClearRecent) { Text("Clear") }
              }
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                recentSearches.forEach { recent ->
                  AssistChip(
                    onClick = { onQueryChange(recent) },
                    label = { Text(recent) },
                  )
                }
              }
            }
          } else {
            item {
              EmptyStateCard(
                icon = Icons.Default.Search,
                title = "Find any automation topic",
                message = "Search by category ID (C07), milestone (M12), section title, or workflow concept.",
              )
            }
          }
        } else {
          item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              FilterChip(
                selected = filterType == null,
                onClick = { filterType = null },
                label = { Text("All (${results.size})") },
              )
              FilterChip(
                selected = filterType == SearchHitType.CATEGORY,
                onClick = { filterType = SearchHitType.CATEGORY },
                label = { Text("Categories") },
              )
              FilterChip(
                selected = filterType == SearchHitType.MILESTONE,
                onClick = { filterType = SearchHitType.MILESTONE },
                label = { Text("Milestones") },
              )
              FilterChip(
                selected = filterType == SearchHitType.SECTION,
                onClick = { filterType = SearchHitType.SECTION },
                label = { Text("Sections") },
              )
            }
          }

          if (filteredResults.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.Search,
                title = "No matches found",
                message = "Try searching for broader keywords such as Trigger, JSON, Slack, HTTP, or Agent.",
                actionLabel = "Clear Search",
                onAction = { onQueryChange("") },
              )
            }
          } else {
            items(filteredResults, key = { "${it.type}_${it.id}" }) { hit ->
              Card(
                onClick = {
                  onSaveSearch(query)
                  when (hit.type) {
                    SearchHitType.CATEGORY -> onOpenCategory(hit.categoryId)
                    SearchHitType.MILESTONE -> hit.milestoneId?.let(onOpenMilestone)
                    SearchHitType.SECTION -> hit.sectionId?.let(onOpenSection)
                  }
                },
                modifier = Modifier.fillMaxWidth().testTag("search_hit_${hit.id}"),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(14.dp)) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    StatusChip(label = hit.type.name.lowercase().replaceFirstChar { it.uppercase() })
                    Text(
                      text = hit.subtitle,
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(Modifier.height(6.dp))
                  Text(hit.title, style = MaterialTheme.typography.titleSmall)
                  Spacer(Modifier.height(2.dp))
                  Text(
                    hit.snippet,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}

private enum class SavedTab(val label: String) {
  BOOKMARKS("Bookmarks"),
  NOTES("Notes"),
  HISTORY("History"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SavedScreen(
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  onOpenSection: (String) -> Unit,
  onRemoveBookmark: (String) -> Unit,
  onUpdateNote: (String, String, () -> Unit) -> Unit,
  onDeleteNote: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeTab by remember { mutableStateOf(SavedTab.BOOKMARKS) }
  var editingNote by remember { mutableStateOf<UserNote?>(null) }
  var editedText by remember { mutableStateOf("") }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = { TopAppBar(title = { Text("Saved & History", style = MaterialTheme.typography.titleLarge) }) },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when (learningState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(learningState.message) }
        is UiState.Success -> {
          val data = learningState.data
          LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SavedTab.entries.forEachIndexed { index, tab ->
                  SegmentedButton(
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    shape = SegmentedButtonDefaults.itemShape(index, SavedTab.entries.size),
                    modifier = Modifier.testTag("saved_tab_${tab.name.lowercase()}"),
                  ) {
                    Text(tab.label)
                  }
                }
              }
            }

            when (activeTab) {
              SavedTab.BOOKMARKS -> {
                if (data.bookmarks.isEmpty()) {
                  item {
                    EmptyStateCard(
                      icon = Icons.Default.Bookmark,
                      title = "No bookmarks yet",
                      message = "Tap the bookmark icon in any section or lesson to save it for fast review.",
                    )
                  }
                } else {
                  items(data.bookmarks, key = { it.sectionId }) { bm ->
                    Card(
                      onClick = { onOpenSection(bm.sectionId) },
                      modifier = Modifier.fillMaxWidth(),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = "${bm.categoryId} · ${bm.milestoneId} · ${bm.sectionId}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                          )
                          Spacer(Modifier.height(4.dp))
                          Text(bm.sectionTitle, style = MaterialTheme.typography.titleSmall)
                        }
                        IconButton(onClick = { onRemoveBookmark(bm.sectionId) }) {
                          Icon(Icons.Default.Delete, contentDescription = "Remove bookmark")
                        }
                      }
                    }
                  }
                }
              }

              SavedTab.NOTES -> {
                if (data.notes.isEmpty()) {
                  item {
                    EmptyStateCard(
                      icon = Icons.Default.EditNote,
                      title = "No private notes yet",
                      message = "Open the Notes sheet inside any lesson to capture personal reminders and patterns.",
                    )
                  }
                } else {
                  items(data.notes, key = { it.id }) { note ->
                    Card(
                      onClick = { onOpenSection(note.sectionId) },
                      modifier = Modifier.fillMaxWidth(),
                      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Text(
                            text = "${note.sectionId} · ${note.sectionTitle}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f),
                          )
                          Row {
                            IconButton(onClick = {
                              editingNote = note
                              editedText = note.content
                            }) {
                              Icon(Icons.Default.Edit, contentDescription = "Edit note")
                            }
                            IconButton(onClick = { onDeleteNote(note.id) }) {
                              Icon(Icons.Default.Delete, contentDescription = "Delete note")
                            }
                          }
                        }
                        Text(note.content, style = MaterialTheme.typography.bodyMedium)
                      }
                    }
                  }
                }
              }

              SavedTab.HISTORY -> {
                val historyItems =
                  data.progressBySectionId.values.sortedByDescending { it.lastVisitedAt?.seconds ?: 0L }
                if (historyItems.isEmpty() && data.quizAttempts.isEmpty()) {
                  item {
                    EmptyStateCard(
                      icon = Icons.Default.History,
                      title = "No learning history yet",
                      message = "Visited lessons, completed sections, and quiz scores appear here automatically.",
                    )
                  }
                } else {
                  items(historyItems, key = { it.sectionId }) { item ->
                    val sec = curriculum.getSection(item.sectionId)
                    if (sec != null) {
                      Card(
                        onClick = { onOpenSection(sec.id) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                      ) {
                        Row(
                          modifier = Modifier.padding(14.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint =
                              if (item.completed) MaterialTheme.colorScheme.secondary
                              else MaterialTheme.colorScheme.onSurfaceVariant,
                          )
                          Spacer(Modifier.width(12.dp))
                          Column(modifier = Modifier.weight(1f)) {
                            Text(sec.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                              text = "${sec.id} · ${if (item.completed) "Completed" else "Visited"}",
                              style = MaterialTheme.typography.bodySmall,
                              color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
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
  }

  if (editingNote != null) {
    val target = editingNote!!
    AlertDialog(
      onDismissRequest = { editingNote = null },
      title = { Text("Edit Note") },
      text = {
        OutlinedTextField(
          value = editedText,
          onValueChange = { editedText = it },
          minLines = 3,
          maxLines = 6,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateNote(target.id, editedText) { editingNote = null }
          },
          enabled = editedText.isNotBlank(),
        ) { Text("Save") }
      },
      dismissButton = {
        TextButton(onClick = { editingNote = null }) { Text("Cancel") }
      },
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSettingsScreen(
  learningState: UiState<LearningSnapshot>,
  themePreference: ThemePreference,
  fallbackName: String,
  fallbackEmail: String?,
  onBack: () -> Unit,
  onSetThemePreference: (ThemePreference) -> Unit,
  onRetrySync: () -> Unit,
  onSignOut: () -> Unit,
  onDeleteCloudData: ((Boolean) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showHelpDialog by remember { mutableStateOf(false) }
  var showDeleteDialog by remember { mutableStateOf(false) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text("Profile & Settings", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    val snapshot = (learningState as? UiState.Success)?.data
    val displayName = snapshot?.profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackName
    val email = snapshot?.profile?.email ?: fallbackEmail

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 720.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(displayName, style = MaterialTheme.typography.headlineSmall)
              if (!email.isNullOrBlank()) {
                Text(
                  email,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.height(10.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusChip(label = "Role: ${snapshot?.profile?.role ?: "learner"}")
                StatusChip(
                  label = "${snapshot?.overallProgress?.completedSections ?: 0}/500 Completed",
                  isSuccess = true,
                )
              }
            }
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text("Appearance", style = MaterialTheme.typography.titleMedium)
              Spacer(Modifier.height(10.dp))
              SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                ThemePreference.entries.forEachIndexed { idx, pref ->
                  SegmentedButton(
                    selected = themePreference == pref,
                    onClick = { onSetThemePreference(pref) },
                    shape = SegmentedButtonDefaults.itemShape(idx, ThemePreference.entries.size),
                    modifier = Modifier.testTag("theme_${pref.name.lowercase()}"),
                  ) {
                    Text(pref.name.lowercase().replaceFirstChar { it.uppercase() })
                  }
                }
              }
            }
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          ) {
            Column(
              modifier = Modifier.padding(18.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Text("Sync & Support", style = MaterialTheme.typography.titleMedium)
              Text(
                text =
                  if (snapshot?.pendingSyncCount ?: 0 > 0)
                    "${snapshot?.pendingSyncCount} offline update(s) queued."
                  else "Cloud progress is synced with your Google account.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                  onClick = onRetrySync,
                  modifier = Modifier.testTag("manual_sync_button"),
                ) {
                  Icon(Icons.Default.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("Sync Now")
                }
                OutlinedButton(
                  onClick = { showHelpDialog = true },
                  modifier = Modifier.testTag("help_info_button"),
                ) {
                  Icon(Icons.Default.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("About LWflow")
                }
              }
            }
          }
        }

        item {
          Button(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Sign Out")
          }
        }

        item {
          OutlinedButton(
            onClick = { showDeleteDialog = true },
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_data_button"),
          ) {
            Icon(Icons.Default.DeleteForever, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Delete Cloud Learning Data")
          }
        }
      }
    }
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text("About LWflow") },
      text = {
        Text(
          "LWflow is an independent workflow-automation learning platform with 10 categories, 50 milestones, and 500 sections. Sections marked 'Outline • Review Pending' provide structured syllabus outlines while full editorial lessons are finalized."
        )
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) { Text("Close") }
      },
    )
  }

  if (showDeleteDialog) {
    AlertDialog(
      onDismissRequest = { showDeleteDialog = false },
      title = { Text("Delete Cloud Learning Data?") },
      text = {
        Text(
          "This permanently deletes your completed sections, bookmarks, private notes, and quiz history from Firestore and signs you out."
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showDeleteDialog = false
            onDeleteCloudData { ok ->
              if (ok) onSignOut()
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
        ) {
          Text("Delete & Sign Out")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
      },
    )
  }
}
