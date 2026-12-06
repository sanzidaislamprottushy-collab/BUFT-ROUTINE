const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_buft_242";
const BOB_UID = "bob_buft_999";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function makeSettingsPayload(uid, createdDate) {
  return {
    userId: uid,
    studentName: "Md Salman Shadik Siam",
    studentId: "242-005-111",
    sessionName: "2026, Fall - 262",
    program: "AMM",
    reminderMinutes: 15,
    recurrenceStartDate: "2026-12-06",
    recurrenceEndDate: "2027-02-28",
    timezoneId: "Asia/Dhaka",
    seededDefault: true,
    createdAt: createdDate,
    updatedAt: createdDate,
  };
}

function makeClassSessionPayload(uid, createdDate) {
  return {
    userId: uid,
    courseCode: "BUS02123105",
    courseTitle: "Fashion Marketing",
    teacherInitials: "SRY",
    teacherName: "Susmita Roy Prianka",
    teacherPhone: "01748242037",
    teacherEmail: "susmita.roy@buft.edu.bd",
    dayOfWeek: "SUN",
    startMinuteOfDay: 540,
    endMinuteOfDay: 629,
    room: "304",
    section: "AMM_242_1",
    program: "AMM",
    colorIndex: 0,
    createdAt: createdDate,
    updatedAt: createdDate,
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

test("Unauthenticated user cannot read or write settings or class_sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("class_sessions").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("routine_config")
      .set(makeSettingsPayload(ALICE_UID, now))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("class_sessions")
      .doc("sess_1")
      .set(makeClassSessionPayload(ALICE_UID, now))
  );
});

test("Authenticated owner can create, read, partially update, and delete class_sessions and settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Settings create & partial update
  const settingsRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("routine_config");

  await assertSucceeds(settingsRef.set(makeSettingsPayload(ALICE_UID, created)));
  await assertSucceeds(
    settingsRef.update({
      reminderMinutes: 20,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Class session create, list, update, delete
  const sessionsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("class_sessions");

  await assertSucceeds(
    sessionsCol.doc("sun_bus02123105").set(makeClassSessionPayload(ALICE_UID, created))
  );
  await assertSucceeds(sessionsCol.get());
  await assertSucceeds(
    sessionsCol.doc("sun_bus02123105").update({
      room: "409",
      startMinuteOfDay: 570,
      endMinuteOfDay: 659,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(sessionsCol.doc("sun_bus02123105").delete());
});

test("Cross-user access and identity spoofing are denied", async () => {
  const created = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("class_sessions")
      .doc("bob_class")
      .set(makeClassSessionPayload(BOB_UID, created));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("class_sessions").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("class_sessions")
      .doc("bob_class")
      .update({ room: "999", updatedAt: new Date(Date.now() - 1000) })
  );
  // Spoofing userId inside own path
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("class_sessions")
      .doc("spoofed")
      .set(makeClassSessionPayload(BOB_UID, created))
  );
});

test("Invalid fields, ghost fields, immutable createdAt, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const sessionsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("class_sessions");

  // Extra @DocumentId "id" field must fail
  await assertFails(
    sessionsCol.doc("with_id").set({
      ...makeClassSessionPayload(ALICE_UID, created),
      id: "with_id",
    })
  );

  // Ghost field must fail
  await assertFails(
    sessionsCol.doc("ghost").set({
      ...makeClassSessionPayload(ALICE_UID, created),
      isAdmin: true,
    })
  );

  // Invalid time range (end <= start) must fail
  await assertFails(
    sessionsCol.doc("bad_time").set({
      ...makeClassSessionPayload(ALICE_UID, created),
      startMinuteOfDay: 600,
      endMinuteOfDay: 540,
    })
  );

  // Future timestamp must fail
  await assertFails(
    sessionsCol.doc("future_ts").set(
      makeClassSessionPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Create valid doc then try mutating immutable createdAt
  await assertSucceeds(
    sessionsCol.doc("valid_doc").set(makeClassSessionPayload(ALICE_UID, created))
  );
  await assertFails(
    sessionsCol.doc("valid_doc").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
