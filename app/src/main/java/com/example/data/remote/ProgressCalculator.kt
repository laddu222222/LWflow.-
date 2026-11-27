package com.example.data.remote

import com.example.domain.model.Category
import com.example.domain.model.CategoryProgressSummary
import com.example.domain.model.Milestone
import com.example.domain.model.MilestoneProgressSummary
import com.example.domain.model.OverallProgressSummary
import com.example.domain.model.QuestionType
import com.example.domain.model.QuizQuestion
import com.example.domain.model.Section
import com.example.domain.model.SectionProgress

object ProgressCalculator {

  fun completedSectionIds(progressList: List<SectionProgress>): Set<String> =
    progressList.asSequence().filter { it.completed }.map { it.sectionId }.toSet()

  fun computeMilestoneProgress(
    milestoneId: String,
    sections: List<Section>,
    completedIds: Set<String>,
  ): MilestoneProgressSummary {
    val milestoneSections = sections.filter { it.milestoneId == milestoneId }
    val completed = milestoneSections.count { it.id in completedIds }
    return MilestoneProgressSummary(
      milestoneId = milestoneId,
      completedSections = completed,
      totalSections = milestoneSections.size,
    )
  }

  fun computeCategoryProgress(
    categoryId: String,
    milestones: List<Milestone>,
    sections: List<Section>,
    completedIds: Set<String>,
  ): CategoryProgressSummary {
    val catMilestones = milestones.filter { it.categoryId == categoryId }
    val catSections = sections.filter { it.categoryId == categoryId }
    val completedSections = catSections.count { it.id in completedIds }
    val completedMilestones =
      catMilestones.count { ms ->
        val msSections = catSections.filter { it.milestoneId == ms.id }
        msSections.isNotEmpty() && msSections.all { it.id in completedIds }
      }
    return CategoryProgressSummary(
      categoryId = categoryId,
      completedSections = completedSections,
      totalSections = catSections.size,
      completedMilestones = completedMilestones,
      totalMilestones = catMilestones.size,
    )
  }

  fun computeOverallProgress(
    categories: List<Category>,
    milestones: List<Milestone>,
    sections: List<Section>,
    completedIds: Set<String>,
  ): OverallProgressSummary {
    val validSectionIds = sections.asSequence().map { it.id }.toSet()
    val completedSections = completedIds.count { it in validSectionIds }
    val completedMilestones =
      milestones.count { ms ->
        val msSections = sections.filter { it.milestoneId == ms.id }
        msSections.isNotEmpty() && msSections.all { it.id in completedIds }
      }
    val completedCategories =
      categories.count { cat ->
        val catSections = sections.filter { it.categoryId == cat.id }
        catSections.isNotEmpty() && catSections.all { it.id in completedIds }
      }
    return OverallProgressSummary(
      completedSections = completedSections,
      totalSections = sections.size,
      completedMilestones = completedMilestones,
      totalMilestones = milestones.size,
      completedCategories = completedCategories,
      totalCategories = categories.size,
    )
  }

  fun gradeQuiz(
    questions: List<QuizQuestion>,
    selectedByQuestion: Map<String, Set<Int>>,
  ): Pair<Int, Map<String, Boolean>> {
    var score = 0
    val outcomes = mutableMapOf<String, Boolean>()
    questions.forEach { q ->
      val selected = selectedByQuestion[q.id].orEmpty()
      val isCorrect =
        when (q.type) {
          QuestionType.SINGLE_CHOICE,
          QuestionType.TRUE_FALSE -> selected.size == 1 && selected == q.correctIndices
          QuestionType.MULTI_SELECT -> selected.isNotEmpty() && selected == q.correctIndices
        }
      if (isCorrect) score++
      outcomes[q.id] = isCorrect
    }
    return score to outcomes
  }
}
