const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_listener_123";
const BOB_UID = "bob_listener_456";
const ADMIN_UID = "admin_jeet_001";
const ADMIN_EMAIL = "jeetmusic225@gmail.com";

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

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedEmailContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("reciters").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("stories").doc("story_1").set({
      title: "Hack",
      speaker: "Anon",
      category: "Talk",
      mediaType: "AUDIO",
      mediaUrl: "https://example.com/a.mp3",
      description: "Desc",
      published: true,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("User profile isolation and privilege escalation guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  // Alice can create her listener profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      role: "listener",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-assign admin role on create
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot escalate role on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice can update displayName
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice S.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Email spoofing with unverified admin email is rejected", async () => {
  const spoofDb = spoofedEmailContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(
    spoofDb.collection("reciters").doc("reciter_spoof").set({
      name: "Spoof",
      arabicName: "زائف",
      country: "None",
      bio: "Bio",
      serverBaseUrl: "https://server8.mp3quran.net/afs/",
      availableSurahs: [1, 2],
      orderIndex: 1,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(spoofDb.collection("admin_upload_logs").get());
});

test("User favorites and seen_broadcasts subcollections are strictly owner-scoped", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favorites").doc("reciter_alafasy").set({
      userId: ALICE_UID,
      favType: "reciter",
      targetId: "alafasy",
      reciterId: "alafasy",
      surahNumber: 0,
      title: "Mishary Rashid Alafasy",
      subtitle: "Kuwait",
      createdAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("favorites").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("seen_broadcasts").doc("b_1").set({
      broadcastId: "b_1",
      seenAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("seen_broadcasts").doc("b_1").get());
});

test("Admin manages reciters, manual surahs, stories, videos, broadcasts, and upload logs; listeners only read published", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Admin creates published reciter
  await assertSucceeds(
    adminDb.collection("reciters").doc("alafasy").set({
      name: "Mishary Rashid Alafasy",
      arabicName: "مشاري راشد العفاسي",
      country: "Kuwait",
      bio: "Renowned Kuwaiti Qari.",
      serverBaseUrl: "https://server8.mp3quran.net/afs/",
      availableSurahs: [1, 2, 114],
      orderIndex: 0,
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin creates draft story (published: false) and published story (published: true)
  await assertSucceeds(
    adminDb.collection("stories").doc("story_draft").set({
      title: "Draft Story",
      speaker: "Scholar",
      category: "Prophet Stories",
      mediaType: "AUDIO",
      mediaUrl: "https://example.com/draft.mp3",
      description: "Draft description",
      published: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("stories").doc("story_pub").set({
      title: "Story of Prophet Musa",
      speaker: "Dr. Tariq",
      category: "Prophet Stories",
      mediaType: "VIDEO",
      mediaUrl: "https://example.com/musa.mp4",
      description: "Reflections on patience.",
      published: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Listener filtered query succeeds; unfiltered query fails because draft exists / rule requires published == true
  await assertSucceeds(aliceDb.collection("reciters").where("published", "==", true).get());
  await assertSucceeds(aliceDb.collection("stories").where("published", "==", true).get());
  await assertFails(aliceDb.collection("stories").get());
  await assertFails(aliceDb.collection("stories").doc("story_draft").get());

  // Listener cannot write to reciters, manual_surahs, or admin_upload_logs
  await assertFails(
    aliceDb.collection("manual_surahs").doc("m_1").set({
      reciterId: "alafasy",
      surahNumber: 1,
      title: "Al-Fatihah",
      audioUrl: "https://example.com/001.mp3",
      published: true,
      uploadedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin writes manual surah and upload log
  await assertSucceeds(
    adminDb.collection("manual_surahs").doc("m_1").set({
      reciterId: "alafasy",
      surahNumber: 1,
      title: "Al-Fatihah (Studio Master)",
      audioUrl: "https://example.com/001.mp3",
      durationLabel: "01:05",
      published: true,
      uploadedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_upload_logs").doc("log_1").set({
      action: "MANUAL_SURAH_PUBLISHED",
      targetName: "Alafasy - Surah 1",
      adminUid: ADMIN_UID,
      createdAt: now,
    })
  );

  // Listener cannot read admin_upload_logs
  await assertFails(aliceDb.collection("admin_upload_logs").get());

  // Reject Ghost Fields (Shadow Update test) and future timestamps
  await assertFails(
    adminDb.collection("broadcasts").doc("b_ghost").set({
      title: "Announcement",
      message: "Welcome to Sakinah",
      published: true,
      ghostField: "hack",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    adminDb.collection("broadcasts").doc("b_future").set({
      title: "Announcement",
      message: "Welcome to Sakinah",
      published: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );
});

test("Admin manages custom ambient_sounds with iconName; listeners read published only and cannot write or delete", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    adminDb.collection("ambient_sounds").doc("amb_1").set({
      title: "Night Rain",
      audioUrl: "https://example.com/night-rain.mp3",
      fileExtension: "mp3",
      iconName: "CloudRain",
      published: true,
      uploadedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("ambient_sounds").doc("amb_1").update({
      title: "Gentle Storm",
      audioUrl: "https://example.com/night-rain.mp3",
      fileExtension: "mp3",
      iconName: "CloudLightning",
      published: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Listener filtered query succeeds
  await assertSucceeds(aliceDb.collection("ambient_sounds").where("published", "==", true).get());

  // Listener cannot create, update, or delete custom ambient sound
  await assertFails(
    aliceDb.collection("ambient_sounds").doc("amb_2").set({
      title: "Forest Birds",
      audioUrl: "https://example.com/birds.ogg",
      iconName: "Bird",
      published: true,
      uploadedBy: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("ambient_sounds").doc("amb_1").delete());

  // Reject ghost fields
  await assertFails(
    adminDb.collection("ambient_sounds").doc("amb_ghost").set({
      title: "Soft Wind",
      audioUrl: "https://example.com/wind.wav",
      published: true,
      uploadedBy: ADMIN_UID,
      extraField: "hack",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can delete custom ambient sound
  await assertSucceeds(adminDb.collection("ambient_sounds").doc("amb_1").delete());
});

test("Admin writes global app_config; listeners can read but cannot write", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  const payload = {
    contactEmail: "help@sakinah.app",
    whatsapp: "+8801700000000",
    telegram: "@sakinah_app",
    websiteUrl: "https://sakinah.app",
    socialLink: "https://instagram.com/sakinah",
    aboutText: "Peaceful Quran sanctuary",
    defaultThemeId: "smoked_glass",
    defaultLanguageCode: "bn",
    customAppTitle: "Sakinah",
    customAppSubtitle: "Quran & Focus",
    autoPlayBackgroundVideo: true,
    showStoriesSection: true,
    showAmbientMixerOnHome: true,
    updatedAt: now,
  };

  await assertSucceeds(adminDb.collection("app_config").doc("global").set(payload));
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(unauthDb.collection("app_config").doc("global").get());
  await assertFails(aliceDb.collection("app_config").doc("global").set(payload));
  await assertFails(
    adminDb.collection("app_config").doc("global").set({ ...payload, ghost: true })
  );
});
