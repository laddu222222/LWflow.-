package com.example.ui.library.showcase

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.PillTone
import com.example.ui.library.anatomy.LwflowSlotRow
import com.example.ui.library.designsystem.LwflowSpacing
import com.example.ui.library.display.LwflowBadge
import com.example.ui.library.icons.LwflowIcon
import com.example.ui.library.icons.LwflowIconSize
import com.example.ui.library.icons.LwflowIcons
import com.example.ui.library.inputs.LwflowSearchInput
import com.example.ui.library.layout.LwflowCard
import com.example.ui.library.layout.LwflowContainer
import com.example.ui.library.navigation.LwflowTopBar
import com.example.ui.library.registry.UiCategoryId
import com.example.ui.library.registry.UiImplementationStatus
import com.example.ui.library.registry.UiLibraryRegistry
import com.example.ui.library.states.LwflowComponentState
import com.example.ui.library.variants.LwflowSize
import com.example.ui.library.variants.LwflowVariant
import kotlinx.coroutines.launch

/**
 * Developer-only Interactive UI Component Showcase organized into all 23 LWflow-UI-Library categories.
 * Opened from Left Navigation Drawer -> Developer & Analytics (never exposed as a primary user tab).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UiComponentShowcaseScreen(
  onBack: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBack)

  var selectedCategory by remember { mutableStateOf(UiCategoryId.C01_LAYOUT) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedVariant by remember { mutableStateOf(LwflowVariant.GLASS) }
  var selectedSize by remember { mutableStateOf(LwflowSize.MD) }
  var selectedState by remember { mutableStateOf(LwflowComponentState.DEFAULT) }

  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  val notify: (String) -> Unit = { msg ->
    scope.launch {
      snackbarHostState.currentSnackbarData?.dismiss()
      snackbarHostState.showSnackbar(msg)
    }
  }

  val matchingDocs =
    remember(selectedCategory, searchQuery) {
      if (searchQuery.isNotBlank()) UiLibraryRegistry.search(searchQuery)
      else UiLibraryRegistry.componentsForCategory(selectedCategory)
    }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      LwflowTopBar(
        title = "LWflow UI Library (23 Categories)",
        subtitle = "Developer Component Showcase & Live State Tester",
        onBack = onBack,
      )
    },
  ) { innerPadding ->
    LwflowContainer(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      padding = PaddingValues(0.dp),
    ) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(LwflowSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(LwflowSpacing.md),
      ) {
        item {
          LwflowSearchInput(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search across 23 categories & components...",
            modifier = Modifier.testTag("ui_showcase_search_input"),
          )
        }

        // 23-Category selector strip
        item {
          Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(LwflowSpacing.sm),
          ) {
            UiCategoryId.entries.forEach { cat ->
              FilterChip(
                selected = cat == selectedCategory && searchQuery.isBlank(),
                onClick = {
                  searchQuery = ""
                  selectedCategory = cat
                },
                leadingIcon = {
                  LwflowIcon(
                    icon = LwflowIcons.resolve(cat.lucideIconName),
                    contentDescription = null,
                    size = LwflowIconSize.SM,
                  )
                },
                label = { Text(cat.displayName) },
                modifier = Modifier.testTag("showcase_cat_${cat.folderName}"),
              )
            }
          }
        }

        // Interactive Variant / Size / State Configurator
        item {
          LwflowCard(variant = LwflowVariant.FROSTED_GLASS) {
            Text("Interactive Property & State Configurator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text("Variant", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              listOf(LwflowVariant.PRIMARY, LwflowVariant.SECONDARY, LwflowVariant.OUTLINE, LwflowVariant.GLASS, LwflowVariant.DESTRUCTIVE, LwflowVariant.SOFT).forEach { v ->
                FilterChip(selected = selectedVariant == v, onClick = { selectedVariant = v }, label = { Text(v.label) })
              }
            }
            Text("Size & Component State", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
              listOf(LwflowSize.SM, LwflowSize.MD, LwflowSize.LG).forEach { sz ->
                FilterChip(selected = selectedSize == sz, onClick = { selectedSize = sz }, label = { Text("Size ${sz.label}") })
              }
              listOf(
                LwflowComponentState.DEFAULT,
                LwflowComponentState.SELECTED,
                LwflowComponentState.LOADING,
                LwflowComponentState.ERROR,
                LwflowComponentState.DISABLED,
              ).forEach { st ->
                FilterChip(selected = selectedState == st, onClick = { selectedState = st }, label = { Text(st.label) })
              }
            }
          }
        }

        // Live Interactive Component Demos for selected category (when not filtering text)
        if (searchQuery.isBlank()) {
          item {
            LwflowCard(
              variant = LwflowVariant.GLASS,
              header = {
                LwflowSlotRow(
                  leading = {
                    LwflowIcon(
                      icon = LwflowIcons.resolve(selectedCategory.lucideIconName),
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.primary,
                    )
                  },
                  trailing = { LwflowBadge("Live Interactive", PillTone.SUCCESS) },
                ) {
                  Text(selectedCategory.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                  Text("Folder: LWflow-UI-Library/${selectedCategory.folderName}/", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
              },
            ) {
              if (selectedCategory.ordinal <= UiCategoryId.C12_CHARTS_VISUALIZATION.ordinal) {
                UiShowcaseDemosPart1(
                  category = selectedCategory,
                  selectedVariant = selectedVariant,
                  selectedSize = selectedSize,
                  selectedState = selectedState,
                  onStatusToast = notify,
                )
              } else {
                UiShowcaseDemosPart2(
                  category = selectedCategory,
                  selectedVariant = selectedVariant,
                  selectedSize = selectedSize,
                  selectedState = selectedState,
                  onStatusToast = notify,
                )
              }
            }
          }
        }

        // Registry Specification Cards
        items(matchingDocs, key = { it.id }) { doc ->
          LwflowCard(
            variant = LwflowVariant.OUTLINE,
            onClick = {
              searchQuery = ""
              selectedCategory = doc.category
            },
          ) {
            LwflowSlotRow(
              leading = {
                LwflowIcon(
                  icon = LwflowIcons.resolve(doc.iconName),
                  contentDescription = doc.name,
                  tint = MaterialTheme.colorScheme.primary,
                )
              },
              trailing = {
                LwflowBadge(
                  text = doc.status.label,
                  tone =
                    when (doc.status) {
                      UiImplementationStatus.COMPLETE -> PillTone.SUCCESS
                      UiImplementationStatus.REUSED_AND_WRAPPED -> PillTone.PRIMARY
                      UiImplementationStatus.PLATFORM_ADAPTED -> PillTone.WARNING
                    },
                )
              },
            ) {
              Text(doc.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              Text(doc.purpose, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            }
            Text(doc.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Props: ${doc.propsSummary}", style = MaterialTheme.typography.labelSmall)
            Text("Defaults: ${doc.defaultsSummary}", style = MaterialTheme.typography.labelSmall)
            Text("A11y: ${doc.accessibilityNotes}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
          }
        }
      }
    }
  }
}
