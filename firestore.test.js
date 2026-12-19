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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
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

test("Unauthenticated user cannot read or write any user profile or subcollection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("todos").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("todos").doc("t_1").set({
      userId: ALICE_UID,
      title: "Hack",
      category: "Personal",
      priority: "High",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Authenticated owner: user profile create, partial update, customization fields, and security guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      language: "EN",
      themeMode: "SYSTEM",
      yenToEgpRate: 0.33,
      targetWeightKg: 65.0,
      navbarPosition: "TOP",
      accentPalette: "ROYAL_BLUE",
      uiDensity: "COMPACT",
      cornerStyle: "PILL",
      startTab: "TRACKERS",
      showTopBarLangToggle: true,
      showTopBarThemeToggle: false,
      showDashboardQuickActions: true,
      showDashboardKpis: true,
      showDashboardCashflowChart: false,
      confirmBeforeDelete: false,
      weekStartDay: 6,
      defaultRevisionMinutes: 45,
      defaultReportPeriod: "MONTH",
      defaultReportMode: "DETAILED",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update allowed fields and new languages succeed
  for (const lang of ["AR", "JA", "FR", "ES", "DE", "TR", "ZH"]) {
    await assertSucceeds(
      aliceDb.collection("users").doc(ALICE_UID).update({
        displayName: "Alice M.",
        language: lang,
        navbarPosition: "LEFT",
        updatedAt: pastDate(1000),
      })
    );
  }

  // Invalid navbarPosition fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      navbarPosition: "FLOATING",
      updatedAt: pastDate(500),
    })
  );

  // Invalid language fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "XX",
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Ghost field injection fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Listing root /users is forbidden
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read or modify Alice's subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").set({
      userId: ALICE_UID,
      title: "Finish Physics sheet",
      category: "Study",
      priority: "High",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("todos").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").update({
      title: "Tampered",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_1").delete()
  );
});

test("Todos: rejects @DocumentId 'id' key, future timestamp, invalid priority, and oversized title", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(5000);

  // Rejects 'id' field in document body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_bad_id").set({
      id: "todo_bad_id",
      userId: ALICE_UID,
      title: "Valid title",
      category: "Personal",
      priority: "Medium",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Rejects future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_future").set({
      userId: ALICE_UID,
      title: "Future write",
      category: "Personal",
      priority: "Medium",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Rejects invalid priority enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_enum").set({
      userId: ALICE_UID,
      title: "Bad priority",
      category: "Personal",
      priority: "CRITICAL",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update with optional completedAtMillis succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_ok").set({
      userId: ALICE_UID,
      title: "Read chapter 3",
      category: "Study",
      priority: "Low",
      dueDate: "2026-12-16",
      completed: false,
      subtasksJson: "[]",
      notes: "",
      updatedAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("todos").doc("todo_ok").update({
      completed: true,
      completedAtMillis: Date.now(),
      updatedAtMillis: Date.now(),
      updatedAt: pastDate(1000),
    })
  );
});

test("All tracker subcollections accept valid Kotlin-mirrored create/update and list queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const now = pastDate(5000);
  const millis = Date.now();

  await assertSucceeds(
    userDoc.collection("plannerBlocks").doc("pb_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      dayOfWeek: 2,
      startTime: "09:00",
      endTime: "10:30",
      title: "Math sprint",
      subjectOrTag: "Study",
      viewType: "Daily",
      completed: false,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("japanExpenses").doc("jp_1").set({
      userId: ALICE_UID,
      dayLabel: "Day 1",
      storeName: "Uniqlo",
      productName: "Jacket",
      quantity: 1,
      unitPriceYen: 6990.0,
      exchangeRateEgpPerYen: 0.33,
      locationScope: "JAPAN",
      category: "Apparel",
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("cashflowEntries").doc("cf_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      type: "INCOME",
      partyOrItem: "Salary",
      category: "Work",
      amount: 5000.0,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("budgetRules").doc("br_1").set({
      userId: ALICE_UID,
      name: "Savings",
      nameAr: "الادخار",
      nameJa: "貯蓄",
      percentage: 30.0,
      categoryKey: "Savings",
      colorHex: 0xFF059669,
      sortOrder: 0,
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("fitnessRecords").doc("fit_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      heightCm: 175.0,
      weightKg: 72.5,
      bodyType: "Athletic",
      bodyFatPercent: 16.5,
      waterPercent: 59.0,
      musclePercent: 42.0,
      boneDensityKg: 3.1,
      visceralFat: 5.0,
      bmrKcal: 1760,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("tutoringSessions").doc("tut_1").set({
      userId: ALICE_UID,
      dayOfWeek: 0,
      startTime: "16:00",
      endTime: "17:30",
      studentName: "Omar",
      subject: "Physics",
      freeBlock: false,
      status: "UPCOMING",
      feeAmount: 300.0,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("revisionBlocks").doc("rev_1").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      dayLabel: "Day 1",
      subject: "Calculus",
      topic: "Integrals",
      durationMinutes: 90,
      completed: false,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("habitLogs").doc("2026-12-16").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      status: "RELAPSE",
      timeStr: "13:15",
      habitType: "Hentai",
      sourceOrWebsite: "example.com",
      reflectionNote: "Note",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("mediaItems").doc("med_1").set({
      userId: ALICE_UID,
      title: "Frieren",
      mediaType: "Anime",
      status: "WATCHING",
      completedEpisodes: 10,
      totalEpisodes: 0,
      rating: 10,
      startDate: "2026-10-01",
      finishDate: "",
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("customTrackerTables").doc("ct_1").set({
      userId: ALICE_UID,
      title: "My Custom Ledger",
      description: "Flexible sheet",
      templateKey: "CUSTOM",
      viewMode: "TABLE",
      columnsJson: "[{\"key\":\"item\",\"label\":\"Item\",\"type\":\"TEXT\"}]",
      accentColorHex: 0xFF164E63,
      sortOrder: 0,
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("customTrackerRows").doc("ctr_1").set({
      userId: ALICE_UID,
      tableId: "ct_1",
      sortOrder: 0,
      dateOrGroup: "2026-12-16",
      cellsJson: "{\"item\":\"Test row\"}",
      numericValue: 42.5,
      checked: true,
      notes: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  // List queries on empty and populated subcollections succeed for owner
  for (const col of [
    "todos",
    "plannerBlocks",
    "japanExpenses",
    "cashflowEntries",
    "budgetRules",
    "fitnessRecords",
    "tutoringSessions",
    "revisionBlocks",
    "habitLogs",
    "mediaItems",
    "customTrackerTables",
    "customTrackerRows",
  ]) {
    await assertSucceeds(userDoc.collection(col).get());
  }

  // Cross-user isolation on customTrackerTables
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customTrackerTables").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("customTrackerRows").doc("ctr_1").delete());

  // Habit log ID must match date
  await assertFails(
    userDoc.collection("habitLogs").doc("wrong_id").set({
      userId: ALICE_UID,
      date: "2026-12-16",
      status: "CLEAN",
      reflectionNote: "",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("V2 parity: NAVY_ORANGE palette, AI startTab, KANBAN/CALENDAR/GALLERY viewModes, and Goals collections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const userDoc = aliceDb.collection("users").doc(ALICE_UID);
  const now = pastDate(5000);
  const millis = Date.now();

  await assertSucceeds(
    userDoc.set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      language: "EN",
      themeMode: "DARK",
      yenToEgpRate: 0.33,
      targetWeightKg: 68.0,
      accentPalette: "NAVY_ORANGE",
      startTab: "AI",
      createdAt: now,
      updatedAt: now,
    })
  );

  for (const mode of ["KANBAN", "CALENDAR", "GALLERY"]) {
    await assertSucceeds(
      userDoc.collection("customTrackerTables").doc(`ct_${mode}`).set({
        userId: ALICE_UID,
        title: `Tracker ${mode}`,
        description: "",
        templateKey: "CUSTOM",
        viewMode: mode,
        columnsJson: "[]",
        accentColorHex: 0xFFF97316,
        sortOrder: 0,
        updatedAtMillis: millis,
        createdAt: now,
        updatedAt: now,
      })
    );
  }

  await assertSucceeds(
    userDoc.collection("goals").doc("goal_1").set({
      userId: ALICE_UID,
      title: "Save for Japan",
      description: "Tokyo & Kyoto trip",
      category: "Finance",
      targetValue: 100000.0,
      currentValue: 25000.0,
      unit: "EGP",
      deadline: "2027-06-01",
      linkedTodoCategory: "Travel",
      linkedTrackerId: "",
      completed: false,
      accentColorHex: 0xFFF97316,
      sortOrder: 0,
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("goalMilestones").doc("gm_1").set({
      userId: ALICE_UID,
      goalId: "goal_1",
      title: "First 25%",
      targetThreshold: 25000.0,
      completed: true,
      completedAtMillis: millis,
      sortOrder: 0,
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    userDoc.collection("goalProgressLogs").doc("gpl_1").set({
      userId: ALICE_UID,
      goalId: "goal_1",
      date: "2026-12-16",
      valueDelta: 5000.0,
      totalAfter: 25000.0,
      note: "Monthly deposit",
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject negative targetValue on goals
  await assertFails(
    userDoc.collection("goals").doc("goal_bad").set({
      userId: ALICE_UID,
      title: "Invalid",
      description: "",
      category: "Personal",
      targetValue: -10.0,
      currentValue: 0.0,
      unit: "%",
      deadline: "",
      linkedTodoCategory: "",
      linkedTrackerId: "",
      completed: false,
      accentColorHex: 0xFFF97316,
      sortOrder: 0,
      updatedAtMillis: millis,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user isolation on goals, milestones, and progress logs
  for (const col of ["goals", "goalMilestones", "goalProgressLogs"]) {
    await assertSucceeds(userDoc.collection(col).get());
    await assertFails(bobDb.collection("users").doc(ALICE_UID).collection(col).get());
  }
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("goals").doc("goal_1").delete());
});

