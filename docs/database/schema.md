# LWflow Firestore Schema & Security Rules

All cloud user state is stored in the named enterprise Firestore database configured in `R.string.firestore_database_id` and isolated per authenticated user via `firestore.rules`.

## Collections
- `/users/{userId}`: `userId`, `displayName`, optional `email`, optional `photoUrl`, `role` (`learner` on client create; immutable by client), `lastOpenedSectionId`, `lastCompletedSectionId`, `createdAt`, `updatedAt`.
- `/users/{userId}/sectionProgress/{sectionId}`: `sectionId`, `milestoneId`, `categoryId`, `completed`, `contentVersion`, `completedAt`, `lastVisitedAt`, `createdAt`, `updatedAt`.
- `/users/{userId}/bookmarks/{sectionId}`: `sectionId`, `milestoneId`, `categoryId`, `sectionTitle`, `createdAt`.
- `/users/{userId}/notes/{noteId}`: `sectionId`, `milestoneId`, `sectionTitle`, `content`, `createdAt`, `updatedAt`.
- `/users/{userId}/quizAttempts/{attemptId}`: `sectionId`, `milestoneId`, `score`, `totalQuestions`, `passed`, `selectedAnswers`, `submittedAt`.

## Verification
Security rules are tested with `@firebase/rules-unit-testing` in `firestore.test.js` against the local Firestore emulator on port `8085`.
