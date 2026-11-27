# LWflow System Overview

## Architecture
LWflow follows an MVVM + Repository architecture in Kotlin and Jetpack Compose:

- **UI Layer (`com.example.ui`)**:
  - `LwflowAppRoot` gates authenticated routes behind `FirebaseAuth.authStateFlow()` and keys authenticated state by `user.uid`.
  - Adaptive navigation switches between `NavigationBar` (`< 840.dp`) and `NavigationRail` (`>= 840.dp`) via `BoxWithConstraints`.
- **State Layer (`com.example.ui.viewmodel.LwflowViewModel`)**:
  - Combines Firestore real-time `snapshots()` streams (`UserProfile`, `SectionProgress`, `Bookmark`, `UserNote`, `QuizAttempt`), Room pending sync count, and `ConnectivityObserver`.
  - Derives milestone, category, and 500-section mastery summaries deterministically through `ProgressCalculator`.
- **Data Layer (`com.example.data`)**:
  - `CurriculumRepository`: Provides the 10-category, 50-milestone, 500-section catalog, lesson content blocks, quizzes, adjacent navigation, and full-text search.
  - `LearningRepository`: Reads/writes to the provisioned enterprise Firestore database (`R.string.firestore_database_id`) using transactions, `FieldValue.serverTimestamp()`, and `ServerTimestampBehavior.ESTIMATE`.
  - `LwflowDatabase` (Room): Queues section completion updates when offline and persists recent searches.
  - `UserPreferencesDataStore`: Persists theme preference (`SYSTEM`, `LIGHT`, `DARK`).
