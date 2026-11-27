package com.example.domain.model

enum class LessonReviewStatus(val label: String) {
  PUBLISHED("Reviewed Lesson"),
  OUTLINE_REVIEW_PENDING("Outline • Review Pending"),
}

enum class QuestionType {
  SINGLE_CHOICE,
  TRUE_FALSE,
  MULTI_SELECT,
}

data class KeyConcept(
  val term: String,
  val definition: String,
)

data class CodeSample(
  val language: String,
  val label: String,
  val code: String,
)

data class QuizQuestion(
  val id: String,
  val prompt: String,
  val type: QuestionType,
  val options: List<String>,
  val correctIndices: Set<Int>,
  val explanation: String,
)

data class LessonContent(
  val objectives: List<String>,
  val introduction: String,
  val explanation: String,
  val keyConcepts: List<KeyConcept>,
  val steps: List<String>,
  val practicalExample: String,
  val codeSample: CodeSample?,
  val expectedOutput: String,
  val commonMistakes: List<String>,
  val troubleshootingTips: List<String>,
  val practiceTask: String,
  val summary: String,
  val relatedSectionIds: List<String>,
)

data class Category(
  val id: String,
  val order: Int,
  val title: String,
  val description: String,
  val milestoneCount: Int = 5,
)

data class Milestone(
  val id: String,
  val categoryId: String,
  val order: Int,
  val title: String,
  val summary: String,
  val objectives: List<String>,
  val estimatedMinutes: Int,
)

data class Section(
  val id: String,
  val milestoneId: String,
  val categoryId: String,
  val order: Int,
  val title: String,
  val contentVersion: Int = 1,
  val reviewStatus: LessonReviewStatus,
  val estimatedMinutes: Int,
  val lesson: LessonContent,
  val quiz: List<QuizQuestion>,
)

data class SearchHit(
  val type: SearchHitType,
  val id: String,
  val title: String,
  val subtitle: String,
  val snippet: String,
  val categoryId: String,
  val milestoneId: String? = null,
  val sectionId: String? = null,
)

enum class SearchHitType {
  CATEGORY,
  MILESTONE,
  SECTION,
}
