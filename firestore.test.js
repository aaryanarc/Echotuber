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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    displayName: "Aaryan Kumar",
    photoUrl: "https://example.com/avatar.png",
    themeMode: "DARK",
    videoQualityWifi: "HIGHER",
    videoQualityMobile: "AUTO",
    downloadQuality: "Q720P",
    wifiOnlyDownloads: false,
    recommendedDownloads: true,
    pipEnabled: true,
    autoplayEnabled: true,
    backgroundAudio: true,
    captionsEnabled: false,
    captionSize: "NORMAL",
    captionLanguage: "English",
    doubleTapSeconds: 10,
    defaultSpeed: 1.0,
    playbackInFeeds: "WIFI_ONLY",
    restrictedMode: false,
    pauseWatchHistory: false,
    pauseSearchHistory: false,
    breakReminder: false,
    bedtimeReminder: false,
    notifySubscriptions: true,
    notifyRecommended: true,
    notifyComments: true,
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

test("Unauthenticated users cannot read or write any Echotuber collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("profile").doc("main").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("profile").doc("main").set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("subscriptions").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("search_history").get());
});

test("Owner can create, read, and partially update profile settings; cross-user & ghost fields rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");
  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID, created)));
  await assertSucceeds(profileRef.get());

  // Valid partial update (mirrors Kotlin repository update)
  await assertSucceeds(
    profileRef.update({
      themeMode: "LIGHT",
      pipEnabled: false,
      doubleTapSeconds: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read and write
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").update({ themeMode: "DARK" }));

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      themeMode: "DARK",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field
  await assertFails(
    profileRef.update({
      themeMode: "DARK",
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    profileRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can manage subscriptions and list empty or populated subcollection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty list query aligns with allow list: if isOwner(userId)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").get());

  const subRef = aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("ch_nordic_lens");
  await assertSucceeds(
    subRef.set({
      userId: ALICE_UID,
      channelId: "ch_nordic_lens",
      channelName: "Nordic Lens 4K",
      channelHandle: "@nordiclens",
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject mismatched channelId or userId
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("ch_wrong").set({
      userId: ALICE_UID,
      channelId: "ch_nordic_lens",
      channelName: "Mismatch",
      channelHandle: "@mismatch",
      notificationsEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("subscriptions").get());
  await assertSucceeds(subRef.delete());
});

test("Owner can track library state (likes, watch later, history) and search history", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const libRef = aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("vid_aurora_iceland");
  await assertSucceeds(
    libRef.set({
      userId: ALICE_UID,
      videoId: "vid_aurora_iceland",
      liked: true,
      disliked: false,
      savedWatchLater: true,
      watched: true,
      lastPositionMs: 12000,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    libRef.update({
      liked: false,
      lastPositionMs: 24000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject negative position
  await assertFails(
    libRef.update({
      lastPositionMs: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Search history create & list
  const searchRef = aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("q_123456");
  await assertSucceeds(
    searchRef.set({
      userId: ALICE_UID,
      query: "aurora 4k",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("search_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("search_history").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("q_extra").set({
      id: "q_extra", // Forbidden @DocumentId key in map payload
      userId: ALICE_UID,
      query: "bad payload",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
