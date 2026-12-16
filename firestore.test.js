const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

const VALID_PUZZLE = "530070000600195000098000060800060003400803001700020006060000280000419005000080079";
const VALID_SOLUTION = "534678912672195348198342567859761423426853791713924856961537284287419635345286179";
const EMPTY_NOTES = Array(81).fill(0);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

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

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("activeGames").doc("current").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("stats").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("gameHistory").get()
  );
});

test("UserProfile: owner can create/update/read/delete; list and cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Partial update allowed for displayName + updatedAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice K.",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: pastDate(),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("ActiveGame: create, progress update, terminal state locking, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID).collection("activeGames").doc("current");

  // Mirror SudokuRepository.createActiveGame
  await assertSucceeds(
    aliceRef.set({
      userId: ALICE_UID,
      difficulty: "MEDIUM",
      puzzle: VALID_PUZZLE,
      solution: VALID_SOLUTION,
      board: VALID_PUZZLE,
      notes: EMPTY_NOTES,
      elapsedSeconds: 0,
      mistakes: 0,
      hintsUsed: 0,
      status: "IN_PROGRESS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror SudokuRepository.saveActiveGameProgress
  const updatedBoard = "534070000" + VALID_PUZZLE.slice(9);
  const updatedNotes = [...EMPTY_NOTES];
  updatedNotes[3] = 0b000100100;
  await assertSucceeds(
    aliceRef.update({
      board: updatedBoard,
      notes: updatedNotes,
      elapsedSeconds: 42,
      mistakes: 1,
      hintsUsed: 0,
      updatedAt: pastDate(1000),
    })
  );

  // Reject mutating puzzle/solution on update
  await assertFails(
    aliceRef.update({
      puzzle: VALID_SOLUTION,
      updatedAt: pastDate(500),
    })
  );

  // Reject wrong-length notes or board or ghost @DocumentId 'id'
  await assertFails(
    aliceRef.update({
      board: "123",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceRef.update({
      notes: [0, 0],
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("activeGames").doc("other").set({
      id: "other",
      userId: ALICE_UID,
      difficulty: "EASY",
      puzzle: VALID_PUZZLE,
      solution: VALID_SOLUTION,
      board: VALID_PUZZLE,
      notes: EMPTY_NOTES,
      elapsedSeconds: 0,
      mistakes: 0,
      hintsUsed: 0,
      status: "IN_PROGRESS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/write denied
  const bobView = bobDb.collection("users").doc(ALICE_UID).collection("activeGames").doc("current");
  await assertFails(bobView.get());
  await assertFails(bobView.update({ elapsedSeconds: 99, updatedAt: pastDate(500) }));

  // Terminal state locking
  await assertSucceeds(
    aliceRef.update({
      board: VALID_SOLUTION,
      notes: EMPTY_NOTES,
      elapsedSeconds: 180,
      mistakes: 1,
      hintsUsed: 0,
      status: "COMPLETED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceRef.update({
      elapsedSeconds: 10,
      updatedAt: pastDate(200),
    })
  );

  // Delete allowed by owner
  await assertSucceeds(aliceRef.delete());
});

test("DifficultyStats: optional bestTimeSeconds, invariants, doc ID match, and queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const easyRef = aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("EASY");

  // Empty subcollection list query succeeds for owner (mirrors observeStats)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("stats").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("stats").get());

  // First loss: bestTimeSeconds omitted
  await assertSucceeds(
    easyRef.set({
      userId: ALICE_UID,
      difficulty: "EASY",
      gamesPlayed: 1,
      gamesWon: 0,
      totalWinSeconds: 0,
      currentStreak: 0,
      bestStreak: 0,
      flawlessWins: 0,
      totalHintsUsed: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // First win: bestTimeSeconds set
  await assertSucceeds(
    easyRef.update({
      gamesPlayed: 2,
      gamesWon: 1,
      totalWinSeconds: 245,
      bestTimeSeconds: 245,
      currentStreak: 1,
      bestStreak: 1,
      flawlessWins: 1,
      totalHintsUsed: 2,
      updatedAt: pastDate(1000),
    })
  );

  // Invariant violations rejected
  await assertFails(
    easyRef.update({
      gamesWon: 5,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    easyRef.update({
      currentStreak: 4,
      bestStreak: 2,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stats").doc("HARD").set({
      userId: ALICE_UID,
      difficulty: "EASY",
      gamesPlayed: 1,
      gamesWon: 0,
      totalWinSeconds: 0,
      currentStreak: 0,
      bestStreak: 0,
      flawlessWins: 0,
      totalHintsUsed: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Delete allowed for resetAllStats
  await assertSucceeds(easyRef.delete());
});

test("GameRecord: create, ordered list query, immutability, delete, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const historyCol = aliceDb.collection("users").doc(ALICE_UID).collection("gameHistory");

  await assertSucceeds(historyCol.orderBy("completedAt", "desc").limit(100).get());

  await assertSucceeds(
    historyCol.doc("rec_1").set({
      userId: ALICE_UID,
      difficulty: "EXPERT",
      won: true,
      elapsedSeconds: 612,
      mistakes: 0,
      hintsUsed: 1,
      completedAt: pastDate(5000),
    })
  );

  // Records are immutable (no updates)
  await assertFails(historyCol.doc("rec_1").update({ mistakes: 0, hintsUsed: 0 }));

  // Cross-user cannot read or write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("gameHistory").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("gameHistory").doc("rec_2").set({
      userId: ALICE_UID,
      difficulty: "EASY",
      won: true,
      elapsedSeconds: 12,
      mistakes: 0,
      hintsUsed: 0,
      completedAt: pastDate(1000),
    })
  );

  // Owner ordered query matches Kotlin observeGameHistory
  await assertSucceeds(historyCol.orderBy("completedAt", "desc").limit(100).get());

  // Delete allowed for resetAllStats
  await assertSucceeds(historyCol.doc("rec_1").delete());
});
