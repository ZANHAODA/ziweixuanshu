const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_001";
const BOB_UID = "bob_user_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function validBirthProfile(uid, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId: uid,
    name: "张明远",
    gender: "MALE",
    birthYear: 1994,
    birthMonth: 8,
    birthDay: 15,
    birthHour: 14,
    birthMinute: 30,
    birthPlace: "北京",
    notes: "自测命盘",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validAnalysisRecord(uid, profileId, nowMs = Date.now() - 5000) {
  const ts = new Date(nowMs);
  return {
    userId: uid,
    profileId,
    profileName: "张明远",
    analysisType: "COMPREHENSIVE",
    targetYear: 2026,
    summary: "命宫紫微坐守，三方四正吉星照会，流年事业有成。",
    content: "详尽命盘分析正文：命宫与迁移宫形成良好飞星四化格局...",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write birthProfiles or analysisRecords", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("birthProfiles").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthProfiles")
      .doc("prof_1")
      .set(validBirthProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("analysisRecords")
      .doc("rec_1")
      .set(validAnalysisRecord(ALICE_UID, "prof_1"))
  );
});

test("Owner can list, create, partial update, and delete their own birthProfiles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("birthProfiles");

  // Empty subcollection list must succeed
  await assertSucceeds(col.get());

  // Create with Kotlin-aligned payload (no `id` key)
  await assertSucceeds(col.doc("prof_1").set(validBirthProfile(ALICE_UID)));

  // List and get own documents
  await assertSucceeds(col.get());
  await assertSucceeds(col.doc("prof_1").get());

  // Partial update mutable fields while preserving immutable userId & createdAt
  await assertSucceeds(
    col.doc("prof_1").update({
      name: "张明远（修正时辰）",
      birthHour: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    col.doc("prof_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / @DocumentId `id` injection
  await assertFails(
    col.doc("prof_2").set({
      ...validBirthProfile(ALICE_UID),
      id: "prof_2",
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("prof_3").set(validBirthProfile(ALICE_UID, Date.now() + 120000))
  );

  // Reject invalid gender enum or out-of-range year
  await assertFails(
    col.doc("prof_4").set({
      ...validBirthProfile(ALICE_UID),
      gender: "OTHER",
    })
  );
  await assertFails(
    col.doc("prof_5").set({
      ...validBirthProfile(ALICE_UID),
      birthYear: 1800,
    })
  );

  // Delete own document succeeds
  await assertSucceeds(col.doc("prof_1").delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's profiles and analyses", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("birthProfiles")
      .doc("prof_1")
      .set(validBirthProfile(ALICE_UID));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("analysisRecords")
      .doc("rec_1")
      .set(validAnalysisRecord(ALICE_UID, "prof_1"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProfiles = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("birthProfiles");
  const aliceRecords = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("analysisRecords");

  await assertFails(aliceProfiles.get());
  await assertFails(aliceProfiles.doc("prof_1").get());
  await assertFails(
    aliceProfiles.doc("prof_1").update({
      name: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceProfiles.doc("prof_1").delete());
  await assertFails(
    aliceProfiles.doc("prof_spoof").set(validBirthProfile(BOB_UID))
  );

  await assertFails(aliceRecords.get());
  await assertFails(aliceRecords.doc("rec_1").get());
  await assertFails(aliceRecords.doc("rec_1").delete());
});

test("Owner can create, list, update, and delete analysisRecords with strict schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("analysisRecords");

  await assertSucceeds(
    col.doc("rec_1").set(validAnalysisRecord(ALICE_UID, "prof_1"))
  );
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("rec_1").update({
      summary: "更新后的核心断语",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject changing immutable profileId
  await assertFails(
    col.doc("rec_1").update({
      profileId: "prof_other",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid analysisType
  await assertFails(
    col.doc("rec_2").set({
      ...validAnalysisRecord(ALICE_UID, "prof_1"),
      analysisType: "UNKNOWN_TYPE",
    })
  );

  await assertSucceeds(col.doc("rec_1").delete());
});
