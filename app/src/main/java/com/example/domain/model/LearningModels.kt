package com.example.domain.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val photoUrl: String? = null,
  val role: String = "learner",
  val lastOpenedSectionId: String? = null,
  val lastCompletedSectionId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SectionProgress(
  @DocumentId val id: String = "",
  val sectionId: String = "",
  val milestoneId: String = "",
  val categoryId: String = "",
  val completed: Boolean = false,
  val contentVersion: Long = 1L,
  val completedAt: Timestamp? = null,
  @ServerTimestamp val lastVisitedAt: Timestamp? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Bookmark(
  @DocumentId val id: String = "",
  val sectionId: String = "",
  val milestoneId: String = "",
  val categoryId: String = "",
  val sectionTitle: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class UserNote(
  @DocumentId val id: String = "",
  val sectionId: String = "",
  val milestoneId: String = "",
  val sectionTitle: String = "",
  val content: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuizAttempt(
  @DocumentId val id: String = "",
  val sectionId: String = "",
  val milestoneId: String = "",
  val score: Long = 0L,
  val totalQuestions: Long = 0L,
  val passed: Boolean = false,
  val selectedAnswers: List<String> = emptyList(),
  @ServerTimestamp val submittedAt: Timestamp? = null,
)

data class QuizAttemptResult(
  val attemptId: String,
  val sectionId: String,
  val score: Int,
  val totalQuestions: Int,
  val passed: Boolean,
  val questionOutcomes: Map<String, Boolean>,
)

data class CategoryProgressSummary(
  val categoryId: String,
  val completedSections: Int,
  val totalSections: Int,
  val completedMilestones: Int,
  val totalMilestones: Int,
) {
  val fraction: Float
    get() = if (totalSections <= 0) 0f else completedSections.toFloat() / totalSections.toFloat()
  val percent: Int
    get() = (fraction * 100f).toInt()
}

data class MilestoneProgressSummary(
  val milestoneId: String,
  val completedSections: Int,
  val totalSections: Int,
) {
  val fraction: Float
    get() = if (totalSections <= 0) 0f else completedSections.toFloat() / totalSections.toFloat()
  val percent: Int
    get() = (fraction * 100f).toInt()
  val isFinished: Boolean
    get() = totalSections > 0 && completedSections >= totalSections
}

data class OverallProgressSummary(
  val completedSections: Int = 0,
  val totalSections: Int = 500,
  val completedMilestones: Int = 0,
  val totalMilestones: Int = 50,
  val completedCategories: Int = 0,
  val totalCategories: Int = 10,
) {
  val fraction: Float
    get() = if (totalSections <= 0) 0f else completedSections.toFloat() / totalSections.toFloat()
  val percent: Int
    get() = (fraction * 100f).toInt()
}

enum class ThemePreference {
  SYSTEM,
  LIGHT,
  DARK,
}
