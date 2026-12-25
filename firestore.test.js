const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "merhabah5555@gmail.com";
const ADMIN_UID = "admin_owner_uid";
const USER_UID = "listener_alice";
const OTHER_UID = "listener_bob";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
}

function spoofedUnverifiedAdminContext() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  });
}

function regularUserContext(uid = USER_UID, email = "alice@example.com") {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function validTrackPayload(overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    title: "Gece Yarısı",
    artist: "Sonora Collective",
    album: "Obsidian Sessions",
    genre: "Elektronik",
    audioUrl: "https://www.soundhelix.com/examples/mp3/SoundHelix-Song-1.mp3",
    coverUrl: "preset:midnight",
    durationSec: 372,
    lyrics: "Sessiz gecede ritim başlar",
    featured: true,
    published: true,
    createdBy: ADMIN_UID,
    createdAt: now,
    updatedAt: now,
    ...overrides,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("tracks").where("published", "==", true).get());
  await assertFails(unauthDb.collection("tracks").doc("t1").set(validTrackPayload()));
  await assertFails(unauthDb.collection("catalog_config").doc("hero").get());
  await assertFails(unauthDb.collection("users").doc(USER_UID).get());
});

test("Verified admin can create, update, list drafts, and delete tracks", async () => {
  const db = adminContext().firestore();
  const trackRef = db.collection("tracks").doc("track_01");

  await assertSucceeds(trackRef.set(validTrackPayload()));
  await assertSucceeds(db.collection("tracks").get());

  // Partial update preserving createdBy & createdAt
  await assertSucceeds(
    trackRef.update({
      title: "Gece Yarısı (Remix)",
      published: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Draft track readable by admin
  await assertSucceeds(trackRef.get());

  // Reject ghost field
  await assertFails(
    db.collection("tracks").doc("track_ghost").set({
      ...validTrackPayload(),
      isVerified: true,
    })
  );

  // Reject @DocumentId "id" inside payload
  await assertFails(
    db.collection("tracks").doc("track_with_id").set({
      id: "track_with_id",
      ...validTrackPayload(),
    })
  );

  // Reject insecure HTTP audioUrl
  await assertFails(
    db.collection("tracks").doc("track_http").set(
      validTrackPayload({ audioUrl: "http://example.com/song.mp3" })
    )
  );

  // Reject future timestamp
  await assertFails(
    db.collection("tracks").doc("track_future").set(
      validTrackPayload({ createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Reject mutating createdAt or createdBy
  await assertFails(
    trackRef.update({
      createdBy: "someone_else",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(trackRef.delete());
});

test("Regular user and unverified email spoof cannot write tracks or see drafts", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("tracks").doc("pub_1").set(validTrackPayload({ published: true }));
    await db.collection("tracks").doc("draft_1").set(validTrackPayload({ published: false }));
  });

  const userDb = regularUserContext().firestore();
  const spoofDb = spoofedUnverifiedAdminContext().firestore();

  // Regular listener can read published track and filtered list
  await assertSucceeds(userDb.collection("tracks").doc("pub_1").get());
  await assertSucceeds(userDb.collection("tracks").where("published", "==", true).get());

  // Unfiltered list or draft read fails for regular listener
  await assertFails(userDb.collection("tracks").get());
  await assertFails(userDb.collection("tracks").doc("draft_1").get());

  // Regular user cannot create, update, or delete
  await assertFails(userDb.collection("tracks").doc("evil").set(validTrackPayload({ createdBy: USER_UID })));
  await assertFails(userDb.collection("tracks").doc("pub_1").update({ title: "Hacked" }));
  await assertFails(userDb.collection("tracks").doc("pub_1").delete());

  // Unverified email spoof with matching admin email must be rejected
  await assertFails(spoofDb.collection("tracks").doc("spoof").set(validTrackPayload({ createdBy: "spoof_uid" })));
  await assertFails(spoofDb.collection("tracks").doc("draft_1").get());
});

test("Catalog hero config: admin writes, signed-in reads via get only", async () => {
  const adminDb = adminContext().firestore();
  const userDb = regularUserContext().firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("catalog_config").doc("hero").set({
      headline: "Haftanın Seçkisi",
      subtitle: "Geceye eşlik eden en yeni analog kayıtlar.",
      featuredTrackId: "pub_1",
      active: true,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(userDb.collection("catalog_config").doc("hero").get());
  await assertFails(userDb.collection("catalog_config").get());
  await assertFails(userDb.collection("catalog_config").doc("hero").update({ headline: "Hacked" }));
});

test("User profiles, favorites, and playlists are strictly owner-isolated", async () => {
  const aliceDb = regularUserContext(USER_UID).firestore();
  const bobDb = regularUserContext(OTHER_UID, "bob@example.com").firestore();
  const now = new Date(Date.now() - 5000);

  // Profile
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).set({
      userId: USER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Reject self-assigned role field
  await assertFails(
    bobDb.collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(USER_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Favorites
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).collection("favorites").doc("pub_1").set({
      trackId: "pub_1",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(USER_UID).collection("favorites").get());
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("favorites").get());
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).collection("favorites").doc("pub_2").set({
      trackId: "wrong_id",
      createdAt: now,
    })
  );

  // Playlists
  const plRef = aliceDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1");
  await assertSucceeds(
    plRef.set({
      name: "Gece Sürüşü",
      description: "Sakin ritimler",
      trackIds: ["pub_1"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    plRef.update({
      trackIds: ["pub_1", "pub_2"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(USER_UID).collection("playlists").get());
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("playlists").get());
  await assertFails(bobDb.collection("users").doc(USER_UID).collection("playlists").doc("pl_1").delete());
});

test("Promo config: admin writes valid cadence settings, listeners get only", async () => {
  const adminDb = adminContext().firestore();
  const userDb = regularUserContext().firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("promo_config").doc("default").set({
      enabled: true,
      title: "Yeni Albüm Yayında",
      message: "Obsidian Sessions albümünü şimdi keşfet.",
      actionLabel: "İncele",
      actionUrl: "https://example.com/album",
      intervalTracks: 3,
      cooldownMinutes: 10,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject non-HTTPS actionUrl
  await assertFails(
    adminDb.collection("promo_config").doc("bad_url").set({
      enabled: true,
      title: "Test",
      message: "Msg",
      actionLabel: "Git",
      actionUrl: "http://insecure.example.com",
      intervalTracks: 5,
      cooldownMinutes: 0,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(userDb.collection("promo_config").doc("default").get());
  await assertFails(userDb.collection("promo_config").get());
  await assertFails(userDb.collection("promo_config").doc("default").update({ enabled: false }));
});

test("Admin lists and moderates users while owners update only telemetry", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = regularUserContext(USER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Alice creates profile with device telemetry
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).set({
      userId: USER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      accountType: "GOOGLE",
      deviceModel: "Samsung SM-S928B",
      deviceBrand: "samsung",
      androidVersion: "Android 15 (API 35)",
      appVersion: "1.0",
      networkType: "Wi-Fi",
      locale: "tr-TR",
      ipAddress: "203.0.113.10",
      sessionCount: 1,
      totalPlays: 0,
      blocked: false,
      adminNote: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot create herself as blocked or set adminNote
  await assertFails(
    regularUserContext(OTHER_UID, "bob@example.com").firestore().collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Bob",
      email: "bob@example.com",
      adminNote: "spoofed",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice updates telemetry
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).update({
      networkType: "Mobil Veri",
      sessionCount: 2,
      totalPlays: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Alice cannot modify blocked or adminNote
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).update({
      blocked: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all users and moderate blocked/adminNote
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(USER_UID).update({
      blocked: true,
      adminNote: "Test engeli",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Alice cannot self-unblock
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).update({
      blocked: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin cannot rewrite user's email directly
  await assertFails(
    adminDb.collection("users").doc(USER_UID).update({
      email: "hacked@example.com",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("App settings: admin writes theme & plugin controls, signed-in gets only", async () => {
  const adminDb = adminContext().firestore();
  const userDb = regularUserContext().firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("app_settings").doc("default").set({
      maintenanceMode: false,
      maintenanceMessage: "Kısa bakım çalışması yapılıyor.",
      allowGuestMode: true,
      allowDownloads: true,
      minAppVersion: "1.0",
      welcomeBanner: "Sonora'ya hoş geldiniz.",
      defaultThemeId: "gece_okyanusu",
      forceDefaultTheme: false,
      allowCustomThemes: true,
      allowPhotoBackgrounds: true,
      customPresetsJson: "[]",
      enableSleepTimer: true,
      enablePlaybackSpeed: true,
      enableEqualizer: true,
      enableVisualizer: true,
      enableSearchFilters: true,
      enableOfflineBadges: true,
      enableWelcomeBanner: true,
      enablePromoBanner: true,
      enableProfileStats: true,
      enableAutoplay: true,
      updatedBy: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field
  await assertFails(
    adminDb.collection("app_settings").doc("default").update({
      secretFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(userDb.collection("app_settings").doc("default").get());
  await assertFails(userDb.collection("app_settings").get());
  await assertFails(userDb.collection("app_settings").doc("default").update({ maintenanceMode: true }));
  await assertFails(userDb.collection("app_settings").doc("default").update({ defaultThemeId: "karbon_mono" }));
});

test("Audit logs: signed-in creates own immutable entry, only admin reads or deletes", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = regularUserContext(USER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      userId: USER_UID,
      displayName: "Alice",
      email: "alice@example.com",
      action: "LOGIN",
      details: "Google ile giriş yapıldı",
      deviceModel: "Pixel 9",
      ipAddress: "203.0.113.10",
      networkType: "Wi-Fi",
      createdAt: now,
    })
  );

  // Spoofed UID rejected
  await assertFails(
    aliceDb.collection("audit_logs").doc("log_spoof").set({
      userId: OTHER_UID,
      displayName: "Bob",
      action: "LOGIN",
      details: "Spoof",
      createdAt: now,
    })
  );

  // Regular user cannot read, list, update, or delete logs
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").get());
  await assertFails(aliceDb.collection("audit_logs").get());
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").update({ details: "tampered" }));
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").delete());

  // Admin can list and delete, but not update immutable logs
  await assertSucceeds(adminDb.collection("audit_logs").get());
  await assertFails(adminDb.collection("audit_logs").doc("log_1").update({ details: "edited" }));
  await assertSucceeds(adminDb.collection("audit_logs").doc("log_1").delete());
});

test("Registration workflow: owner submits PENDING, admin sets REVIEWING/APPROVED/REJECTED with note", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = regularUserContext(USER_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).set({
      userId: USER_UID,
      displayName: "Alice Yılmaz",
      firstName: "Alice",
      lastName: "Yılmaz",
      phone: "+905551112233",
      email: "alice@example.com",
      registrationStatus: "PENDING",
      registrationNote: "",
      lastActiveAtMs: Date.now() - 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner cannot self-approve
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).update({
      registrationStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner cannot write registrationNote
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).update({
      registrationNote: "Kendimi onayladım",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can update presence heartbeat
  await assertSucceeds(
    aliceDb.collection("users").doc(USER_UID).update({
      lastActiveAtMs: Date.now(),
      currentTrackTitle: "Gece Frekansı",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin moves to REVIEWING with note
  await assertSucceeds(
    adminDb.collection("users").doc(USER_UID).update({
      registrationStatus: "REVIEWING",
      registrationNote: "Kayıt bilgileriniz kontrol ediliyor.",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin approves
  await assertSucceeds(
    adminDb.collection("users").doc(USER_UID).update({
      registrationStatus: "APPROVED",
      registrationNote: "Hoş geldiniz!",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Already approved owner cannot reset registrationStatus back to PENDING
  await assertFails(
    aliceDb.collection("users").doc(USER_UID).update({
      registrationStatus: "PENDING",
      updatedAt: new Date(Date.now() - 20),
    })
  );
});

test("Notifications: admin sends single/broadcast/popup, users query own + ALL only", async () => {
  const adminDb = adminContext().firestore();
  const aliceDb = regularUserContext(USER_UID).firestore();
  const bobDb = regularUserContext(OTHER_UID, "bob@example.com").firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    adminDb.collection("notifications").doc("n_all").set({
      type: "POPUP",
      priority: "HIGH",
      title: "Yeni Güncelleme",
      body: "Arka plan oynatıcı yayında!",
      imageUrl: "",
      imageBase64: "data:image/jpeg;base64,/9j/4AAQ",
      actionLabel: "",
      actionUrl: "",
      targetAudience: "ALL",
      targetUserId: "ALL",
      targetUserName: "Tüm Kullanıcılar",
      autoEnhanced: true,
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );

  await assertSucceeds(
    adminDb.collection("notifications").doc("n_alice").set({
      type: "BIG",
      priority: "CRITICAL",
      title: "Özel Mesaj",
      body: "Hesap bilgileriniz doğrulandı.",
      targetAudience: "SINGLE",
      targetUserId: USER_UID,
      targetUserName: "Alice",
      createdBy: ADMIN_UID,
      createdAt: now,
    })
  );

  // Regular user cannot create or delete notifications
  await assertFails(
    aliceDb.collection("notifications").doc("n_evil").set({
      type: "STANDARD",
      priority: "NORMAL",
      title: "Fake",
      body: "Hack",
      targetAudience: "ALL",
      targetUserId: "ALL",
      createdBy: USER_UID,
      createdAt: now,
    })
  );
  await assertFails(aliceDb.collection("notifications").doc("n_all").delete());

  // Alice can read ALL + her own via whereIn
  await assertSucceeds(
    aliceDb.collection("notifications").where("targetUserId", "in", ["ALL", USER_UID]).get()
  );

  // Bob cannot read Alice's private notification
  await assertFails(bobDb.collection("notifications").doc("n_alice").get());
  await assertFails(bobDb.collection("notifications").get());

  // Admin can list all and delete
  await assertSucceeds(adminDb.collection("notifications").get());
  await assertSucceeds(adminDb.collection("notifications").doc("n_alice").delete());
});


