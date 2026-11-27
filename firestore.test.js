const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_lwflow_1";
const BOB_UID = "bob_lwflow_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any LWflow user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sectionProgress").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "learner",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("User profile creation, update, and role-escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Learner",
      email: "alice@example.com",
      role: "learner",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject self-assigned admin role on create
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      role: "admin",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Allow partial update of lastOpenedSectionId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastOpenedSectionId: "C01-M01-S01",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject role escalation on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Section progress create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const progressRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("sectionProgress")
    .doc("C01-M01-S01");

  await assertSucceeds(
    progressRef.set({
      sectionId: "C01-M01-S01",
      milestoneId: "M01",
      categoryId: "C01",
      completed: false,
      contentVersion: 1,
      lastVisitedAt: created,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mark completed
  await assertSucceeds(
    progressRef.update({
      completed: true,
      completedAt: new Date(Date.now() - 2000),
      lastVisitedAt: new Date(Date.now() - 2000),
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Reject mismatched @DocumentId 'id' field in write payload
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sectionProgress")
      .doc("C01-M01-S02")
      .set({
        id: "C01-M01-S02",
        sectionId: "C01-M01-S02",
        milestoneId: "M01",
        categoryId: "C01",
        completed: true,
        contentVersion: 1,
        lastVisitedAt: created,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user read/write
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sectionProgress")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("sectionProgress")
      .doc("C01-M01-S01")
      .update({ completed: false, updatedAt: new Date(Date.now() - 1000) })
  );
});

test("Bookmarks, private notes, and quiz attempts enforce ownership and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bookmarks")
      .doc("C01-M01-S03")
      .set({
        sectionId: "C01-M01-S03",
        milestoneId: "M01",
        categoryId: "C01",
        sectionTitle: "What is LWflow?",
        createdAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .set({
        sectionId: "C01-M01-S03",
        milestoneId: "M01",
        sectionTitle: "What is LWflow?",
        content: "Remember triggers start every workflow.",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notes")
      .doc("note_1")
      .update({
        content: "Updated note: triggers start workflows and pass items downstream.",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizAttempts")
      .doc("attempt_1")
      .set({
        sectionId: "C01-M01-S01",
        milestoneId: "M01",
        score: 2,
        totalQuestions: 2,
        passed: true,
        selectedAnswers: ["q1:0", "q2:1"],
        submittedAt: now,
      })
  );

  // Reject impossible quiz score > totalQuestions
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizAttempts")
      .doc("attempt_bad")
      .set({
        sectionId: "C01-M01-S01",
        milestoneId: "M01",
        score: 5,
        totalQuestions: 2,
        passed: true,
        selectedAnswers: ["q1:0"],
        submittedAt: now,
      })
  );

  // Reject Bob reading Alice's private notes
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("quizAttempts").get());
});
