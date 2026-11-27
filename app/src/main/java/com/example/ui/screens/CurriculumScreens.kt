package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumRepository
import com.example.domain.model.UiState
import com.example.ui.components.CategoryCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.MilestoneCard
import com.example.ui.components.SectionListItem
import com.example.ui.viewmodel.LearningSnapshot

private enum class CategoryFilter(val label: String) {
  ALL("All (10)"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryExplorerScreen(
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  onOpenCategory: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedFilter by remember { mutableStateOf(CategoryFilter.ALL) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Learning Path", style = MaterialTheme.typography.titleLarge)
            Text(
              "10 Categories · 50 Milestones · 500 Sections",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      )
    },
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
          val filteredCategories =
            curriculum.categories.filter { cat ->
              val summary = data.categoryProgress[cat.id]
              val completed = summary?.completedSections ?: 0
              val total = summary?.totalSections ?: 50
              when (selectedFilter) {
                CategoryFilter.ALL -> true
                CategoryFilter.IN_PROGRESS -> completed in 1 until total
                CategoryFilter.COMPLETED -> total > 0 && completed >= total
              }
            }

          BoxWithConstraints(modifier = Modifier.widthIn(max = 960.dp).fillMaxSize()) {
            val twoColumn = maxWidth >= 680.dp
            LazyColumn(
              modifier = Modifier.fillMaxSize(),
              contentPadding = PaddingValues(16.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                  CategoryFilter.entries.forEach { filter ->
                    FilterChip(
                      selected = selectedFilter == filter,
                      onClick = { selectedFilter = filter },
                      label = { Text(filter.label) },
                      modifier = Modifier.testTag("category_filter_${filter.name.lowercase()}"),
                    )
                  }
                }
              }

              if (filteredCategories.isEmpty()) {
                item {
                  Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                  ) {
                    Text(
                      text = "No categories match the '${selectedFilter.label}' filter yet.",
                      style = MaterialTheme.typography.bodyMedium,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                      modifier = Modifier.padding(20.dp),
                    )
                  }
                }
              } else if (twoColumn) {
                val rows = filteredCategories.chunked(2)
                items(rows) { pair ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                  ) {
                    pair.forEach { category ->
                      CategoryCard(
                        category = category,
                        progress = data.categoryProgress[category.id],
                        onClick = { onOpenCategory(category.id) },
                        modifier = Modifier.weight(1f),
                      )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                  }
                }
              } else {
                items(filteredCategories, key = { it.id }) { category ->
                  CategoryCard(
                    category = category,
                    progress = data.categoryProgress[category.id],
                    onClick = { onOpenCategory(category.id) },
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryDetailScreen(
  categoryId: String,
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  onBack: () -> Unit,
  onOpenMilestone: (String) -> Unit,
  onOpenSection: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val category = curriculum.getCategory(categoryId)
  val milestones = curriculum.getMilestonesForCategory(categoryId)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = { Text(category?.id ?: "Category", style = MaterialTheme.typography.titleLarge) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("category_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    if (category == null) {
      Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        ErrorStateCard("Category $categoryId was not found.")
      }
      return@Scaffold
    }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when (learningState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(learningState.message) }
        is UiState.Success -> {
          val data = learningState.data
          val summary = data.categoryProgress[categoryId]
          val catSections = curriculum.sections.filter { it.categoryId == categoryId }
          val nextInCategory =
            catSections.firstOrNull { it.id !in data.completedSectionIds } ?: catSections.firstOrNull()

          LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(18.dp)) {
                  Text(
                    text = category.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(Modifier.height(6.dp))
                  Text(
                    text = category.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(14.dp))
                  LinearProgressIndicator(
                    progress = { summary?.fraction ?: 0f },
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(androidx.compose.foundation.shape.CircleShape),
                  )
                  Spacer(Modifier.height(8.dp))
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Text(
                      text = "${summary?.completedSections ?: 0} / ${summary?.totalSections ?: 50} sections · ${summary?.completedMilestones ?: 0}/${summary?.totalMilestones ?: 5} milestones",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (nextInCategory != null) {
                      Button(
                        onClick = { onOpenSection(nextInCategory.id) },
                        modifier = Modifier.testTag("category_continue_button"),
                      ) {
                        Text("Continue")
                      }
                    }
                  }
                }
              }
            }

            item {
              Text(
                text = "Milestones (${milestones.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }

            items(milestones, key = { it.id }) { milestone ->
              MilestoneCard(
                milestone = milestone,
                progress = data.milestoneProgress[milestone.id],
                onClick = { onOpenMilestone(milestone.id) },
              )
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MilestoneDetailScreen(
  milestoneId: String,
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  onBack: () -> Unit,
  onOpenMilestone: (String) -> Unit,
  onOpenSection: (String) -> Unit,
  onToggleBookmark: (String, Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  val milestone = curriculum.getMilestone(milestoneId)
  val category = milestone?.let { curriculum.getCategory(it.categoryId) }
  val sections = curriculum.getSectionsForMilestone(milestoneId)
  val (prevMs, nextMs) = curriculum.getAdjacentMilestones(milestoneId)

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(milestone?.id ?: "Milestone", style = MaterialTheme.typography.titleLarge)
            if (category != null) {
              Text(
                "${category.id} · ${category.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("milestone_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
      )
    },
  ) { innerPadding ->
    if (milestone == null) {
      Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        ErrorStateCard("Milestone $milestoneId was not found.")
      }
      return@Scaffold
    }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      when (learningState) {
        UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        is UiState.Error -> Box(Modifier.padding(16.dp)) { ErrorStateCard(learningState.message) }
        is UiState.Success -> {
          val data = learningState.data
          val progress = data.milestoneProgress[milestoneId]

          LazyColumn(
            modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            item {
              Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
              ) {
                Column(modifier = Modifier.padding(18.dp)) {
                  Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Spacer(Modifier.height(6.dp))
                  Text(
                    text = milestone.summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  Spacer(Modifier.height(10.dp))
                  Text(
                    text = "Learning Objectives",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.height(4.dp))
                  milestone.objectives.forEach { obj ->
                    Text(
                      text = "• $obj",
                      style = MaterialTheme.typography.bodySmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  Spacer(Modifier.height(12.dp))
                  LinearProgressIndicator(
                    progress = { progress?.fraction ?: 0f },
                    modifier = Modifier.fillMaxWidth().height(7.dp).clip(androidx.compose.foundation.shape.CircleShape),
                  )
                  Spacer(Modifier.height(6.dp))
                  Text(
                    text = "${progress?.completedSections ?: 0}/${progress?.totalSections ?: 10} sections completed (${progress?.percent ?: 0}%) · Est. ${milestone.estimatedMinutes} min",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
            }

            item {
              Text(
                text = "Sections (10)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
            }

            items(sections, key = { it.id }) { section ->
              val isDone = section.id in data.completedSectionIds
              val isBookmarked = section.id in data.bookmarkedSectionIds
              SectionListItem(
                section = section,
                isCompleted = isDone,
                isBookmarked = isBookmarked,
                onClick = { onOpenSection(section.id) },
                onToggleBookmark = { onToggleBookmark(section.id, isBookmarked) },
              )
            }

            item {
              Spacer(Modifier.height(6.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                if (prevMs != null) {
                  OutlinedButton(
                    onClick = { onOpenMilestone(prevMs.id) },
                    modifier = Modifier.testTag("prev_milestone_button"),
                  ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(prevMs.id)
                  }
                } else {
                  Spacer(Modifier.width(1.dp))
                }
                if (nextMs != null) {
                  Button(
                    onClick = { onOpenMilestone(nextMs.id) },
                    modifier = Modifier.testTag("next_milestone_button"),
                  ) {
                    Text("Next: ${nextMs.id}")
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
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
