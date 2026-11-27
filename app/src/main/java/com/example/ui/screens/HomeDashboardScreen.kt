package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumRepository
import com.example.domain.model.UiState
import com.example.ui.components.CategoryCard
import com.example.ui.components.ContinueLearningHeroCard
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.LwflowBrandMark
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.OverallProgressCard
import com.example.ui.viewmodel.LearningSnapshot

@Composable
fun HomeDashboardScreen(
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  fallbackDisplayName: String,
  onOpenSection: (String) -> Unit,
  onOpenCategory: (String) -> Unit,
  onOpenAllCategories: () -> Unit,
  onOpenSearch: () -> Unit,
  onOpenProfile: () -> Unit,
  onRetrySync: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    when (learningState) {
      UiState.Loading -> {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          CircularProgressIndicator()
        }
      }
      is UiState.Error -> {
        Column(modifier = Modifier.widthIn(max = 720.dp).padding(20.dp)) {
          ErrorStateCard(message = learningState.message)
        }
      }
      is UiState.Success -> {
        val data = learningState.data
        val displayName =
          data.profile?.displayName?.takeIf { it.isNotBlank() } ?: fallbackDisplayName
        val recommended = data.recommendedSection
        val milestoneTitle = curriculum.getMilestone(recommended.milestoneId)?.title.orEmpty()
        val hasStarted =
          data.profile?.lastOpenedSectionId != null || data.completedSectionIds.isNotEmpty()

        LazyColumn(
          modifier = Modifier.widthIn(max = 920.dp).fillMaxSize(),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
          verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                LwflowBrandMark(size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column {
                  Text(
                    text = "Welcome back, $displayName",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                  )
                  Text(
                    text = "LWflow · Learn · Build · Automate",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }
              Row {
                IconButton(
                  onClick = onOpenSearch,
                  modifier = Modifier.testTag("dashboard_search_button"),
                ) {
                  Icon(Icons.Default.Search, contentDescription = "Search curriculum")
                }
                IconButton(
                  onClick = onOpenProfile,
                  modifier = Modifier.testTag("dashboard_profile_button"),
                ) {
                  Icon(Icons.Default.AccountCircle, contentDescription = "Profile and settings")
                }
              }
            }
          }

          if (!data.isOnline || data.pendingSyncCount > 0) {
            item {
              OfflineStatusBanner(
                isOnline = data.isOnline,
                pendingSyncCount = data.pendingSyncCount,
                onRetrySync = onRetrySync,
              )
            }
          }

          item {
            ContinueLearningHeroCard(
              section = recommended,
              milestoneTitle = milestoneTitle,
              hasStarted = hasStarted,
              onResumeClick = { onOpenSection(recommended.id) },
            )
          }

          item {
            OverallProgressCard(progress = data.overallProgress)
          }

          item {
            val activeCat = curriculum.getCategory(recommended.categoryId)
            val activeMs = curriculum.getMilestone(recommended.milestoneId)
            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "Current Focus",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  Spacer(Modifier.height(2.dp))
                  Text(
                    text = "${activeCat?.id ?: ""} · ${activeCat?.title ?: ""}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  Text(
                    text = "${activeMs?.id ?: ""} · ${activeMs?.title ?: ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                TextButton(
                  onClick = { onOpenCategory(recommended.categoryId) },
                  modifier = Modifier.testTag("open_current_category_button"),
                ) {
                  Text("View Path")
                }
              }
            }
          }

          item {
            Text(
              text = "Recent Activity",
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
          }

          if (data.recentActivity.isEmpty()) {
            item {
              EmptyStateCard(
                icon = Icons.Default.History,
                title = "No lessons visited yet",
                message = "Open Lesson 1 above to start tracking your progress across all 500 automation sections.",
                actionLabel = "Start C01-M01-S01",
                onAction = { onOpenSection("C01-M01-S01") },
              )
            }
          } else {
            item {
              LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(data.recentActivity, key = { it.sectionId }) { item ->
                  val sec = curriculum.getSection(item.sectionId)
                  if (sec != null) {
                    Card(
                      onClick = { onOpenSection(sec.id) },
                      modifier = Modifier.width(220.dp).testTag("recent_activity_${sec.id}"),
                      colors =
                        CardDefaults.cardColors(
                          containerColor = MaterialTheme.colorScheme.surface
                        ),
                      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                      Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                          modifier = Modifier.fillMaxWidth(),
                          horizontalArrangement = Arrangement.SpaceBetween,
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small,
                          ) {
                            Text(
                              text = sec.id,
                              style = MaterialTheme.typography.labelSmall,
                              color = MaterialTheme.colorScheme.onPrimaryContainer,
                              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                          }
                          if (item.completed) {
                            Icon(
                              Icons.Default.CheckCircle,
                              contentDescription = "Completed",
                              tint = MaterialTheme.colorScheme.secondary,
                              modifier = Modifier.size(16.dp),
                            )
                          }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                          text = sec.title,
                          style = MaterialTheme.typography.titleSmall,
                          color = MaterialTheme.colorScheme.onSurface,
                          maxLines = 2,
                        )
                      }
                    }
                  }
                }
              }
            }
          }

          item {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Curriculum Categories",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
              )
              TextButton(
                onClick = onOpenAllCategories,
                modifier = Modifier.testTag("see_all_categories_button"),
              ) {
                Text("Explore All 10")
              }
            }
          }

          items(curriculum.categories.take(4), key = { it.id }) { category ->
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
