const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_vip_001";
const BOB_UID = "bob_vip_002";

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

function validSignalPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    issueNumber: "20261216100010512",
    gameMode: "WINGO_1M",
    predictedSize: "BIG",
    targetNumbers: [7, 9],
    confidence: 88,
    patternSync: "ZIG-ZAG + DELTA PIVOT",
    deltaScore: 2.4,
    aiInsight: "Strong upper-band pivot after 3-step zig-zag alternation.",
    outcome: "PENDING",
    createdAt: now,
    updatedAt: now,
  };
}

function validDrawPayload(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    issueNumber: "20261216100010511",
    gameMode: "WINGO_1M",
    digit: 7,
    sizeLabel: "BIG",
    colorLabel: "GREEN",
    source: "API_LIVE",
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated user cannot read or write signals or draws", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/signals`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/signals`).doc("sig_1").set(validSignalPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/draws`).doc("draw_1").set(validDrawPayload(ALICE_UID))
  );
});

test("Owner can create, list, resolve PENDING signal, and delete; terminal signal cannot be mutated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Create PENDING signal (no @DocumentId 'id' field)
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_1").set(validSignalPayload(ALICE_UID, created))
  );

  // List subcollection
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/signals`).orderBy("createdAt", "desc").get()
  );

  // Resolve PENDING -> JACKPOT
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_1").update({
      actualNumber: 7,
      outcome: "JACKPOT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: cannot update after resolution
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_1").update({
      actualNumber: 2,
      outcome: "MISS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can delete
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_1").delete()
  );
});

test("Rejects shadow fields, @DocumentId id injection, future timestamps, and out-of-range values", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Reject ghost field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_ghost").set({
      ...validSignalPayload(ALICE_UID),
      isAdmin: true,
    })
  );

  // Reject 'id' field
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_id").set({
      ...validSignalPayload(ALICE_UID),
      id: "sig_id",
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_future").set(
      validSignalPayload(ALICE_UID, new Date(Date.now() + 60000))
    )
  );

  // Reject invalid targetNumbers digit > 9
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/signals`).doc("sig_bad_num").set({
      ...validSignalPayload(ALICE_UID),
      targetNumbers: [12],
    })
  );
});

test("Cross-user isolation: Bob cannot read, write, update, or delete Alice's records", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection(`users/${ALICE_UID}/signals`).doc("alice_sig").set(validSignalPayload(ALICE_UID));
    await db.collection(`users/${ALICE_UID}/draws`).doc("alice_draw").set(validDrawPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection(`users/${ALICE_UID}/signals`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/signals`).doc("alice_sig").get());
  await assertFails(
    bobDb.collection(`users/${ALICE_UID}/signals`).doc("alice_sig").update({
      outcome: "WIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection(`users/${ALICE_UID}/signals`).doc("alice_sig").delete());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/draws`).doc("alice_draw").get());
});

test("Owner can create, list, and delete draws", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/draws`).doc("draw_1").set(validDrawPayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/draws`).orderBy("createdAt", "desc").get()
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/draws`).doc("draw_1").delete()
  );
});
