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

function validProfilePayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    displayName: "محمد النبراوي",
    gender: "MALE",
    locationCity: "القاهرة",
    locationCountry: "مصر",
    latitude: 30.0444,
    longitude: 31.2357,
    notifyPrayer: true,
    notifyDailyInfo: true,
    notifyDhikr: true,
    ambientSoundEnabled: true,
    preferredReciterId: "minshawi",
    preferredAdhanVoiceId: "makkah",
    quranFontStyle: "AMIRI",
    quranFontSizeSp: 22,
    onboardingCompleted: true,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write profile or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("savedItems").get()
  );
});

test("Owner can create and partially update profile; ghost fields and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      locationCity: "الرياض",
      locationCountry: "السعودية",
      latitude: 24.7136,
      longitude: 46.6753,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "مخترق",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("SavedItems & QuranBookmarks & DailySchedules enforce owner isolation and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // SavedItem create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedItems").doc("item_1").set({
      userId: ALICE_UID,
      category: "DUA",
      title: "دعاء تيسير الأمور",
      content: "اللهم لا سهل إلا ما جعلته سهلاً",
      reference: "صحيح ابن حبان",
      highlightColor: "GOLD",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedItems").get()
  );

  // Reject @DocumentId "id" key leak
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedItems").doc("item_2").set({
      id: "item_2",
      userId: ALICE_UID,
      category: "DUA",
      title: "دعاء",
      content: "نص",
      createdAt: past,
      updatedAt: past,
    })
  );

  // QuranBookmark create with BLUE & update color later to GOLD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranBookmarks").doc("s1_a1").set({
      userId: ALICE_UID,
      surahNumber: 1,
      ayahNumber: 1,
      surahName: "الفاتحة",
      ayahText: "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
      highlightColor: "BLUE",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quranBookmarks").doc("s1_a1").update({
      highlightColor: "GOLD",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // DailySchedule create
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailySchedules").doc("2026-12-12").set({
      userId: ALICE_UID,
      dateKey: "2026-12-12",
      summary: "جدول يومي متوازن حول الصلوات الخمس",
      tasks: ["05:10 | الفجر | أذكار الصباح", "12:00 | الظهر | إنجاز العمل"],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot list or read Alice's subcollections
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savedItems").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quranBookmarks").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("dailySchedules").get()
  );
});
