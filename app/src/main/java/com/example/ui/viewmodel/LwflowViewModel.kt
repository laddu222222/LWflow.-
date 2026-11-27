package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.curriculum.CurriculumRepository
import com.example.data.local.ConnectivityObserver
import com.example.data.local.LwflowLocalDao
import com.example.data.local.RecentSearchEntity
import com.example.data.local.UserPreferencesDataStore
import com.example.data.remote.LearningRepository
import com.example.data.remote.ProgressCalculator
import com.example.domain.model.Bookmark
import com.example.domain.model.Category
import com.example.domain.model.CategoryProgressSummary
import com.example.domain.model.Milestone
import com.example.domain.model.MilestoneProgressSummary
import com.example.domain.model.OverallProgressSummary
import com.example.domain.model.QuizAttempt
import com.example.domain.model.QuizAttemptResult
import com.example.domain.model.SearchHit
import com.example.domain.model.Section
import com.example.domain.model.SectionProgress
import com.example.domain.model.ThemePreference
import com.example.domain.model.UiState
import com.example.domain.model.UserNote
import com.example.domain.model.UserProfile
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LearningSnapshot(
  val profile: UserProfile?,
  val completedSectionIds: Set<String>,
  val progressBySectionId: Map<String, SectionProgress>,
  val overallProgress: OverallProgressSummary,
  val categoryProgress: Map<String, CategoryProgressSummary>,
  val milestoneProgress: Map<String, MilestoneProgressSummary>,
  val bookmarks: List<Bookmark>,
  val bookmarkedSectionIds: Set<String>,
  val notes: List<UserNote>,
  val quizAttempts: List<QuizAttempt>,
  val recommendedSection: Section,
  val recentActivity: List<SectionProgress>,
  val pendingSyncCount: Int,
  val isOnline: Boolean,
)

private data class CoreStreams(
  val profile: UserProfile?,
  val progress: List<SectionProgress>,
  val bookmarks: List<Bookmark>,
  val notes: List<UserNote>,
  val attempts: List<QuizAttempt>,
)

class LwflowViewModel(
  val curriculum: CurriculumRepository,
  private val learningRepository: LearningRepository,
  private val localDao: LwflowLocalDao,
  private val preferences: UserPreferencesDataStore,
  connectivityObserver: ConnectivityObserver,
  private val currentUserId: String,
  private val currentUser: FirebaseUser?,
) : ViewModel() {

  private val _snackbarMessage = MutableStateFlow<String?>(null)
  val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  val searchResults: StateFlow<List<SearchHit>> =
    _searchQuery
      .map { q -> curriculum.search(q) }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val recentSearches: StateFlow<List<String>> =
    localDao
      .observeRecentSearches()
      .map { list -> list.map { it.query } }
      .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

  val themePreference: StateFlow<ThemePreference> =
    preferences.themePreference.stateIn(
      viewModelScope,
      SharingStarted.WhileSubscribed(5000L),
      ThemePreference.SYSTEM,
    )

  private val coreStreams: Flow<CoreStreams> =
    combine(
      learningRepository.observeUserProfile(currentUserId),
      learningRepository.observeSectionProgress(currentUserId),
      learningRepository.observeBookmarks(currentUserId),
      learningRepository.observeNotes(currentUserId),
      learningRepository.observeQuizAttempts(currentUserId),
    ) { profile, progress, bookmarks, notes, attempts ->
      CoreStreams(profile, progress, bookmarks, notes, attempts)
    }

  val learningState: StateFlow<UiState<LearningSnapshot>> =
    combine(
        coreStreams,
        learningRepository.observePendingSyncCount(currentUserId),
        connectivityObserver.isOnline,
      ) { core, pendingCount, online ->
        val completedIds = ProgressCalculator.completedSectionIds(core.progress)
        val progressBySection = core.progress.associateBy { it.sectionId }
        val overall =
          ProgressCalculator.computeOverallProgress(
            categories = curriculum.categories,
            milestones = curriculum.milestones,
            sections = curriculum.sections,
            completedIds = completedIds,
          )
        val catProgress =
          curriculum.categories.associate { cat ->
            cat.id to
              ProgressCalculator.computeCategoryProgress(
                categoryId = cat.id,
                milestones = curriculum.milestones,
                sections = curriculum.sections,
                completedIds = completedIds,
              )
          }
        val msProgress =
          curriculum.milestones.associate { ms ->
            ms.id to
              ProgressCalculator.computeMilestoneProgress(
                milestoneId = ms.id,
                sections = curriculum.sections,
                completedIds = completedIds,
              )
          }
        val recommended =
          curriculum.recommendedNextSection(
            completedIds = completedIds,
            lastOpenedId = core.profile?.lastOpenedSectionId,
          )
        val recentActivity =
          core.progress
            .sortedByDescending { it.lastVisitedAt?.seconds ?: 0L }
            .take(8)

        UiState.Success(
          LearningSnapshot(
            profile = core.profile,
            completedSectionIds = completedIds,
            progressBySectionId = progressBySection,
            overallProgress = overall,
            categoryProgress = catProgress,
            milestoneProgress = msProgress,
            bookmarks = core.bookmarks,
            bookmarkedSectionIds = core.bookmarks.map { it.sectionId }.toSet(),
            notes = core.notes,
            quizAttempts = core.attempts,
            recommendedSection = recommended,
            recentActivity = recentActivity,
            pendingSyncCount = pendingCount,
            isOnline = online,
          )
        ) as UiState<LearningSnapshot>
      }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        emit(UiState.Error(rootError.message ?: "Unable to load your learning progress."))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UiState.Loading,
      )

  init {
    if (currentUser != null) {
      viewModelScope.launch {
        learningRepository.ensureUserProfile(currentUser)
      }
    }
    viewModelScope.launch {
      connectivityObserver.isOnline
        .distinctUntilChanged()
        .collect { online ->
          if (online) {
            learningRepository.flushPendingSync(currentUserId)
          }
        }
    }
  }

  fun dismissSnackbar() {
    _snackbarMessage.value = null
  }

  fun showMessage(message: String) {
    _snackbarMessage.value = message
  }

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }

  fun saveSearchHistory(query: String) {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) return
    viewModelScope.launch {
      localDao.upsertRecentSearch(
        RecentSearchEntity(query = trimmed, searchedAtEpochMs = System.currentTimeMillis())
      )
    }
  }

  fun clearSearchHistory() {
    viewModelScope.launch { localDao.clearRecentSearches() }
  }

  fun recordSectionVisited(sectionId: String) {
    val section = curriculum.getSection(sectionId) ?: return
    viewModelScope.launch {
      learningRepository.recordSectionVisited(currentUserId, section)
    }
  }

  fun setSectionCompleted(sectionId: String, completed: Boolean) {
    val section = curriculum.getSection(sectionId) ?: return
    viewModelScope.launch {
      val result = learningRepository.setSectionCompleted(currentUserId, section, completed)
      _snackbarMessage.value =
        if (result.isSuccess) {
          if (completed) "Completed ${section.id}: ${section.title}" else "Marked ${section.id} as incomplete"
        } else {
          "Saved offline. Will sync when reconnected."
        }
    }
  }

  fun toggleBookmark(sectionId: String, currentlyBookmarked: Boolean) {
    val section = curriculum.getSection(sectionId) ?: return
    viewModelScope.launch {
      val result = learningRepository.toggleBookmark(currentUserId, section, currentlyBookmarked)
      _snackbarMessage.value =
        if (result.isSuccess) {
          if (currentlyBookmarked) "Removed bookmark" else "Bookmarked ${section.title}"
        } else {
          "Could not update bookmark. Check your connection."
        }
    }
  }

  fun addNote(sectionId: String, content: String, onSuccess: () -> Unit = {}) {
    val section = curriculum.getSection(sectionId) ?: return
    viewModelScope.launch {
      val result = learningRepository.addNote(currentUserId, section, content)
      if (result.isSuccess) {
        _snackbarMessage.value = "Note saved"
        onSuccess()
      } else {
        _snackbarMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save note"
      }
    }
  }

  fun updateNote(noteId: String, content: String, onSuccess: () -> Unit = {}) {
    viewModelScope.launch {
      val result = learningRepository.updateNote(currentUserId, noteId, content)
      if (result.isSuccess) {
        _snackbarMessage.value = "Note updated"
        onSuccess()
      } else {
        _snackbarMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to update note"
      }
    }
  }

  fun deleteNote(noteId: String) {
    viewModelScope.launch {
      val result = learningRepository.deleteNote(currentUserId, noteId)
      _snackbarMessage.value =
        if (result.isSuccess) "Note deleted" else "Could not delete note"
    }
  }

  fun submitQuiz(
    sectionId: String,
    selectedByQuestion: Map<String, Set<Int>>,
    onResult: (Result<QuizAttemptResult>) -> Unit,
  ) {
    val section = curriculum.getSection(sectionId) ?: return
    viewModelScope.launch {
      val result = learningRepository.submitQuizAttempt(currentUserId, section, selectedByQuestion)
      onResult(result)
    }
  }

  fun retryPendingSync() {
    viewModelScope.launch {
      val result = learningRepository.flushPendingSync(currentUserId)
      _snackbarMessage.value =
        result.fold(
          onSuccess = { count -> if (count > 0) "Synced $count queued updates" else "All progress is synced" },
          onFailure = { "Sync failed. Still offline or unavailable." },
        )
    }
  }

  fun setThemePreference(preference: ThemePreference) {
    viewModelScope.launch { preferences.setThemePreference(preference) }
  }

  fun deleteAllLearningData(onComplete: (Boolean) -> Unit) {
    viewModelScope.launch {
      val result = learningRepository.deleteAccountLearningData(currentUserId)
      if (result.isSuccess) {
        _snackbarMessage.value = "Cloud learning data deleted"
        onComplete(true)
      } else {
        _snackbarMessage.value = "Failed to delete cloud data"
        onComplete(false)
      }
    }
  }

  fun getCategory(categoryId: String): Category? = curriculum.getCategory(categoryId)

  fun getMilestone(milestoneId: String): Milestone? = curriculum.getMilestone(milestoneId)

  fun getSection(sectionId: String): Section? = curriculum.getSection(sectionId)
}
