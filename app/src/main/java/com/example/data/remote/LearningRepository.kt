package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.LwflowLocalDao
import com.example.data.local.PendingProgressSyncEntity
import com.example.domain.model.Bookmark
import com.example.domain.model.QuizAttempt
import com.example.domain.model.QuizAttemptResult
import com.example.domain.model.Section
import com.example.domain.model.SectionProgress
import com.example.domain.model.UserNote
import com.example.domain.model.UserProfile
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class LearningRepository(
  private val db: FirebaseFirestore?,
  private val localDao: LwflowLocalDao,
  private val auth: FirebaseAuth?,
) {
  constructor(
    context: Context,
    localDao: LwflowLocalDao,
  ) : this(
    db = safeFirestore(context),
    localDao = localDao,
    auth = safeFirebaseAuth(context),
  )

  private fun requireUserId(expectedUid: String? = null): String {
    val activeAuth =
      auth
        ?: throw IllegalStateException("Firebase is not configured; cloud sync is unavailable.")
    val uid =
      activeAuth.currentUser?.uid
        ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    if (expectedUid != null) {
      check(uid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
    }
    return uid
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val firestore = db
    val activeAuth = auth
    if (firestore == null || activeAuth == null || userId.isBlank() || activeAuth.currentUser?.uid != userId) {
      emit(null)
      return@flow
    }
    val path = "users/$userId"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          handleStreamError(error, OperationType.GET, path, userId)
        }
    )
  }

  fun observeSectionProgress(userId: String): Flow<List<SectionProgress>> = flow {
    val firestore = db
    val activeAuth = auth
    if (firestore == null || activeAuth == null) {
      emitAll(
        localDao.observePendingSync(userId).map { list ->
          list.map { item ->
            SectionProgress(
              id = item.sectionId,
              sectionId = item.sectionId,
              milestoneId = item.milestoneId,
              categoryId = item.categoryId,
              completed = item.completed,
              contentVersion = item.contentVersion,
              lastVisitedAt = Timestamp(item.queuedAtEpochMs / 1000L, 0),
            )
          }
        }
      )
      return@flow
    }
    if (userId.isBlank() || activeAuth.currentUser?.uid != userId) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$userId/sectionProgress"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .collection("sectionProgress")
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            SectionProgress::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, path, userId)
        }
    )
  }

  fun observeBookmarks(userId: String): Flow<List<Bookmark>> = flow {
    val firestore = db
    val activeAuth = auth
    if (firestore == null || activeAuth == null || userId.isBlank() || activeAuth.currentUser?.uid != userId) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$userId/bookmarks"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .collection("bookmarks")
        .orderBy("createdAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            Bookmark::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, path, userId)
        }
    )
  }

  fun observeNotes(userId: String): Flow<List<UserNote>> = flow {
    val firestore = db
    val activeAuth = auth
    if (firestore == null || activeAuth == null || userId.isBlank() || activeAuth.currentUser?.uid != userId) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$userId/notes"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .collection("notes")
        .orderBy("updatedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            UserNote::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, path, userId)
        }
    )
  }

  fun observeQuizAttempts(userId: String): Flow<List<QuizAttempt>> = flow {
    val firestore = db
    val activeAuth = auth
    if (firestore == null || activeAuth == null || userId.isBlank() || activeAuth.currentUser?.uid != userId) {
      emit(emptyList())
      return@flow
    }
    val path = "users/$userId/quizAttempts"
    emitAll(
      firestore.collection("users")
        .document(userId)
        .collection("quizAttempts")
        .orderBy("submittedAt", Query.Direction.DESCENDING)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            QuizAttempt::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
        }
        .catch { error ->
          handleStreamError(error, OperationType.LIST, path, userId)
        }
    )
  }

  fun observePendingSyncCount(userId: String): Flow<Int> =
    localDao.observePendingSync(userId).map { it.size }

  suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured."))
    val path = "users/${user.uid}"
    return try {
      val uid = requireUserId(user.uid)
      val userRef = firestore.collection("users").document(uid)
      val displayName =
        (user.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "LWflow Learner").take(80)
      val email = user.email?.trim()?.takeIf { it.isNotEmpty() }?.take(160)
      val photoUrl = user.photoUrl?.toString()?.takeIf { it.isNotEmpty() }?.take(500)

      firestore.runTransaction { tx ->
          val existing = tx.get(userRef)
          if (!existing.exists()) {
            val payload =
              mapOf(
                  "userId" to uid,
                  "displayName" to displayName,
                  "email" to email,
                  "photoUrl" to photoUrl,
                  "role" to "learner",
                  "createdAt" to FieldValue.serverTimestamp(),
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
                .filterValues { it != null }
            tx.set(userRef, payload)
          } else {
            val updatePayload =
              mapOf(
                  "displayName" to displayName,
                  "email" to email,
                  "photoUrl" to photoUrl,
                  "updatedAt" to FieldValue.serverTimestamp(),
                )
                .filterValues { it != null }
            tx.update(userRef, updatePayload)
          }
          null
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordSectionVisited(userId: String, section: Section): Result<Unit> {
    val firestore = db ?: return Result.success(Unit)
    val path = "users/$userId/sectionProgress/${section.id}"
    return try {
      val uid = requireUserId(userId)
      val progressRef =
        firestore.collection("users").document(uid).collection("sectionProgress").document(section.id)
      val userRef = firestore.collection("users").document(uid)

      firestore.runTransaction { tx ->
          val progressSnap = tx.get(progressRef)
          val userSnap = tx.get(userRef)
          if (!progressSnap.exists()) {
            tx.set(
              progressRef,
              mapOf(
                "sectionId" to section.id,
                "milestoneId" to section.milestoneId,
                "categoryId" to section.categoryId,
                "completed" to false,
                "contentVersion" to section.contentVersion.toLong(),
                "lastVisitedAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            tx.update(
              progressRef,
              mapOf(
                "contentVersion" to section.contentVersion.toLong(),
                "lastVisitedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          if (userSnap.exists()) {
            tx.update(
              userRef,
              mapOf(
                "lastOpenedSectionId" to section.id,
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
          null
        }
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun setSectionCompleted(
    userId: String,
    section: Section,
    completed: Boolean,
  ): Result<Unit> {
    if (db == null || auth == null) {
      localDao.upsertPendingSync(
        PendingProgressSyncEntity(
          sectionId = section.id,
          userId = userId,
          milestoneId = section.milestoneId,
          categoryId = section.categoryId,
          completed = completed,
          contentVersion = section.contentVersion.toLong(),
          queuedAtEpochMs = System.currentTimeMillis(),
        )
      )
      return Result.failure(IllegalStateException("Saved locally; Firebase is not configured."))
    }
    val path = "users/$userId/sectionProgress/${section.id}"
    return try {
      val uid = requireUserId(userId)
      writeSectionCompletionToFirestore(uid, section.id, section.milestoneId, section.categoryId, completed, section.contentVersion.toLong())
      localDao.deletePendingSync(uid, section.id)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      // Queue locally if network/offline error so user can retry when connectivity returns
      localDao.upsertPendingSync(
        PendingProgressSyncEntity(
          sectionId = section.id,
          userId = userId,
          milestoneId = section.milestoneId,
          categoryId = section.categoryId,
          completed = completed,
          contentVersion = section.contentVersion.toLong(),
          queuedAtEpochMs = System.currentTimeMillis(),
        )
      )
      Result.failure(e)
    }
  }

  suspend fun flushPendingSync(userId: String): Result<Int> {
    if (db == null || auth == null) {
      return Result.failure(IllegalStateException("Firebase is not configured."))
    }
    return try {
      val uid = requireUserId(userId)
      val pending = localDao.getPendingSync(uid)
      var flushed = 0
      for (item in pending) {
        writeSectionCompletionToFirestore(
          uid = uid,
          sectionId = item.sectionId,
          milestoneId = item.milestoneId,
          categoryId = item.categoryId,
          completed = item.completed,
          contentVersion = item.contentVersion,
        )
        localDao.deletePendingSync(uid, item.sectionId)
        flushed++
      }
      Result.success(flushed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/$userId/sectionProgress")
      Result.failure(e)
    }
  }

  private suspend fun writeSectionCompletionToFirestore(
    uid: String,
    sectionId: String,
    milestoneId: String,
    categoryId: String,
    completed: Boolean,
    contentVersion: Long,
  ) {
    val firestore =
      db ?: throw IllegalStateException("Firebase is not configured.")
    val progressRef =
      firestore.collection("users").document(uid).collection("sectionProgress").document(sectionId)
    val userRef = firestore.collection("users").document(uid)

    firestore.runTransaction { tx ->
        val progressSnap = tx.get(progressRef)
        val userSnap = tx.get(userRef)

        if (!progressSnap.exists()) {
          val createMap =
            mutableMapOf<String, Any>(
              "sectionId" to sectionId,
              "milestoneId" to milestoneId,
              "categoryId" to categoryId,
              "completed" to completed,
              "contentVersion" to contentVersion,
              "lastVisitedAt" to FieldValue.serverTimestamp(),
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          if (completed) {
            createMap["completedAt"] = FieldValue.serverTimestamp()
          }
          tx.set(progressRef, createMap)
        } else {
          val updateMap =
            mutableMapOf<String, Any?>(
              "completed" to completed,
              "contentVersion" to contentVersion,
              "completedAt" to if (completed) FieldValue.serverTimestamp() else null,
              "lastVisitedAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          tx.update(progressRef, updateMap)
        }

        if (userSnap.exists()) {
          val userUpdate =
            mutableMapOf<String, Any>(
              "lastOpenedSectionId" to sectionId,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          if (completed) {
            userUpdate["lastCompletedSectionId"] = sectionId
          }
          tx.update(userRef, userUpdate)
        }
        null
      }
      .await()
  }

  suspend fun toggleBookmark(
    userId: String,
    section: Section,
    currentlyBookmarked: Boolean,
  ): Result<Unit> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured."))
    val path = "users/$userId/bookmarks/${section.id}"
    return try {
      val uid = requireUserId(userId)
      val ref = firestore.collection("users").document(uid).collection("bookmarks").document(section.id)
      if (currentlyBookmarked) {
        ref.delete().await()
      } else {
        ref.set(
            mapOf(
              "sectionId" to section.id,
              "milestoneId" to section.milestoneId,
              "categoryId" to section.categoryId,
              "sectionTitle" to section.title.take(160),
              "createdAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(
        e,
        if (currentlyBookmarked) OperationType.DELETE else OperationType.CREATE,
        path,
      )
      Result.failure(e)
    }
  }

  suspend fun addNote(userId: String, section: Section, rawContent: String): Result<Unit> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured."))
    val trimmed = rawContent.trim()
    if (trimmed.isEmpty() || trimmed.length > 4000) {
      return Result.failure(IllegalArgumentException("Note must be between 1 and 4000 characters."))
    }
    val noteId = "note_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val path = "users/$userId/notes/$noteId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users")
        .document(uid)
        .collection("notes")
        .document(noteId)
        .set(
          mapOf(
            "sectionId" to section.id,
            "milestoneId" to section.milestoneId,
            "sectionTitle" to section.title.take(160),
            "content" to trimmed,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateNote(userId: String, noteId: String, rawContent: String): Result<Unit> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured."))
    val trimmed = rawContent.trim()
    if (noteId.isBlank() || trimmed.isEmpty() || trimmed.length > 4000) {
      return Result.failure(IllegalArgumentException("Note must be between 1 and 4000 characters."))
    }
    val path = "users/$userId/notes/$noteId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users")
        .document(uid)
        .collection("notes")
        .document(noteId)
        .update(
          mapOf(
            "content" to trimmed,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteNote(userId: String, noteId: String): Result<Unit> {
    val firestore = db ?: return Result.failure(IllegalStateException("Firebase is not configured."))
    if (noteId.isBlank()) {
      return Result.failure(IllegalArgumentException("Note ID is required."))
    }
    val path = "users/$userId/notes/$noteId"
    return try {
      val uid = requireUserId(userId)
      firestore.collection("users").document(uid).collection("notes").document(noteId).delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun submitQuizAttempt(
    userId: String,
    section: Section,
    selectedByQuestion: Map<String, Set<Int>>,
  ): Result<QuizAttemptResult> {
    if (section.quiz.isEmpty()) {
      return Result.failure(IllegalStateException("No quiz questions available for this section."))
    }
    val attemptId = "quiz_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val (score, outcomes) = ProgressCalculator.gradeQuiz(section.quiz, selectedByQuestion)
    val total = section.quiz.size
    val passed = score * 2 >= total
    val firestore = db
    if (firestore == null || auth == null) {
      return Result.success(
        QuizAttemptResult(
          attemptId = attemptId,
          sectionId = section.id,
          score = score,
          totalQuestions = total,
          passed = passed,
          questionOutcomes = outcomes,
        )
      )
    }
    val path = "users/$userId/quizAttempts/$attemptId"
    return try {
      val uid = requireUserId(userId)
      val serializedAnswers =
        section.quiz.map { q ->
          val chosen = selectedByQuestion[q.id].orEmpty().sorted().joinToString(",")
          "${q.id}:$chosen"
        }

      firestore.collection("users")
        .document(uid)
        .collection("quizAttempts")
        .document(attemptId)
        .set(
          mapOf(
            "sectionId" to section.id,
            "milestoneId" to section.milestoneId,
            "score" to score.toLong(),
            "totalQuestions" to total.toLong(),
            "passed" to passed,
            "selectedAnswers" to serializedAnswers,
            "submittedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()

      Result.success(
        QuizAttemptResult(
          attemptId = attemptId,
          sectionId = section.id,
          score = score,
          totalQuestions = total,
          passed = passed,
          questionOutcomes = outcomes,
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteAccountLearningData(userId: String): Result<Unit> {
    val firestore = db ?: run {
      localDao.clearPendingSyncForUser(userId)
      return Result.success(Unit)
    }
    val path = "users/$userId"
    return try {
      val uid = requireUserId(userId)
      val userDoc = firestore.collection("users").document(uid)
      val subcollections = listOf("sectionProgress", "bookmarks", "notes", "quizAttempts")
      for (sub in subcollections) {
        val docs = userDoc.collection(sub).get().await().documents
        docs.chunked(400).forEach { chunk ->
          val batch = firestore.batch()
          chunk.forEach { batch.delete(it.reference) }
          batch.commit().await()
        }
      }
      userDoc.delete().await()
      localDao.clearPendingSyncForUser(uid)
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  private fun handleStreamError(
    error: Throwable,
    op: OperationType,
    path: String,
    expectedUid: String,
  ): Nothing {
    val firestoreError =
      generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
    if (firestoreError == null && error is CancellationException) throw error
    val exceptionToLog = firestoreError ?: (error as? Exception)
    if (exceptionToLog != null && auth?.currentUser?.uid == expectedUid) {
      handleFirestoreError(exceptionToLog, op, path)
    }
    throw error
  }
}
