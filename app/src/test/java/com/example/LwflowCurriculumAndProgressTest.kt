package com.example

import com.example.data.curriculum.CurriculumRepository
import com.example.data.remote.ProgressCalculator
import com.example.domain.model.LessonReviewStatus
import com.example.domain.model.SectionProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LwflowCurriculumAndProgressTest {

  private val curriculum = CurriculumRepository()

  @Test
  fun catalogContainsExact10Categories50Milestones500Sections() {
    assertEquals(10, curriculum.categories.size)
    assertEquals(50, curriculum.milestones.size)
    assertEquals(500, curriculum.sections.size)

    assertEquals("C01", curriculum.categories.first().id)
    assertEquals("C10", curriculum.categories.last().id)
    assertEquals("M01", curriculum.milestones.first().id)
    assertEquals("M50", curriculum.milestones.last().id)
    assertEquals("C01-M01-S01", curriculum.sections.first().id)
    assertEquals("What is Automation?", curriculum.sections.first().title)
    assertEquals("C10-M50-S10", curriculum.sections.last().id)
    assertEquals("Complete LWflow Capstone Project", curriculum.sections.last().title)

    // Verify 10 sections per milestone and unique IDs
    assertEquals(500, curriculum.sections.map { it.id }.toSet().size)
    curriculum.milestones.forEach { ms ->
      assertEquals(10, curriculum.getSectionsForMilestone(ms.id).size)
    }

    // Verify honest review status separation
    assertEquals(
      LessonReviewStatus.PUBLISHED,
      curriculum.getSection("C01-M01-S01")?.reviewStatus,
    )
    assertEquals(
      LessonReviewStatus.OUTLINE_REVIEW_PENDING,
      curriculum.getSection("C03-M11-S01")?.reviewStatus,
    )
  }

  @Test
  fun progressRollupDeduplicatesAndCalculatesCategoryAndMilestoneCompletion() {
    val m01Sections = curriculum.getSectionsForMilestone("M01")
    val records =
      m01Sections.map { sec ->
        SectionProgress(
          sectionId = sec.id,
          milestoneId = sec.milestoneId,
          categoryId = sec.categoryId,
          completed = true,
        )
      } +
        listOf(
          // Duplicate entry for same sectionId should not double-count
          SectionProgress(
            sectionId = "C01-M01-S01",
            milestoneId = "M01",
            categoryId = "C01",
            completed = true,
          ),
          // Incomplete visit should not count as completed
          SectionProgress(
            sectionId = "C01-M02-S01",
            milestoneId = "M02",
            categoryId = "C01",
            completed = false,
          ),
        )

    val completedIds = ProgressCalculator.completedSectionIds(records)
    assertEquals(10, completedIds.size)

    val overall =
      ProgressCalculator.computeOverallProgress(
        curriculum.categories,
        curriculum.milestones,
        curriculum.sections,
        completedIds,
      )
    assertEquals(10, overall.completedSections)
    assertEquals(500, overall.totalSections)
    assertEquals(1, overall.completedMilestones)
    assertEquals(0, overall.completedCategories)

    val c01 =
      ProgressCalculator.computeCategoryProgress(
        "C01",
        curriculum.milestones,
        curriculum.sections,
        completedIds,
      )
    assertEquals(10, c01.completedSections)
    assertEquals(50, c01.totalSections)
    assertEquals(1, c01.completedMilestones)
  }

  @Test
  fun searchMatchesCategoriesMilestonesAndSections() {
    val webhookHits = curriculum.search("Webhook")
    assertTrue(webhookHits.any { it.id == "C07" })
    assertTrue(webhookHits.any { it.id == "M31" })
    assertTrue(webhookHits.any { it.id == "C07-M31-S01" })
  }

  @Test
  fun quizGradingEvaluatesSingleAndMultiSelectCorrectly() {
    val section = curriculum.getSection("C01-M01-S02")
    assertNotNull(section)
    val quiz = section!!.quiz
    val (perfectScore, outcomes) =
      ProgressCalculator.gradeQuiz(
        quiz,
        mapOf(
          "C01-M01-S02_q1" to setOf(0, 1, 2, 3),
          "C01-M01-S02_q2" to setOf(0),
        ),
      )
    assertEquals(2, perfectScore)
    assertTrue(outcomes.values.all { it })

    val (partialScore, partialOutcomes) =
      ProgressCalculator.gradeQuiz(
        quiz,
        mapOf(
          "C01-M01-S02_q1" to setOf(0, 1), // Missing options 2 and 3
          "C01-M01-S02_q2" to setOf(0),
        ),
      )
    assertEquals(1, partialScore)
    assertFalse(partialOutcomes["C01-M01-S02_q1"] == true)
  }
}
