package com.example.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowDatabase
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.LearningRepository
import com.example.data.remote.authStateFlow
import com.example.data.remote.safeCredentialManager
import com.example.data.remote.safeFirebaseAuth
import com.example.data.remote.signOut
import com.example.domain.model.ThemePreference
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoryDetailScreen
import com.example.ui.screens.CategoryExplorerScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MilestoneDetailScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SavedScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SectionLessonScreen
import com.example.ui.theme.LWflowTheme
import com.example.ui.viewmodel.LwflowViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.flow.flowOf

private object LwflowRoutes {
  const val HOME = "home"
  const val LEARN = "learn"
  const val SEARCH = "search"
  const val SAVED = "saved"
  const val PROFILE = "profile"
  const val CATEGORY_DETAIL = "category/{categoryId}"
  const val MILESTONE_DETAIL = "milestone/{milestoneId}"
  const val SECTION_LESSON = "section/{sectionId}"
  const val QUIZ = "quiz/{sectionId}"

  fun categoryDetail(categoryId: String) = "category/$categoryId"
  fun milestoneDetail(milestoneId: String) = "milestone/$milestoneId"
  fun sectionLesson(sectionId: String) = "section/$sectionId"
  fun quiz(sectionId: String) = "quiz/$sectionId"
}

private data class TopTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

private val topTabs =
  listOf(
    TopTab(LwflowRoutes.HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    TopTab(LwflowRoutes.LEARN, "Learn", Icons.Filled.MenuBook, Icons.Outlined.MenuBook),
    TopTab(LwflowRoutes.SEARCH, "Search", Icons.Filled.Search, Icons.Outlined.Search),
    TopTab(LwflowRoutes.SAVED, "Saved", Icons.Filled.Bookmark, Icons.Outlined.BookmarkBorder),
  )

@Composable
fun LwflowAppRoot() {
  val context = LocalContext.current
  val prefs = remember(context) { UserPreferencesDataStore(context.applicationContext) }
  val themePref by
    prefs.themePreference.collectAsStateWithLifecycle(initialValue = ThemePreference.SYSTEM)
  val isDark =
    when (themePref) {
      ThemePreference.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
      ThemePreference.LIGHT -> false
      ThemePreference.DARK -> true
    }

  val auth = remember(context) { safeFirebaseAuth(context) }
  val currentUser by
    remember(auth) { auth?.authStateFlow() ?: flowOf(null) }
      .collectAsStateWithLifecycle(initialValue = auth?.currentUser)
  var offlineMode by remember { mutableStateOf(false) }

  LWflowTheme(darkTheme = isDark) {
    val user = currentUser
    when {
      user != null -> {
        key(user.uid) {
          AuthenticatedLwflowShell(user = user, auth = auth, onExitOffline = {})
        }
      }
      auth == null && offlineMode -> {
        key("local_offline") {
          AuthenticatedLwflowShell(
            user = null,
            auth = null,
            onExitOffline = { offlineMode = false },
          )
        }
      }
      else -> {
        AuthScreen(
          isFirebaseConfigured = auth != null,
          onContinueOffline = { offlineMode = true },
          onAuthSuccess = {},
        )
      }
    }
  }
}

@Composable
private fun AuthenticatedLwflowShell(
  user: FirebaseUser?,
  auth: FirebaseAuth?,
  onExitOffline: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { safeCredentialManager(context) }
  val effectiveUid = user?.uid ?: "local_offline"

  val viewModel: LwflowViewModel =
    viewModel(
      key = effectiveUid,
      factory =
        viewModelFactory {
          initializer {
            val app = checkNotNull(this[APPLICATION_KEY]) as Application
            val db = LwflowDatabase.getInstance(app)
            val dao = db.localDao()
            LwflowViewModel(
              curriculum = CurriculumRepository(),
              learningRepository = LearningRepository(app, dao),
              localDao = dao,
              preferences = UserPreferencesDataStore(app),
              connectivityObserver = ConnectivityObserver(app),
              currentUserId = effectiveUid,
              currentUser = user,
            )
          }
        },
    )

  val learningState by viewModel.learningState.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val searchResults by viewModel.searchResults.collectAsStateWithLifecycle()
  val recentSearches by viewModel.recentSearches.collectAsStateWithLifecycle()
  val themePreference by viewModel.themePreference.collectAsStateWithLifecycle()
  val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(snackbarMessage) {
    if (snackbarMessage != null) {
      snackbarHostState.showSnackbar(snackbarMessage!!)
      viewModel.dismissSnackbar()
    }
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route
  val showPrimaryChrome = currentRoute in topTabs.map { it.route }

  fun navigateTab(route: String) {
    navController.navigate(route) {
      popUpTo(navController.graph.findStartDestination().id) { saveState = true }
      launchSingleTop = true
      restoreState = true
    }
  }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    val useRail = maxWidth >= 840.dp

    Scaffold(
      snackbarHost = { SnackbarHost(snackbarHostState) },
      contentWindowInsets = if (showPrimaryChrome) WindowInsets.navigationBars else WindowInsets(0, 0, 0, 0),
      bottomBar = {
        if (showPrimaryChrome && !useRail) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            topTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = { navigateTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("nav_tab_${tab.route}"),
              )
            }
          }
        }
      },
    ) { innerPadding ->
      Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        if (showPrimaryChrome && useRail) {
          NavigationRail {
            topTabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationRailItem(
                selected = selected,
                onClick = { navigateTab(tab.route) },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = tab.label,
                  )
                },
                label = { Text(tab.label) },
                modifier = Modifier.testTag("rail_tab_${tab.route}"),
              )
            }
          }
        }

        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
          NavHost(
            navController = navController,
            startDestination = LwflowRoutes.HOME,
          ) {
            composable(LwflowRoutes.HOME) {
              HomeDashboardScreen(
                learningState = learningState,
                curriculum = viewModel.curriculum,
                fallbackDisplayName = user?.displayName ?: "Learner",
                onOpenSection = { sectionId ->
                  navController.navigate(LwflowRoutes.sectionLesson(sectionId))
                },
                onOpenCategory = { categoryId ->
                  navController.navigate(LwflowRoutes.categoryDetail(categoryId))
                },
                onOpenAllCategories = { navigateTab(LwflowRoutes.LEARN) },
                onOpenSearch = { navigateTab(LwflowRoutes.SEARCH) },
                onOpenProfile = { navController.navigate(LwflowRoutes.PROFILE) },
                onRetrySync = { viewModel.retryPendingSync() },
              )
            }

            composable(LwflowRoutes.LEARN) {
              CategoryExplorerScreen(
                learningState = learningState,
                curriculum = viewModel.curriculum,
                onOpenCategory = { categoryId ->
                  navController.navigate(LwflowRoutes.categoryDetail(categoryId))
                },
              )
            }

            composable(LwflowRoutes.SEARCH) {
              SearchScreen(
                query = searchQuery,
                results = searchResults,
                recentSearches = recentSearches,
                onQueryChange = viewModel::updateSearchQuery,
                onSaveSearch = viewModel::saveSearchHistory,
                onClearRecent = viewModel::clearSearchHistory,
                onOpenCategory = { categoryId ->
                  navController.navigate(LwflowRoutes.categoryDetail(categoryId))
                },
                onOpenMilestone = { milestoneId ->
                  navController.navigate(LwflowRoutes.milestoneDetail(milestoneId))
                },
                onOpenSection = { sectionId ->
                  navController.navigate(LwflowRoutes.sectionLesson(sectionId))
                },
              )
            }

            composable(LwflowRoutes.SAVED) {
              SavedScreen(
                learningState = learningState,
                curriculum = viewModel.curriculum,
                onOpenSection = { sectionId ->
                  navController.navigate(LwflowRoutes.sectionLesson(sectionId))
                },
                onRemoveBookmark = { sectionId -> viewModel.toggleBookmark(sectionId, true) },
                onUpdateNote = viewModel::updateNote,
                onDeleteNote = viewModel::deleteNote,
              )
            }

            composable(LwflowRoutes.PROFILE) {
              ProfileSettingsScreen(
                learningState = learningState,
                themePreference = themePreference,
                fallbackName = user?.displayName ?: "Offline Learner",
                fallbackEmail = user?.email ?: "Local offline mode (Firebase not configured)",
                onBack = { navController.popBackStack() },
                onSetThemePreference = viewModel::setThemePreference,
                onRetrySync = viewModel::retryPendingSync,
                onSignOut = {
                  if (user != null) {
                    signOut(credentialManager, scope, auth = auth)
                  } else {
                    onExitOffline()
                  }
                },
                onDeleteCloudData = viewModel::deleteAllLearningData,
              )
            }

            composable(
              route = LwflowRoutes.CATEGORY_DETAIL,
              arguments = listOf(navArgument("categoryId") { type = NavType.StringType }),
            ) { entry ->
              val categoryId = entry.arguments?.getString("categoryId").orEmpty()
              CategoryDetailScreen(
                categoryId = categoryId,
                learningState = learningState,
                curriculum = viewModel.curriculum,
                onBack = { navController.popBackStack() },
                onOpenMilestone = { milestoneId ->
                  navController.navigate(LwflowRoutes.milestoneDetail(milestoneId))
                },
                onOpenSection = { sectionId ->
                  navController.navigate(LwflowRoutes.sectionLesson(sectionId))
                },
              )
            }

            composable(
              route = LwflowRoutes.MILESTONE_DETAIL,
              arguments = listOf(navArgument("milestoneId") { type = NavType.StringType }),
            ) { entry ->
              val milestoneId = entry.arguments?.getString("milestoneId").orEmpty()
              MilestoneDetailScreen(
                milestoneId = milestoneId,
                learningState = learningState,
                curriculum = viewModel.curriculum,
                onBack = { navController.popBackStack() },
                onOpenMilestone = { nextId ->
                  navController.navigate(LwflowRoutes.milestoneDetail(nextId)) {
                    popUpTo(LwflowRoutes.MILESTONE_DETAIL) { inclusive = true }
                  }
                },
                onOpenSection = { sectionId ->
                  navController.navigate(LwflowRoutes.sectionLesson(sectionId))
                },
                onToggleBookmark = viewModel::toggleBookmark,
              )
            }

            composable(
              route = LwflowRoutes.SECTION_LESSON,
              arguments = listOf(navArgument("sectionId") { type = NavType.StringType }),
            ) { entry ->
              val sectionId = entry.arguments?.getString("sectionId").orEmpty()
              SectionLessonScreen(
                sectionId = sectionId,
                learningState = learningState,
                curriculum = viewModel.curriculum,
                onBack = { navController.popBackStack() },
                onSectionVisited = viewModel::recordSectionVisited,
                onNavigateSection = { targetId ->
                  navController.navigate(LwflowRoutes.sectionLesson(targetId)) {
                    popUpTo(LwflowRoutes.SECTION_LESSON) { inclusive = true }
                  }
                },
                onOpenQuiz = { targetId -> navController.navigate(LwflowRoutes.quiz(targetId)) },
                onSetCompleted = viewModel::setSectionCompleted,
                onToggleBookmark = viewModel::toggleBookmark,
                onAddNote = viewModel::addNote,
                onUpdateNote = viewModel::updateNote,
                onDeleteNote = viewModel::deleteNote,
                onCodeCopied = { viewModel.showMessage("Code copied to clipboard") },
              )
            }

            composable(
              route = LwflowRoutes.QUIZ,
              arguments = listOf(navArgument("sectionId") { type = NavType.StringType }),
            ) { entry ->
              val sectionId = entry.arguments?.getString("sectionId").orEmpty()
              QuizScreen(
                sectionId = sectionId,
                curriculum = viewModel.curriculum,
                onBack = { navController.popBackStack() },
                onSubmitQuiz = viewModel::submitQuiz,
              )
            }
          }
        }
      }
    }
  }
}
