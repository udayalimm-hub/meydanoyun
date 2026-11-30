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

function buildValidProfile(uid, ts) {
  return {
    userId: uid,
    username: "oyuncu_ali",
    displayName: "Ali",
    eloRating: 1000,
    level: 1,
    xp: 0,
    totalMatches: 0,
    wins: 0,
    losses: 0,
    draws: 0,
    winStreak: 0,
    bestWinStreak: 0,
    totalScore: 0,
    avgAccuracy: 0.0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated users cannot read or write profiles, leaderboard, or chat", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, past))
  );
  await assertFails(
    unauthDb.collection("leaderboard").where("eloRating", ">=", 0).get()
  );
  await assertFails(
    unauthDb.collection("chat_channels").doc("global").collection("messages").get()
  );
});

test("Owner can create and partially update profile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Valid create (no @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, past))
  );

  // Valid partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      eloRating: 1016,
      wins: 1,
      totalMatches: 1,
      winStreak: 1,
      bestWinStreak: 1,
      totalScore: 140,
      fastestWinSec: 28,
      avgAccuracy: 92.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject tampering createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject Bob reading or writing Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hack",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Matches and friends subcollections enforce owner isolation and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set({
      userId: ALICE_UID,
      gameType: "kelime_duellosu",
      score: 140,
      won: true,
      draw: false,
      durationSec: 32,
      accuracy: 92,
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("matches").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc("f_1").set({
      userId: ALICE_UID,
      friendUsername: "zeynep_tr",
      friendDisplayName: "Zeynep",
      eloRating: 1120,
      status: "accepted",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );
});

test("Leaderboard enforces filtered query alignment and owner-only writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "oyuncu_ali",
      displayName: "Ali",
      eloRating: 1050,
      weeklyScore: 220,
      wins: 2,
      totalMatches: 3,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob cannot overwrite Alice's leaderboard doc
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      eloRating: 9999,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Filtered query succeeds, unfiltered query fails
  await assertSucceeds(
    bobDb.collection("leaderboard").where("eloRating", ">=", 0).get()
  );
  await assertFails(bobDb.collection("leaderboard").get());
});

test("Chat channels enforce valid channel IDs and sender identity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("chat_channels")
      .doc("global")
      .collection("messages")
      .doc("msg_1")
      .set({
        channel: "global",
        senderId: ALICE_UID,
        senderName: "Ali",
        content: "Herkese iyi oyunlar!",
        createdAt: past,
      })
  );

  // Spoofed senderId fails
  await assertFails(
    aliceDb
      .collection("chat_channels")
      .doc("global")
      .collection("messages")
      .doc("msg_2")
      .set({
        channel: "global",
        senderId: BOB_UID,
        senderName: "Bob",
        content: "Sahte mesaj",
        createdAt: past,
      })
  );

  // Unknown channel fails
  await assertFails(
    aliceDb
      .collection("chat_channels")
      .doc("secret_admin")
      .collection("messages")
      .doc("msg_3")
      .set({
        channel: "secret_admin",
        senderId: ALICE_UID,
        senderName: "Ali",
        content: "Test",
        createdAt: past,
      })
  );
});

test("Game rooms allow authenticated creation, filtered listing, joining, and host-only delete", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  // Alice creates an active waiting room
  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("room_1").set({
      hostId: ALICE_UID,
      hostName: "Ali",
      roomTitle: "Hızlı Kelime Düellosu",
      gameType: "kelime_duellosu",
      status: "waiting",
      maxPlayers: 2,
      playerIds: [ALICE_UID],
      playerNames: ["Ali"],
      createdAt: past,
      updatedAt: past,
    })
  );

  // Unauthenticated cannot list rooms
  await assertFails(
    unauthDb.collection("game_rooms").where("status", "in", ["waiting", "active"]).get()
  );

  // Authenticated filtered list succeeds, unfiltered list fails
  await assertSucceeds(
    bobDb.collection("game_rooms").where("status", "in", ["waiting", "active"]).get()
  );
  await assertFails(bobDb.collection("game_rooms").get());

  // Bob joins Alice's waiting room
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("room_1").update({
      playerIds: [ALICE_UID, BOB_UID],
      playerNames: ["Ali", "Bob"],
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot delete Alice's room; Alice can
  await assertFails(bobDb.collection("game_rooms").doc("room_1").delete());
  await assertSucceeds(aliceDb.collection("game_rooms").doc("room_1").delete());
});

test("Player directory supports bounded email search and owner-only presence updates", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("player_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      username: "oyuncu_ali",
      displayName: "Ali",
      eloRating: 1050,
      online: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob can search Alice by email with limit <= 30
  await assertSucceeds(
    bobDb
      .collection("player_directory")
      .where("email", "==", "alice@example.com")
      .limit(5)
      .get()
  );

  // Unbounded list without limit <= 30 fails; unauthenticated fails
  await assertFails(bobDb.collection("player_directory").get());
  await assertFails(
    unauthDb.collection("player_directory").where("email", "==", "alice@example.com").limit(5).get()
  );

  // Bob cannot spoof Alice's online status
  await assertFails(
    bobDb.collection("player_directory").doc(ALICE_UID).update({
      online: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Top-level friends collection enforces participant scoping and recipient-only accept", async () => {
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);
  const friendshipId = [ALICE_UID, BOB_UID].sort().join("_");

  // Alice sends a friend request to Bob
  await assertSucceeds(
    aliceDb.collection("friends").doc(friendshipId).set({
      participants: [ALICE_UID, BOB_UID].sort(),
      requesterId: ALICE_UID,
      requesterEmail: "alice@example.com",
      requesterName: "Ali",
      recipientId: BOB_UID,
      recipientEmail: "bob@example.com",
      recipientName: "Bob",
      status: "pending",
      requesterElo: 1050,
      recipientElo: 1100,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot self-accept her own outgoing request
  await assertFails(
    aliceDb.collection("friends").doc(friendshipId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot read Alice-Bob friendship
  await assertFails(
    charlieDb.collection("friends").where("participants", "array-contains", ALICE_UID).get()
  );

  // Bob queries his friendships and accepts the request
  await assertSucceeds(
    bobDb.collection("friends").where("participants", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("friends").doc(friendshipId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Either participant can remove friendship
  await assertSucceeds(aliceDb.collection("friends").doc(friendshipId).delete());
});

test("User cannot self-elevate to kurucu without valid redeem digest and can fetch last 10 matches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(buildValidProfile(ALICE_UID, past))
  );

  // Spoofed kurucu promotion without valid digest fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "kurucu",
      redeemDigest: "0".repeat(64),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Valid digest promotes to kurucu
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "kurucu",
      redeemDigest: "7b371fb3ed9d0c4935da3ece9b24ed6fd362202f866b577b64acf56bd3106520",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Last 10 matches query works
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .orderBy("createdAt", "desc")
      .limit(10)
      .get()
  );
});

test("Expanded arena game types are accepted in matches and game_rooms while unknown types fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_math").set({
      userId: ALICE_UID,
      gameType: "hizli_matematik",
      score: 320,
      won: true,
      draw: false,
      durationSec: 45,
      accuracy: 95,
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("room_xox").set({
      hostId: ALICE_UID,
      hostName: "Ali",
      roomTitle: "XOX Turnuvası",
      gameType: "xox_arena",
      status: "waiting",
      maxPlayers: 2,
      playerIds: [ALICE_UID],
      playerNames: ["Ali"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_bad").set({
      userId: ALICE_UID,
      gameType: "unknown_game",
      score: 100,
      won: true,
      draw: false,
      durationSec: 30,
      accuracy: 100,
      createdAt: past,
    })
  );
});

test("Real-time notifications enforce friendship verification, recipient isolation, and read-only updates", async () => {
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);
  const friendshipId = [ALICE_UID, BOB_UID].sort().join("_");

  // Batch create friend request + friend_request notification atomically
  const batch = aliceDb.batch();
  batch.set(aliceDb.collection("friends").doc(friendshipId), {
    participants: [ALICE_UID, BOB_UID].sort(),
    requesterId: ALICE_UID,
    requesterEmail: "alice@example.com",
    requesterName: "Ali",
    recipientId: BOB_UID,
    recipientEmail: "bob@example.com",
    recipientName: "Bob",
    status: "pending",
    requesterElo: 1050,
    recipientElo: 1100,
    createdAt: past,
    updatedAt: past,
  });
  batch.set(aliceDb.collection("notifications").doc("notif_fr_1"), {
    recipientId: BOB_UID,
    senderId: ALICE_UID,
    senderName: "Ali",
    type: "friend_request",
    title: "Yeni Arkadaşlık İsteği",
    body: "Ali sana arkadaşlık isteği gönderdi.",
    friendshipId,
    referenceId: friendshipId,
    read: false,
    createdAt: past,
    updatedAt: past,
  });
  await assertSucceeds(batch.commit());

  // Stranger Charlie cannot send spoofed game_started or friend_request notification to Bob without friendship
  await assertFails(
    charlieDb.collection("notifications").doc("notif_spam").set({
      recipientId: BOB_UID,
      senderId: "charlie_789",
      senderName: "Charlie",
      type: "game_started",
      title: "Oyun Başladı",
      body: "Spam",
      friendshipId,
      gameType: "xox_arena",
      referenceId: "room_1",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot send game_started notification before friendship is accepted
  await assertFails(
    aliceDb.collection("notifications").doc("notif_premature_game").set({
      recipientId: BOB_UID,
      senderId: ALICE_UID,
      senderName: "Ali",
      type: "game_started",
      title: "Arkadaşın Oyuna Başladı",
      body: "Ali XOX Arena oyununu başlattı.",
      friendshipId,
      gameType: "xox_arena",
      referenceId: "room_1",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Bob accepts friendship
  await assertSucceeds(
    bobDb.collection("friends").doc(friendshipId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Alice can notify accepted friend Bob when starting a new game
  await assertSucceeds(
    aliceDb.collection("notifications").doc("notif_game_1").set({
      recipientId: BOB_UID,
      senderId: ALICE_UID,
      senderName: "Ali",
      type: "game_started",
      title: "Arkadaşın Oyuna Başladı",
      body: "Ali XOX Arena oyununu başlattı!",
      friendshipId,
      gameType: "xox_arena",
      referenceId: "room_1",
      read: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot list Bob's notifications; Bob can list his own
  await assertFails(
    aliceDb.collection("notifications").where("recipientId", "==", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb.collection("notifications").where("recipientId", "==", BOB_UID).get()
  );

  // Bob can mark notification as read, but cannot alter title/sender
  await assertSucceeds(
    bobDb.collection("notifications").doc("notif_game_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(
    bobDb.collection("notifications").doc("notif_game_1").update({
      title: "Tampered",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Alice cannot delete Bob's notification; Bob can delete his own
  await assertFails(aliceDb.collection("notifications").doc("notif_game_1").delete());
  await assertSucceeds(bobDb.collection("notifications").doc("notif_game_1").delete());
});

test("Matches support opponentName and querying the last 3 completed results", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_opp_1").set({
      userId: ALICE_UID,
      gameType: "kelime_duellosu",
      score: 210,
      won: true,
      draw: false,
      durationSec: 25,
      accuracy: 96,
      opponentName: "Zeynep",
      createdAt: past,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_opp_bad").set({
      userId: ALICE_UID,
      gameType: "kelime_duellosu",
      score: 210,
      won: true,
      draw: false,
      durationSec: 25,
      accuracy: 96,
      opponentName: "A".repeat(60),
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("matches")
      .orderBy("createdAt", "desc")
      .limit(3)
      .get()
  );
});



