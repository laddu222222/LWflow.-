# LWflow

**Learn · Build · Automate**

LWflow is an independent workflow-automation learning platform built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Room**, **DataStore**, and **Firebase (Firestore + Google Sign-In via Credential Manager)**.

## Features Implemented
- **Complete 500-Section Roadmap**: 10 Categories (`C01`–`C10`), 50 Milestones (`M01`–`M50`), and 500 ordered Sections (`C01-M01-S01`–`C10-M50-S10`).
- **Structured Lessons**: Learning objectives, introduction, explanation, key concepts, step-by-step walkthroughs, practical examples, copyable JSON code blocks, expected output, common mistakes, troubleshooting tips, practice tasks, and summaries.
- **Knowledge Checks**: Single-choice, true/false, and multi-select quizzes with post-submit answer explanations and saved attempt history.
- **Cloud Progress Sync & Auth**: Google Sign-In via Jetpack Credential Manager (`GetSignInWithGoogleOption`) and user-scoped Firestore synchronization for section progress, bookmarks, private notes, quiz attempts, and Continue Learning state.
- **Offline Queue & Theme**: Local Room queue for offline completion retries, Connectivity monitoring, and Light / Dark / System theme persistence via DataStore.
- **Adaptive Layouts**: Bottom `NavigationBar` on compact screens and `NavigationRail` on expanded screens.

## Build & Verification
- Compile debug APK: `gradle :app:compileDebugKotlin`
- Run unit tests: `gradle :app:testDebugUnitTest`
- Run Firestore rules tests (with emulator on port 8085): `FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js`
