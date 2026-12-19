const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_adhd_123";
const BOB_UID = "bob_other_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function validProfilePayload(uid, ts = pastTimestamp()) {
  return {
    userId: uid,
    displayName: "Alice",
    monthlyIncome: 2400.0,
    sparkTokens: 25,
    totalTokensEarned: 25,
    totalImpulseSaved: 0.0,
    activeAnimation: "STARBURST",
    unlockedAnimations: ["STARBURST"],
    lowStimMode: false,
    focusMode: false,
    defaultCoolingHours: 24,
    createdAt: ts,
    updatedAt: ts,
  };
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

test("Unauthenticated users cannot read or write any user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("UserProfile: owner can create, update preferences, award tokens, unlock animations; cross-user & ghost fields denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  // Update preferences (including calm palette, dyslexia spacing, haptics, payday, fresh start, overview toggles)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lowStimMode: true,
      focusMode: true,
      defaultCoolingHours: 48,
      calmPalette: "MIST",
      dyslexiaSpacing: true,
      textScaleLevel: 2,
      hapticsEnabled: false,
      onboardingCompleted: true,
      freshStartMillis: Date.now() - 1000,
      paydayCadence: "VARIABLE",
      showLoggingStrip: true,
      showImpulseCard: false,
      showSnapshotTrio: true,
      showRecentMoments: false,
      updatedAt: pastTimestamp(1000),
    })
  );

  // Invalid calmPalette & textScaleLevel denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      calmPalette: "NEON_FLASH",
      updatedAt: pastTimestamp(900),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      textScaleLevel: 5,
      updatedAt: pastTimestamp(900),
    })
  );

  // Award Spark Tokens & impulse savings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sparkTokens: 85,
      totalTokensEarned: 85,
      totalImpulseSaved: 64.5,
      updatedAt: pastTimestamp(500),
    })
  );

  // Unlock & equip animation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      sparkTokens: 45,
      activeAnimation: "LEAF_SHOWER",
      unlockedAnimations: ["STARBURST", "LEAF_SHOWER"],
      updatedAt: pastTimestamp(200),
    })
  );

  // Shadow update (ghost field) denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTimestamp(100),
    })
  );

  // Immutable createdAt mutation denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTimestamp(100),
      updatedAt: pastTimestamp(100),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      focusMode: false,
      updatedAt: pastTimestamp(100),
    })
  );
});

test("Budgets & Transactions: owner CRUD & list queries succeed; invalid payloads & extra @DocumentId 'id' denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(5000);

  // Budget create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("b_food")
      .set({
        userId: ALICE_UID,
        name: "Groceries & Food",
        iconKey: "groceries",
        colorKey: "honey",
        monthlyLimit: 450.0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("b_food")
      .update({
        monthlyLimit: 500.0,
        updatedAt: pastTimestamp(1000),
      })
  );

  // Transaction create (omitting optional note mirrors Kotlin filterValues)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_1")
      .set({
        userId: ALICE_UID,
        title: "Matcha latte",
        amount: 6.5,
        categoryId: "b_food",
        categoryName: "Groceries & Food",
        moodTag: "TREAT",
        occurredAtMillis: Date.now() - 2000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // List queries succeed for owner, fail for Bob
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );

  // Reject extra 'id' field & future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_bad")
      .set({
        id: "tx_bad",
        userId: ALICE_UID,
        title: "Bad payload",
        amount: 10.0,
        categoryId: "b_food",
        categoryName: "Groceries & Food",
        moodTag: "PLANNED",
        occurredAtMillis: Date.now() - 1000,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("tx_future")
      .set({
        userId: ALICE_UID,
        title: "Future tampered",
        amount: 10.0,
        categoryId: "b_food",
        categoryName: "Groceries & Food",
        moodTag: "PLANNED",
        occurredAtMillis: Date.now(),
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("SavingsGoals & Debts: owner milestone and payment updates succeed; invalid bounds denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_1")
      .set({
        userId: ALICE_UID,
        name: "Calm Cushion",
        iconKey: "savings",
        targetAmount: 500.0,
        currentAmount: 100.0,
        highestMilestonePct: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_1")
      .update({
        currentAmount: 150.0,
        highestMilestonePct: 25,
        updatedAt: pastTimestamp(1000),
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("debts")
      .doc("debt_1")
      .set({
        userId: ALICE_UID,
        name: "Starter Card",
        originalBalance: 800.0,
        currentBalance: 400.0,
        aprPercent: 19.99,
        minimumPayment: 35.0,
        dueDayOfMonth: 18,
        paidOff: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("debts")
      .doc("debt_1")
      .update({
        currentBalance: 0.0,
        paidOff: true,
        updatedAt: pastTimestamp(500),
      })
  );

  // Invalid milestone value rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_1")
      .update({
        currentAmount: 200.0,
        highestMilestonePct: 33,
        updatedAt: pastTimestamp(200),
      })
  );
});

test("ImpulseItems: create with 3 reasons, extend cooling, resolve terminal state, and enforce terminal locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastTimestamp(5000);
  const started = Date.now() - 5000;
  const unlockAt = started + 24 * 3600000;

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("impulseItems")
      .doc("imp_1")
      .set({
        userId: ALICE_UID,
        itemName: "Mechanical Keyboard",
        estimatedPrice: 129.0,
        categoryName: "Fun & Dopamine",
        reasonOne: "Tactile click helps me focus",
        reasonTwo: "Current keyboard is worn",
        reasonThree: "Would make desk feel cozy",
        coolingHours: 24,
        startedAtMillis: started,
        unlockAtMillis: unlockAt,
        status: "COOLING",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Extend timer while cooling succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("impulseItems")
      .doc("imp_1")
      .update({
        coolingHours: 48,
        unlockAtMillis: unlockAt + 24 * 3600000,
        updatedAt: pastTimestamp(2000),
      })
  );

  // Resolve as RESISTED succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("impulseItems")
      .doc("imp_1")
      .update({
        status: "RESISTED",
        updatedAt: pastTimestamp(1000),
      })
  );

  // Terminal state locking: cannot mutate once RESISTED
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("impulseItems")
      .doc("imp_1")
      .update({
        status: "PURCHASED",
        updatedAt: pastTimestamp(500),
      })
  );

  // Missing reason fails
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("impulseItems")
      .doc("imp_2")
      .set({
        userId: ALICE_UID,
        itemName: "Sneakers",
        estimatedPrice: 95.0,
        categoryName: "Fun & Dopamine",
        reasonOne: "Cute",
        reasonTwo: "On sale",
        reasonThree: "",
        coolingHours: 24,
        startedAtMillis: started,
        unlockAtMillis: unlockAt,
        status: "COOLING",
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("SubscriptionReminders: owner can create, mark handled, and list; cross-user and invalid dueDay denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .set({
        userId: ALICE_UID,
        name: "Streaming Free Trial",
        amount: 15.99,
        dueDayOfMonth: 22,
        isFreeTrial: true,
        trialEndMillis: Date.now() + 3 * 86400000,
        handled: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .update({
        handled: true,
        updatedAt: pastTimestamp(500),
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_bad")
      .set({
        userId: ALICE_UID,
        name: "Bad Day",
        amount: 10.0,
        dueDayOfMonth: 45,
        isFreeTrial: false,
        trialEndMillis: 0,
        handled: false,
        createdAt: created,
        updatedAt: created,
      })
  );
});

test("CoachMessages: owner can save turns, confirm action card, list, and clear; cross-user & bad actionType denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("coachMessages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        isUser: false,
        text: "That iced matcha easily fits your Safe-to-Spend today!",
        actionType: "LOG_SPEND",
        actionTitle: "Iced Matcha",
        actionAmount: 6.5,
        actionCategory: "Groceries & Food",
        actionExecuted: false,
        sentAtMillis: Date.now() - 2000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Mark action executed
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("coachMessages")
      .doc("msg_1")
      .update({
        actionExecuted: true,
        updatedAt: pastTimestamp(500),
      })
  );

  // List & delete succeed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").get()
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("coachMessages").get()
  );

  // Invalid actionType denied
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("coachMessages")
      .doc("msg_bad")
      .set({
        userId: ALICE_UID,
        isUser: false,
        text: "Bad action",
        actionType: "DELETE_EVERYTHING",
        actionExecuted: false,
        sentAtMillis: Date.now() - 1000,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Owner can clear message
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coachMessages").doc("msg_1").delete()
  );
});


