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

function sampleAsset(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    name: "MacBook Pro 14",
    brand: "Apple",
    model: "M3 Pro",
    serialNumber: "C02XYZ123",
    category: "GADGET",
    location: "Home Office",
    purchasePrice: 1999.0,
    currentValue: 1650.0,
    annualDepreciationPct: 18.0,
    purchaseDateMillis: 1700000000000,
    warrantyExpiryMillis: 1790000000000,
    condition: "MINT",
    status: "ACTIVE",
    checkFrequency: "DAILY",
    notes: "Primary laptop",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any AssetPulse collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/assets`).get());
  await assertFails(
    unauthDb.doc(`users/${ALICE_UID}/assets/asset_1`).set(sampleAsset(ALICE_UID))
  );
  await assertFails(unauthDb.doc(`users/${ALICE_UID}`).get());
});

test("Owner can create, update, check-in, revalue, and list assets", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const assetRef = aliceDb.doc(`users/${ALICE_UID}/assets/asset_1`);

  await assertSucceeds(assetRef.set(sampleAsset(ALICE_UID)));
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/assets`).get());

  // Partial update: Daily check-in
  await assertSucceeds(
    assetRef.update({
      lastCheckedDateKey: "2026-12-22",
      lastCheckStatus: "OK",
      lastCheckedAt: new Date(Date.now() - 1000),
      condition: "GOOD",
      location: "Home Office",
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Partial update: Revaluation
  await assertSucceeds(
    assetRef.update({
      currentValue: 1580.0,
      annualDepreciationPct: 20.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field & @DocumentId 'id' injection
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/assets/asset_2`).set(
      sampleAsset(ALICE_UID, { id: "asset_2" })
    )
  );
  await assertFails(
    assetRef.update({
      ghostFlag: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject immutable createdAt mutation
  await assertFails(
    assetRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation blocks reading or mutating another user's assets", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${BOB_UID}/assets/bob_asset`).set(sampleAsset(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.doc(`users/${BOB_UID}/assets/bob_asset`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/assets`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/assets/bob_asset`).update({
      currentValue: 1.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Check-ins and valuations require existing parent asset and are immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const assetRef = aliceDb.doc(`users/${ALICE_UID}/assets/asset_1`);
  await assertSucceeds(assetRef.set(sampleAsset(ALICE_UID)));

  const now = new Date(Date.now() - 1000);
  const checkInRef = aliceDb.doc(`users/${ALICE_UID}/check_ins/ci_1`);
  await assertSucceeds(
    checkInRef.set({
      userId: ALICE_UID,
      assetId: "asset_1",
      assetName: "MacBook Pro 14",
      dateKey: "2026-12-22",
      outcome: "OK",
      condition: "MINT",
      location: "Home Office",
      note: "Checked battery and screen",
      createdAt: now,
    })
  );
  await assertFails(checkInRef.update({ outcome: "MISSING" }));
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/check_ins/ci_orphan`).set({
      userId: ALICE_UID,
      assetId: "missing_asset",
      assetName: "Ghost",
      dateKey: "2026-12-22",
      outcome: "OK",
      condition: "MINT",
      createdAt: now,
    })
  );

  const valRef = aliceDb.doc(`users/${ALICE_UID}/valuations/val_1`);
  await assertSucceeds(
    valRef.set({
      userId: ALICE_UID,
      assetId: "asset_1",
      assetName: "MacBook Pro 14",
      value: 1650.0,
      previousValue: 1999.0,
      source: "MANUAL",
      recordedDateKey: "2026-12-22",
      note: "Market check",
      createdAt: now,
    })
  );
  await assertFails(valRef.update({ value: 2000.0 }));
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/valuations/val_future`).set({
      userId: ALICE_UID,
      assetId: "asset_1",
      assetName: "MacBook Pro 14",
      value: 1600.0,
      previousValue: 1650.0,
      source: "MANUAL",
      recordedDateKey: "2026-12-22",
      createdAt: new Date(Date.now() + 60000),
    })
  );
});

test("User profile enforces allowed currency enum and blocks list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      displayName: "Alice",
      currencyCode: "USD",
      dailyGoalPercent: 80,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}`).update({
      currencyCode: "BTC",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
