package com.example.data.curriculum

import com.example.domain.model.Category
import com.example.domain.model.Milestone
import com.example.domain.model.SearchHit
import com.example.domain.model.SearchHitType
import com.example.domain.model.Section

class CurriculumRepository {
  val categories: List<Category> =
    CurriculumCatalogPart1.categories + CurriculumCatalogPart2.categories

  private val milestoneSeeds: List<MilestoneSeed> =
    CurriculumCatalogPart1.milestones + CurriculumCatalogPart2.milestones

  val milestones: List<Milestone> =
    CurriculumCatalogPart1.toDomainMilestones() + CurriculumCatalogPart2.toDomainMilestones()

  val sections: List<Section> by lazy {
    val flatRaw =
      milestoneSeeds.flatMap { seed ->
        seed.sectionTitles.mapIndexed { idx, title ->
          Triple(seed, idx, title)
        }
      }
    val ids =
      flatRaw.map { (seed, idx, _) ->
        "${seed.categoryId}-${seed.id}-S${(idx + 1).toString().padStart(2, '0')}"
      }
    flatRaw.mapIndexed { globalIndex, (seed, idx, title) ->
      val prevId = ids.getOrNull(globalIndex - 1)
      val nextId = ids.getOrNull(globalIndex + 1)
      LessonContentProvider.buildSection(
        seed = seed,
        sectionIndex = idx,
        sectionTitle = title,
        previousId = prevId,
        nextId = nextId,
      )
    }
  }

  private val categoryById by lazy { categories.associateBy { it.id } }
  private val milestoneById by lazy { milestones.associateBy { it.id } }
  private val sectionById by lazy { sections.associateBy { it.id } }

  fun getCategory(categoryId: String): Category? = categoryById[categoryId]

  fun getMilestonesForCategory(categoryId: String): List<Milestone> =
    milestones.filter { it.categoryId == categoryId }.sortedBy { it.order }

  fun getMilestone(milestoneId: String): Milestone? = milestoneById[milestoneId]

  fun getAdjacentMilestones(milestoneId: String): Pair<Milestone?, Milestone?> {
    val idx = milestones.indexOfFirst { it.id == milestoneId }
    if (idx == -1) return null to null
    return milestones.getOrNull(idx - 1) to milestones.getOrNull(idx + 1)
  }

  fun getSectionsForMilestone(milestoneId: String): List<Section> =
    sections.filter { it.milestoneId == milestoneId }.sortedBy { it.order }

  fun getSection(sectionId: String): Section? = sectionById[sectionId]

  fun getAdjacentSections(sectionId: String): Pair<Section?, Section?> {
    val idx = sections.indexOfFirst { it.id == sectionId }
    if (idx == -1) return null to null
    return sections.getOrNull(idx - 1) to sections.getOrNull(idx + 1)
  }

  fun firstSection(): Section = sections.first()

  fun recommendedNextSection(completedIds: Set<String>, lastOpenedId: String?): Section {
    if (lastOpenedId != null) {
      val opened = sectionById[lastOpenedId]
      if (opened != null && opened.id !in completedIds) {
        return opened
      }
    }
    return sections.firstOrNull { it.id !in completedIds } ?: sections.first()
  }

  fun search(query: String): List<SearchHit> {
    val q = query.trim().lowercase()
    if (q.isBlank()) return emptyList()

    val results = mutableListOf<SearchHit>()

    categories.forEach { cat ->
      if (cat.title.lowercase().contains(q) || cat.description.lowercase().contains(q) || cat.id.lowercase().contains(q)) {
        results.add(
          SearchHit(
            type = SearchHitType.CATEGORY,
            id = cat.id,
            title = "${cat.id} · ${cat.title}",
            subtitle = "${cat.milestoneCount} milestones · 50 sections",
            snippet = cat.description,
            categoryId = cat.id,
          )
        )
      }
    }

    milestones.forEach { ms ->
      if (ms.title.lowercase().contains(q) || ms.summary.lowercase().contains(q) || ms.id.lowercase().contains(q)) {
        val catTitle = categoryById[ms.categoryId]?.title ?: ms.categoryId
        results.add(
          SearchHit(
            type = SearchHitType.MILESTONE,
            id = ms.id,
            title = "${ms.id} · ${ms.title}",
            subtitle = "${ms.categoryId} $catTitle · 10 sections",
            snippet = ms.summary,
            categoryId = ms.categoryId,
            milestoneId = ms.id,
          )
        )
      }
    }

    sections.forEach { sec ->
      val titleMatch = sec.title.lowercase().contains(q) || sec.id.lowercase().contains(q)
      val bodyMatch =
        sec.lesson.introduction.lowercase().contains(q) ||
          sec.lesson.explanation.lowercase().contains(q) ||
          sec.lesson.keyConcepts.any { it.term.lowercase().contains(q) }
      if (titleMatch || bodyMatch) {
        val msTitle = milestoneById[sec.milestoneId]?.title ?: sec.milestoneId
        results.add(
          SearchHit(
            type = SearchHitType.SECTION,
            id = sec.id,
            title = sec.title,
            subtitle = "${sec.id} · $msTitle",
            snippet = sec.lesson.introduction,
            categoryId = sec.categoryId,
            milestoneId = sec.milestoneId,
            sectionId = sec.id,
          )
        )
      }
    }

    return results.take(80)
  }
}
