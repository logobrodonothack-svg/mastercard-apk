const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validUserPayload(uid, ts) {
  return {
    userId: uid,
    activeAccountId: "primary",
    fullName: "Alice Creator",
    email: "alice@example.com",
    handle: "@alice",
    avatarPreset: "MASTERCARD_EMBLEM",
    verified: true,
    pushNotificationsEnabled: true,
    notificationSound: "Carol of the Bells (Instrumental)",
    autoplayShorts: true,
    profileCompleted: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCreatorAccount(uid, ts) {
  return {
    userId: uid,
    fullName: "Alice Studio",
    email: "studio@example.com",
    handle: "@alicestudio",
    bio: "Creating Shorts and Photos",
    avatarPreset: "OBSIDIAN_GOLD",
    verified: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPostPayload(uid, channelId, mediaType, ts) {
  return {
    userId: uid,
    channelId,
    authorName: "Alice Creator",
    authorHandle: "@alice",
    authorAvatarPreset: "MASTERCARD_EMBLEM",
    authorVerified: true,
    mediaType,
    title: "Evening City Walk",
    caption: "Shot on mobile",
    durationSeconds: mediaType === "PHOTO" ? 0 : 18,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("posts").get());
  await assertFails(unauthDb.collection("channels").get());
  await assertFails(unauthDb.collection("musicTracks").get());
  await assertFails(
    unauthDb.collection("posts").doc("post_1").set(validPostPayload(ALICE_UID, "ch_1", "PHOTO", ts))
  );
});

test("User private data (accounts, notifications, threads) enforces owner-only isolation", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("alt_1").set(validCreatorAccount(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notifications").doc("n_1").set({
      userId: ALICE_UID,
      title: "New Comment",
      body: "Someone commented on your Short",
      notifType: "COMMENT",
      read: false,
      soundName: "Carol of the Bells (Instrumental)",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("threads").doc("t_1").set({
      userId: ALICE_UID,
      peerName: "MasterCard Support",
      peerHandle: "@mastercard",
      peerAvatarPreset: "MASTERCARD_EMBLEM",
      peerVerified: true,
      lastMessage: "Welcome!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notifications").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("threads").get());
});

test("Posts and comments allow authenticated reading and owner-scoped mutations", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set(validPostPayload(ALICE_UID, "ch_alice", "VIDEO", ts))
  );
  await assertSucceeds(bobDb.collection("posts").get());
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({ title: "Hacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  await assertSucceeds(
    bobDb.collection("posts").doc("post_1").collection("comments").doc("c_1").set({
      userId: BOB_UID,
      targetId: "post_1",
      authorName: "Bob",
      authorHandle: "@bob",
      authorAvatarPreset: "VERMILION_PULSE",
      authorVerified: true,
      text: "Awesome video!",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("posts").doc("post_1").collection("comments").doc("c_2").set({
      userId: BOB_UID,
      targetId: "post_1",
      authorName: "Spoof",
      authorHandle: "@spoof",
      authorAvatarPreset: "MASTERCARD_EMBLEM",
      authorVerified: false,
      text: "Spoofed",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Channel profile, connected social accounts, and comments enforce ownership", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_alice").set({
      userId: ALICE_UID,
      accountId: "primary",
      displayName: "Alice Official",
      handle: "@alice",
      bio: "Videos, Music & Photos",
      avatarPreset: "MASTERCARD_EMBLEM",
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Connect YouTube / TikTok / Facebook / Instagram / Threads accounts on channel
  for (const [platform, url] of [
    ["YOUTUBE", "https://www.youtube.com/@alice"],
    ["TIKTOK", "https://www.tiktok.com/@alice"],
    ["FACEBOOK", "https://www.facebook.com/alice"],
    ["INSTAGRAM", "https://www.instagram.com/alice"],
    ["THREADS", "https://www.threads.net/@alice"],
  ]) {
    await assertSucceeds(
      aliceDb.collection("channels").doc("ch_alice").collection("connectedAccounts").doc(platform).set({
        userId: ALICE_UID,
        channelId: "ch_alice",
        platform,
        accountHandle: "@alice",
        profileUrl: url,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  }

  // Bob can read connected social accounts on public channel, but cannot modify or delete them
  await assertSucceeds(
    bobDb.collection("channels").doc("ch_alice").collection("connectedAccounts").get()
  );
  await assertFails(
    bobDb.collection("channels").doc("ch_alice").collection("connectedAccounts").doc("YOUTUBE").delete()
  );
  await assertFails(
    aliceDb.collection("channels").doc("ch_alice").collection("connectedAccounts").doc("INVALID").set({
      userId: ALICE_UID,
      channelId: "ch_alice",
      platform: "INVALID",
      accountHandle: "@alice",
      profileUrl: "https://example.com/@alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("channels").doc("ch_alice").collection("comments").doc("cc_1").set({
      userId: BOB_UID,
      targetId: "ch_alice",
      authorName: "Bob",
      authorHandle: "@bob",
      authorAvatarPreset: "OBSIDIAN_GOLD",
      authorVerified: true,
      text: "Love this channel!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("channels").doc("ch_alice").delete());
});

test("Uploaded MP3 music tracks with cover image and MUSIC posts pass rules", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("musicTracks").doc("mp3_1").set({
      userId: ALICE_UID,
      channelId: "ch_alice",
      title: "Midnight Groove",
      artist: "Alice Studio",
      coverImageData: "data:image/jpeg;base64,/9j/4AAQ",
      localAudioPath: "/data/user/0/com.example/files/uploads/midnight.mp3",
      fileName: "midnight.mp3",
      durationSeconds: 185,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(bobDb.collection("musicTracks").get());
  await assertFails(bobDb.collection("musicTracks").doc("mp3_1").delete());

  await assertSucceeds(
    aliceDb.collection("posts").doc("post_music_1").set({
      ...validPostPayload(ALICE_UID, "ch_alice", "MUSIC", ts),
      thumbnailData: "data:image/jpeg;base64,/9j/4AAQ",
      localMediaPath: "/data/user/0/com.example/files/uploads/midnight.mp3",
      durationSeconds: 185,
      musicId: "mp3_1",
      musicTitle: "Midnight Groove",
      musicArtist: "Alice Studio",
    })
  );
});

test("Posts with music and Messages with music or caption media pass rules and isolate ownership", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("posts").doc("short_apt").set({
      ...validPostPayload(ALICE_UID, "ch_alice", "SHORT", ts),
      musicId: "apt_rose_bruno",
      musicTitle: "APT.",
      musicArtist: "ROSÉ & Bruno Mars",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("threads").doc("t_music").set({
      userId: ALICE_UID,
      peerName: "ROSÉ & Bruno Studio",
      peerHandle: "@aptstudio",
      peerAvatarPreset: "MASTERCARD_EMBLEM",
      peerVerified: true,
      lastMessage: "🎵 ROSÉ & Bruno Mars - APT.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("threads").doc("t_music")
      .collection("messages").doc("m_music").set({
        userId: ALICE_UID,
        threadId: "t_music",
        senderName: "Alice Creator",
        text: "Check out this track!",
        musicId: "apt_rose_bruno",
        musicTitle: "APT.",
        musicArtist: "ROSÉ & Bruno Mars",
        outgoing: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("threads").doc("t_music")
      .collection("messages").doc("m_media").set({
        userId: ALICE_UID,
        threadId: "t_music",
        senderName: "Alice Creator",
        text: "Behind the scenes caption",
        mediaType: "PHOTO",
        mediaData: "data:image/jpeg;base64,/9j/4AAQ",
        outgoing: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("threads").doc("t_music")
      .collection("messages").doc("m_music").get()
  );
});

test("100-item Carousel posts with mentions/hashtags and owner activity batch deletes pass rules", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const slideTypes100 = Array.from({ length: 100 }, (_, i) => (i % 5 === 0 ? "VIDEO" : "PHOTO"));
  const slidePaths100 = Array.from({ length: 100 }, (_, i) => `/data/user/0/com.example/files/uploads/item_${i}`);

  await assertSucceeds(
    aliceDb.collection("posts").doc("carousel_100").set({
      ...validPostPayload(ALICE_UID, "ch_alice", "PHOTO", ts),
      title: "Gallery @mastercard #travel #cityscape",
      caption: "Featuring @alicestudio #photography #2026",
      slideMediaTypes: slideTypes100,
      slideLocalPaths: slidePaths100,
      hashtags: ["#travel", "#cityscape", "#photography", "#2026"],
      mentions: ["@mastercard", "@alicestudio"],
    })
  );

  // Exceeding 100 carousel items must fail rules
  const slideTypes101 = Array.from({ length: 101 }, () => "PHOTO");
  const slidePaths101 = Array.from({ length: 101 }, (_, i) => `/tmp/item_${i}`);
  await assertFails(
    aliceDb.collection("posts").doc("carousel_101").set({
      ...validPostPayload(ALICE_UID, "ch_alice", "PHOTO", ts),
      slideMediaTypes: slideTypes101,
      slideLocalPaths: slidePaths101,
    })
  );

  // Mismatched slide array lengths must fail rules
  await assertFails(
    aliceDb.collection("posts").doc("carousel_mismatch").set({
      ...validPostPayload(ALICE_UID, "ch_alice", "PHOTO", ts),
      slideMediaTypes: ["PHOTO", "VIDEO"],
      slideLocalPaths: ["/tmp/only_one"],
    })
  );

  // Owner can delete in Your Activity, non-owner cannot
  await assertFails(bobDb.collection("posts").doc("carousel_100").delete());
  await assertSucceeds(aliceDb.collection("posts").doc("carousel_100").delete());
});

test("Search history enforces owner isolation and MasterCard App & Account delete succeed for owner only", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("alt_1").set(validCreatorAccount(ALICE_UID, ts))
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("searchHistory").doc("q_1").set({
      userId: ALICE_UID,
      query: "Play workout music",
      searchMode: "VOICE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-owner cannot read or delete search history or user account
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("searchHistory").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("accounts").doc("alt_1").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Owner can delete searchHistory, accounts, and MasterCard App root doc
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("searchHistory").doc("q_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("alt_1").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Channel coverImageData updates and DeviceSession log out enforce owner-only access", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_cover").set({
      userId: ALICE_UID,
      accountId: "primary",
      displayName: "Alice Studio",
      handle: "@alicestudio",
      bio: "Channel with banner",
      avatarPreset: "MASTERCARD_EMBLEM",
      coverImageData: "data:image/jpeg;base64,/9j/4AAQ",
      verified: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("channels").doc("ch_cover").update({
      coverImageData: "data:image/jpeg;base64,updated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_pixel").set({
      userId: ALICE_UID,
      deviceName: "Google Pixel",
      deviceModel: "Pixel 9",
      platformVersion: "Android 15",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("devices").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_pixel").update({
      status: "LOGGED_OUT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_pixel").update({
      status: "LOGGED_OUT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("devices").doc("dev_pixel").delete()
  );
});

test("Scheduled uploads enforce owner isolation and status transitions", async () => {
  const ts = new Date(Date.now() - 5000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const scheduleAt = Date.now() + 86400000;

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").doc("sched_1").set({
      userId: ALICE_UID,
      mediaType: "SHORT",
      title: "Ramzan Special Short",
      caption: "Scheduled greeting #ramzan",
      scheduledAtMillis: scheduleAt,
      status: "SCHEDULED",
      durationSeconds: 30,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").doc("sched_1").update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").doc("sched_bad").set({
      userId: ALICE_UID,
      mediaType: "SHORT",
      title: "Bad status",
      caption: "",
      scheduledAtMillis: scheduleAt,
      status: "INVALID",
      durationSeconds: 15,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").doc("sched_1").update({
      status: "PUBLISHED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scheduledUploads").doc("sched_1").delete()
  );
});
