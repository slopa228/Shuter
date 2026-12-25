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
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPlayerCreatePayload(uid, nickname = "HeroOne") {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    nickname,
    skinColor: "#F1C27D",
    hairStyle: 1,
    hairColor: "#3D2314",
    outfitColor: "#00E5FF",
    coins: 250,
    level: 1,
    xp: 0,
    hpUpgrade: 0,
    speedUpgrade: 0,
    damageUpgrade: 0,
    defenseUpgrade: 0,
    equippedWeaponId: "rusty_pistol",
    equippedArmorId: "cloth_vest",
    totalKills: 0,
    bossKills: 0,
    chestsOpened: 0,
    role: "player",
    banned: false,
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write players or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("players").get());
  await assertFails(unauth.collection("players").doc(ALICE_UID).set(validPlayerCreatePayload(ALICE_UID)));
  await assertFails(unauth.collection("rooms").doc("ruins").collection("players").where("mapId", "==", "ruins").get());
});

test("Player registration validates starter coins, role, and forbids admin spoofing", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid create
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerCreatePayload(ALICE_UID)));

  // Reject self-assigned admin role
  await assertFails(
    aliceDb.collection("players").doc("spoof_1").set({
      ...validPlayerCreatePayload("spoof_1"),
      role: "admin",
    })
  );

  // Reject cheated starting coins
  await assertFails(
    aliceDb.collection("players").doc(BOB_UID).set({
      ...validPlayerCreatePayload(BOB_UID),
      coins: 99999,
    })
  );
});

test("Player cannot list all accounts, modify role, or cheat coins; can customize appearance and earn bounded reward", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerCreatePayload(ALICE_UID)));

  // Non-admin cannot list players
  await assertFails(aliceDb.collection("players").get());

  // Valid customization update
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      nickname: "PixelAce",
      outfitColor: "#FFB800",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid bounded reward (+120 coins)
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      coins: 370,
      xp: 80,
      totalKills: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject huge coin cheat (+5000)
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      coins: 5370,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Reject role escalation
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Admin verified by email_verified=true can list players, adjust coins, and write audit logs; spoofed unverified email denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerCreatePayload(ALICE_UID)));

  // Spoofed unverified admin email MUST fail
  const spoofAdmin = testEnv
    .authenticatedContext(BOB_UID, { email: "ognenuidrakon@gmail.com", email_verified: false })
    .firestore();
  await assertFails(spoofAdmin.collection("players").get());
  await assertFails(
    spoofAdmin.collection("players").doc(ALICE_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Verified admin succeeds
  const realAdmin = testEnv
    .authenticatedContext(ADMIN_UID, { email: "ognenuidrakon@gmail.com", email_verified: true })
    .firestore();
  await assertSucceeds(realAdmin.collection("players").get());
  await assertSucceeds(
    realAdmin.collection("players").doc(ALICE_UID).update({
      coins: 1250,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    realAdmin.collection("admin_logs").doc("log_1").set({
      adminUid: ADMIN_UID,
      targetUserId: ALICE_UID,
      targetNickname: "HeroOne",
      deltaCoins: 1000,
      reason: "Tournament prize",
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Real-time room presence enforces mapId filter and ownership on writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("ruins").collection("players").doc(ALICE_UID).set({
      userId: ALICE_UID,
      mapId: "ruins",
      nickname: "Alice",
      x: 320,
      y: 240,
      aimAngle: 0.5,
      hp: 100,
      maxHp: 100,
      armor: 25,
      maxArmor: 25,
      weaponId: "rusty_pistol",
      skinColor: "#F1C27D",
      hairStyle: 1,
      hairColor: "#222222",
      outfitColor: "#00E5FF",
      shooting: false,
      alive: true,
      level: 1,
      kills: 0,
      updatedAt: now,
    })
  );

  // Filtered query succeeds for Bob
  await assertSucceeds(
    bobDb.collection("rooms").doc("ruins").collection("players").where("mapId", "==", "ruins").get()
  );

  // Unfiltered list fails
  await assertFails(bobDb.collection("rooms").doc("ruins").collection("players").get());

  // Bob cannot overwrite Alice's presence
  await assertFails(
    bobDb.collection("rooms").doc("ruins").collection("players").doc(ALICE_UID).update({
      x: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Shared chests and inventory subcollection work with strict ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice inventory CRUD
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).collection("inventory").doc("inv_1").set({
      userId: ALICE_UID,
      itemDefId: "plasma_rifle",
      name: "Плазменная винтовка",
      category: "WEAPON",
      rarity: "EPIC",
      damage: 34,
      defense: 0,
      bonusHp: 0,
      quantity: 1,
      equipped: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice inventory
  await assertFails(bobDb.collection("players").doc(ALICE_UID).collection("inventory").get());

  // Shared chest create & open
  await assertSucceeds(
    aliceDb.collection("rooms").doc("ruins").collection("chests").doc("chest_1").set({
      mapId: "ruins",
      x: 500,
      y: 500,
      tier: "GOLD",
      opened: false,
      openedBy: "",
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("ruins").collection("chests").doc("chest_1").update({
      opened: true,
      openedBy: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Room events, PvP hits, and admin audit logs allow descending createdAt queries", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "ognenuidrakon@gmail.com", email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("ruins").collection("events").doc("ev_1").set({
      mapId: "ruins",
      userId: ALICE_UID,
      nickname: "Alice",
      eventType: "CHAT",
      x: 320,
      y: 240,
      angle: 0,
      weaponId: "rusty_pistol",
      message: "Alice: Привет!",
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("ruins").collection("events")
      .orderBy("createdAt", "desc")
      .limit(35)
      .get()
  );

  await assertSucceeds(
    aliceDb.collection("pvp_rooms").doc("1234").collection("hits").doc("h_1").set({
      senderUid: ALICE_UID,
      targetUid: BOB_UID,
      eventType: "HIT",
      damage: 25,
      shotX: 200,
      shotY: 500,
      shotAngle: 0,
      createdAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("pvp_rooms").doc("1234").collection("hits")
      .orderBy("createdAt", "desc")
      .limit(30)
      .get()
  );

  await assertSucceeds(
    adminDb.collection("admin_logs").doc("log_ban_1").set({
      adminUid: ADMIN_UID,
      targetUserId: BOB_UID,
      targetNickname: "Bob",
      deltaCoins: 0,
      reason: "Блокировка аккаунта",
      createdAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("admin_logs").orderBy("createdAt", "desc").limit(50).get()
  );
  await assertFails(
    aliceDb.collection("admin_logs").orderBy("createdAt", "desc").limit(50).get()
  );
});

