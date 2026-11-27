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
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.data.curriculum.CurriculumRepository
import com.example.domain.model.LessonReviewStatus
import com.example.domain.model.QuestionType
import com.example.domain.model.QuizAttemptResult
import com.example.domain.model.UiState
import com.example.domain.model.UserNote
import com.example.ui.components.CalloutCard
import com.example.ui.components.CodeSampleBlock
import com.example.ui.components.ErrorStateCard
import com.example.ui.components.StatusChip
import com.example.ui.viewmodel.LearningSnapshot

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionLessonScreen(
  sectionId: String,
  learningState: UiState<LearningSnapshot>,
  curriculum: CurriculumRepository,
  onBack: () -> Unit,
  onSectionVisited: (String) -> Unit,
  onNavigateSection: (String) -> Unit,
  onOpenQuiz: (String) -> Unit,
  onSetCompleted: (String, Boolean) -> Unit,
  onToggleBookmark: (String, Boolean) -> Unit,
  onAddNote: (String, String, () -> Unit) -> Unit,
  onUpdateNote: (String, String, () -> Unit) -> Unit,
  onDeleteNote: (String) -> Unit,
  onCodeCopied: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val section = curriculum.getSection(sectionId)
  val (prevSection, nextSection) = curriculum.getAdjacentSections(sectionId)
  var showNotesSheet by remember { mutableStateOf(false) }

  LaunchedEffect(sectionId) {
    if (section != null) {
      onSectionVisited(sectionId)
    }
  }

  val snapshot = (learningState as? UiState.Success)?.data
  val isCompleted = snapshot?.completedSectionIds?.contains(sectionId) == true
  val isBookmarked = snapshot?.bookmarkedSectionIds?.contains(sectionId) == true
  val sectionNotes = snapshot?.notes?.filter { it.sectionId == sectionId }.orEmpty()
  val lastQuizAttempt = snapshot?.quizAttempts?.firstOrNull { it.sectionId == sectionId }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(section?.id ?: "Lesson", style = MaterialTheme.typography.titleMedium)
            if (section != null) {
              Text(
                "${section.categoryId} · ${section.milestoneId}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("lesson_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
          }
        },
        actions = {
          if (section != null) {
            IconButton(
              onClick = { showNotesSheet = true },
              modifier = Modifier.testTag("lesson_notes_button"),
            ) {
              Icon(Icons.Default.EditNote, contentDescription = "Private notes")
            }
            IconButton(
              onClick = { onToggleBookmark(section.id, isBookmarked) },
              modifier = Modifier.testTag("lesson_bookmark_button"),
            ) {
              Icon(
                imageVector =
                  if (isBookmarked) Icons.Default.Bookmark else Icons.Outlined.BookmarkBorder,
                contentDescription = if (isBookmarked) "Remove bookmark" else "Bookmark lesson",
                tint =
                  if (isBookmarked) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    if (section == null) {
      Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        ErrorStateCard("Lesson $sectionId could not be found.")
      }
      return@Scaffold
    }

    val lesson = section.lesson

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          Column {
            Row(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              StatusChip(
                label = section.reviewStatus.label,
                isSuccess = section.reviewStatus == LessonReviewStatus.PUBLISHED,
                isWarning = section.reviewStatus == LessonReviewStatus.OUTLINE_REVIEW_PENDING,
              )
              if (isCompleted) {
                StatusChip(label = "Completed", isSuccess = true)
              }
              Text(
                text = "${section.estimatedMinutes} min read",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.height(10.dp))
            Text(
              text = section.title,
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = lesson.introduction,
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }

        item {
          LessonBlockCard(title = "Learning Objectives") {
            lesson.objectives.forEach { obj ->
              Text(
                text = "• $obj",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(vertical = 2.dp),
              )
            }
          }
        }

        item {
          LessonBlockCard(title = "Explanation") {
            Text(text = lesson.explanation, style = MaterialTheme.typography.bodyLarge)
          }
        }

        item {
          LessonBlockCard(title = "Key Concepts") {
            lesson.keyConcepts.forEachIndexed { idx, concept ->
              if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
              Text(
                text = concept.term,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
              )
              Spacer(Modifier.height(2.dp))
              Text(text = concept.definition, style = MaterialTheme.typography.bodyMedium)
            }
          }
        }

        item {
          LessonBlockCard(title = "Step-by-Step Instructions") {
            lesson.steps.forEachIndexed { idx, step ->
              Row(
                modifier = Modifier.padding(vertical = 4.dp),
                verticalAlignment = Alignment.Top,
              ) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = MaterialTheme.shapes.small,
                ) {
                  Text(
                    text = "${idx + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                  text = step,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.weight(1f),
                )
              }
            }
          }
        }

        item {
          LessonBlockCard(title = "Practical Example") {
            Text(text = lesson.practicalExample, style = MaterialTheme.typography.bodyMedium)
          }
        }

        if (lesson.codeSample != null) {
          item {
            CodeSampleBlock(sample = lesson.codeSample, onCopied = onCodeCopied)
          }
        }

        item {
          LessonBlockCard(title = "Expected Output") {
            Text(text = lesson.expectedOutput, style = MaterialTheme.typography.bodyMedium)
          }
        }

        item {
          CalloutCard(title = "Common Mistakes", items = lesson.commonMistakes, isWarning = true)
        }

        item {
          CalloutCard(
            title = "Troubleshooting Tips",
            items = lesson.troubleshootingTips,
            isWarning = false,
          )
        }

        item {
          LessonBlockCard(title = "Practice Task") {
            Text(text = lesson.practiceTask, style = MaterialTheme.typography.bodyMedium)
          }
        }

        item {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors =
              CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
              ),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(16.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "Knowledge Check (${section.quiz.size} questions)",
                  style = MaterialTheme.typography.titleMedium,
                )
                Text(
                  text =
                    if (lastQuizAttempt != null) {
                      "Last attempt: ${lastQuizAttempt.score}/${lastQuizAttempt.totalQuestions} (${if (lastQuizAttempt.passed) "Passed" else "Review"})"
                    } else {
                      "Test what you learned in this section."
                    },
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              Spacer(Modifier.width(12.dp))
              Button(
                onClick = { onOpenQuiz(section.id) },
                modifier = Modifier.testTag("start_quiz_button"),
              ) {
                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Quiz")
              }
            }
          }
        }

        item {
          LessonBlockCard(title = "Summary") {
            Text(text = lesson.summary, style = MaterialTheme.typography.bodyMedium)
          }
        }

        item {
          Button(
            onClick = { onSetCompleted(section.id, !isCompleted) },
            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("mark_complete_button"),
            colors =
              if (isCompleted) {
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.secondary,
                  contentColor = MaterialTheme.colorScheme.onSecondary,
                )
              } else {
                ButtonDefaults.buttonColors()
              },
          ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(if (isCompleted) "Completed — Tap to Unmark" else "Mark Section Complete")
          }
        }

        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (prevSection != null) {
              OutlinedButton(
                onClick = { onNavigateSection(prevSection.id) },
                modifier = Modifier.testTag("prev_section_button"),
              ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Previous")
              }
            } else {
              Spacer(Modifier.width(1.dp))
            }
            if (nextSection != null) {
              Button(
                onClick = { onNavigateSection(nextSection.id) },
                modifier = Modifier.testTag("next_section_button"),
              ) {
                Text("Next Lesson")
                Spacer(Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
              }
            }
          }
        }
      }
    }
  }

  if (showNotesSheet && section != null) {
    PrivateNotesBottomSheet(
      sectionTitle = section.title,
      notes = sectionNotes,
      onDismiss = { showNotesSheet = false },
      onAddNote = { content, done -> onAddNote(section.id, content, done) },
      onUpdateNote = onUpdateNote,
      onDeleteNote = onDeleteNote,
    )
  }
}

@Composable
private fun LessonBlockCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(Modifier.height(8.dp))
      content()
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PrivateNotesBottomSheet(
  sectionTitle: String,
  notes: List<UserNote>,
  onDismiss: () -> Unit,
  onAddNote: (String, () -> Unit) -> Unit,
  onUpdateNote: (String, String, () -> Unit) -> Unit,
  onDeleteNote: (String) -> Unit,
) {
  var draftText by remember { mutableStateOf("") }
  var editingNoteId by remember { mutableStateOf<String?>(null) }

  ModalBottomSheet(onDismissRequest = onDismiss) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = "Private Notes · $sectionTitle",
        style = MaterialTheme.typography.titleMedium,
      )
      OutlinedTextField(
        value = draftText,
        onValueChange = { draftText = it },
        label = { Text(if (editingNoteId != null) "Edit note" else "Add a private study note") },
        minLines = 2,
        maxLines = 5,
        modifier = Modifier.fillMaxWidth().testTag("note_input_field"),
      )
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            val targetId = editingNoteId
            if (targetId != null) {
              onUpdateNote(targetId, draftText) {
                editingNoteId = null
                draftText = ""
              }
            } else {
              onAddNote(draftText) { draftText = "" }
            }
          },
          enabled = draftText.isNotBlank(),
          modifier = Modifier.testTag("save_note_button"),
        ) {
          Text(if (editingNoteId != null) "Update Note" else "Save Note")
        }
        if (editingNoteId != null) {
          OutlinedButton(onClick = {
            editingNoteId = null
            draftText = ""
          }) { Text("Cancel") }
        }
      }

      if (notes.isEmpty()) {
        Text(
          text = "No notes saved for this section yet.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 16.dp),
        )
      } else {
        notes.forEach { note ->
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(12.dp),
              verticalAlignment = Alignment.Top,
            ) {
              Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f),
              )
              IconButton(
                onClick = {
                  editingNoteId = note.id
                  draftText = note.content
                },
                modifier = Modifier.testTag("edit_note_${note.id}"),
              ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit note")
              }
              IconButton(
                onClick = { onDeleteNote(note.id) },
                modifier = Modifier.testTag("delete_note_${note.id}"),
              ) {
                Icon(Icons.Default.Delete, contentDescription = "Delete note")
              }
            }
          }
        }
        Spacer(Modifier.height(16.dp))
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
  sectionId: String,
  curriculum: CurriculumRepository,
  onBack: () -> Unit,
  onSubmitQuiz: (String, Map<String, Set<Int>>, (Result<QuizAttemptResult>) -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val section = curriculum.getSection(sectionId)
  var selections by remember(sectionId) { mutableStateOf<Map<String, Set<Int>>>(emptyMap()) }
  var isSubmitting by remember(sectionId) { mutableStateOf(false) }
  var submitError by remember(sectionId) { mutableStateOf<String?>(null) }
  var result by remember(sectionId) { mutableStateOf<QuizAttemptResult?>(null) }

  Scaffold(
    modifier = modifier.fillMaxSize(),
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text("Knowledge Check", style = MaterialTheme.typography.titleLarge)
            if (section != null) {
              Text(
                "${section.id} · ${section.title}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("quiz_back_button")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to lesson")
          }
        },
      )
    },
  ) { innerPadding ->
    if (section == null || section.quiz.isEmpty()) {
      Box(Modifier.fillMaxSize().padding(innerPadding).padding(16.dp)) {
        ErrorStateCard("No quiz questions found for $sectionId.")
      }
      return@Scaffold
    }

    val questions = section.quiz
    val allAnswered = questions.all { q -> selections[q.id].orEmpty().isNotEmpty() }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        if (result != null) {
          val res = result!!
          item {
            Card(
              modifier = Modifier.fillMaxWidth().testTag("quiz_result_card"),
              colors =
                CardDefaults.cardColors(
                  containerColor =
                    if (res.passed) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.tertiaryContainer
                ),
            ) {
              Column(modifier = Modifier.padding(18.dp)) {
                Text(
                  text = if (res.passed) "Quiz Passed!" else "Keep Reviewing",
                  style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "Score: ${res.score} / ${res.totalQuestions}",
                  style = MaterialTheme.typography.titleMedium,
                )
              }
            }
          }
        }

        if (submitError != null) {
          item { ErrorStateCard(submitError!!) }
        }

        questions.forEachIndexed { qIdx, q ->
          item(key = q.id) {
            val selected = selections[q.id].orEmpty()
            val submitted = result != null
            val isCorrect = result?.questionOutcomes?.get(q.id)

            Card(
              modifier = Modifier.fillMaxWidth(),
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
              Column(modifier = Modifier.padding(16.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "Question ${qIdx + 1}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                  )
                  if (submitted && isCorrect != null) {
                    StatusChip(
                      label = if (isCorrect) "Correct" else "Incorrect",
                      isSuccess = isCorrect,
                      isWarning = !isCorrect,
                    )
                  } else if (q.type == QuestionType.MULTI_SELECT) {
                    StatusChip(label = "Select all that apply")
                  }
                }
                Spacer(Modifier.height(8.dp))
                Text(text = q.prompt, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))

                q.options.forEachIndexed { optIdx, optText ->
                  val checked = optIdx in selected
                  Row(
                    modifier =
                      Modifier.fillMaxWidth()
                        .selectable(
                          selected = checked,
                          enabled = !submitted,
                          role =
                            if (q.type == QuestionType.MULTI_SELECT) Role.Checkbox
                            else Role.RadioButton,
                          onClick = {
                            val next =
                              if (q.type == QuestionType.MULTI_SELECT) {
                                if (checked) selected - optIdx else selected + optIdx
                              } else {
                                setOf(optIdx)
                              }
                            selections = selections + (q.id to next)
                          },
                        )
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    if (q.type == QuestionType.MULTI_SELECT) {
                      Checkbox(checked = checked, onCheckedChange = null, enabled = !submitted)
                    } else {
                      RadioButton(selected = checked, onClick = null, enabled = !submitted)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(text = optText, style = MaterialTheme.typography.bodyMedium)
                  }
                }

                // Only show answer explanation AFTER submission
                if (submitted) {
                  Spacer(Modifier.height(8.dp))
                  Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = MaterialTheme.shapes.small,
                  ) {
                    Text(
                      text = "Explanation: ${q.explanation}",
                      style = MaterialTheme.typography.bodySmall,
                      modifier = Modifier.padding(12.dp),
                    )
                  }
                }
              }
            }
          }
        }

        item {
          if (result == null) {
            Button(
              onClick = {
                submitError = null
                isSubmitting = true
                onSubmitQuiz(section.id, selections) { res ->
                  isSubmitting = false
                  res.fold(
                    onSuccess = { result = it },
                    onFailure = { submitError = it.localizedMessage ?: "Failed to submit quiz" },
                  )
                }
              },
              enabled = allAnswered && !isSubmitting,
              modifier = Modifier.fillMaxWidth().height(52.dp).testTag("submit_quiz_button"),
            ) {
              Text(if (isSubmitting) "Submitting..." else "Submit Answers")
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              OutlinedButton(
                onClick = {
                  selections = emptyMap()
                  result = null
                },
                modifier = Modifier.weight(1f).testTag("retake_quiz_button"),
              ) {
                Text("Retake")
              }
              Button(
                onClick = onBack,
                modifier = Modifier.weight(1f).testTag("back_to_lesson_button"),
              ) {
                Text("Back to Lesson")
              }
            }
          }
        }
      }
    }
  }
}
