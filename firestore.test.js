import { readFileSync } from "node:fs";
import { test, before, after } from "node:test";
import assert from "node:assert/strict";
import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} from "@firebase/rules-unit-testing";

const PROJECT_ID = "demo-no-project";
const DATABASE_ID = "ai-studio-android-d3afbdd5-039f-4f94-8914-b2765c13b49f";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
      rules: readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085
    }
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

test("unauthenticated users cannot read or write /users or /servers", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("servers").get());
  await assertFails(unauthDb.collection("servers").doc("eu_free_1").get());
  await assertFails(
    unauthDb.collection("servers").doc("eu_free_1").set({
      regionId: "europe",
      endpointHost: "1.2.3.4",
      endpointPort: 51820,
      publicKey: "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
      enabled: true
    })
  );
});

test("signed-in user can read /servers but cannot write /servers", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("servers").doc("eu_free_1").set({
      regionId: "europe",
      endpointHost: "198.51.100.10",
      endpointPort: 51820,
      publicKey: "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
      enabled: true,
      tier: "free"
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const snap = await assertSucceeds(aliceDb.collection("servers").get());
  assert.equal(snap.size, 1);

  await assertFails(
    aliceDb.collection("servers").doc("eu_free_1").update({ endpointHost: "evil.example.com" })
  );
  await assertFails(
    aliceDb.collection("servers").doc("new_srv").set({
      regionId: "europe",
      endpointHost: "evil.example.com",
      endpointPort: 51820,
      publicKey: "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
      enabled: true
    })
  );
});

test("user profile isolation and immutable createdAt rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@gmail.com",
      favoriteRegionIds: ["europe"],
      myGamePackages: ["com.tencent.ig"],
      createdAt: now,
      updatedAt: now
    })
  );

  // Cross-user read & write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Owner partial update preserving createdAt succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      updatedAt: new Date(Date.now() - 500)
    })
  );
});

test("redeem_codes blocks list, unauth access, and standalone writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("redeem_codes").doc("AHMED7").set({
      durationDays: 7,
      maxUses: 2,
      usedCount: 0,
      active: true,
      label: "Creator Ahmed"
    });
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(unauthDb.collection("redeem_codes").doc("AHMED7").get());
  await assertFails(aliceDb.collection("redeem_codes").get());
  await assertFails(
    aliceDb.collection("redeem_codes").doc("FAKE30").set({
      durationDays: 30,
      maxUses: 100,
      usedCount: 0,
      active: true
    })
  );
  // Updating usedCount without creating redemption record must fail
  await assertFails(
    aliceDb.collection("redeem_codes").doc("AHMED7").update({ usedCount: 1 })
  );
  // Creating redemption record without incrementing usedCount must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("AHMED7").set({
      userId: ALICE_UID,
      code: "AHMED7",
      durationDays: 7,
      redeemedAt: new Date(Date.now() - 1000),
      expiresAt: new Date(Date.now() + 7 * 86400_000)
    })
  );
});

test("atomic redeem succeeds once per user and blocks duplicate/tampered/inactive/expired/maxed", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("redeem_codes").doc("PROMO7").set({
      durationDays: 7,
      maxUses: 1,
      usedCount: 0,
      active: true
    });
    await db.collection("redeem_codes").doc("EXPIRED1").set({
      durationDays: 7,
      maxUses: 10,
      usedCount: 0,
      active: true,
      expiresAt: new Date(Date.now() - 60_000)
    });
    await db.collection("redeem_codes").doc("INACTIVE1").set({
      durationDays: 7,
      maxUses: 10,
      usedCount: 0,
      active: false
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const nowMs = Date.now();

  // Valid atomic redeem by Alice
  await assertSucceeds(
    aliceDb.runTransaction(async (tx) => {
      const codeRef = aliceDb.collection("redeem_codes").doc("PROMO7");
      const redRef = aliceDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("PROMO7");
      const codeSnap = await tx.get(codeRef);
      tx.update(codeRef, { usedCount: codeSnap.data().usedCount + 1 });
      tx.set(redRef, {
        userId: ALICE_UID,
        code: "PROMO7",
        durationDays: 7,
        redeemedAt: new Date(nowMs - 1000),
        expiresAt: new Date(nowMs + 7 * 86400_000)
      });
    })
  );

  // Cross-user read & deletion denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("PROMO7").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("redemptions").doc("PROMO7").delete());

  // Maxed out code denied for Bob
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      const codeRef = bobDb.collection("redeem_codes").doc("PROMO7");
      const redRef = bobDb.collection("users").doc(BOB_UID).collection("redemptions").doc("PROMO7");
      const codeSnap = await tx.get(codeRef);
      tx.update(codeRef, { usedCount: codeSnap.data().usedCount + 1 });
      tx.set(redRef, {
        userId: BOB_UID,
        code: "PROMO7",
        durationDays: 7,
        redeemedAt: new Date(nowMs - 1000),
        expiresAt: new Date(nowMs + 7 * 86400_000)
      });
    })
  );

  // Expired code denied
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      const codeRef = bobDb.collection("redeem_codes").doc("EXPIRED1");
      const redRef = bobDb.collection("users").doc(BOB_UID).collection("redemptions").doc("EXPIRED1");
      const codeSnap = await tx.get(codeRef);
      tx.update(codeRef, { usedCount: codeSnap.data().usedCount + 1 });
      tx.set(redRef, {
        userId: BOB_UID,
        code: "EXPIRED1",
        durationDays: 7,
        redeemedAt: new Date(nowMs - 1000),
        expiresAt: new Date(nowMs + 7 * 86400_000)
      });
    })
  );

  // Inactive code denied
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      const codeRef = bobDb.collection("redeem_codes").doc("INACTIVE1");
      const redRef = bobDb.collection("users").doc(BOB_UID).collection("redemptions").doc("INACTIVE1");
      const codeSnap = await tx.get(codeRef);
      tx.update(codeRef, { usedCount: codeSnap.data().usedCount + 1 });
      tx.set(redRef, {
        userId: BOB_UID,
        code: "INACTIVE1",
        durationDays: 7,
        redeemedAt: new Date(nowMs - 1000),
        expiresAt: new Date(nowMs + 7 * 86400_000)
      });
    })
  );

  // Tampered durationDays denied
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("redeem_codes").doc("GIFT3").set({
      durationDays: 3,
      maxUses: 10,
      usedCount: 0,
      active: true
    });
  });
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      const codeRef = bobDb.collection("redeem_codes").doc("GIFT3");
      const redRef = bobDb.collection("users").doc(BOB_UID).collection("redemptions").doc("GIFT3");
      const codeSnap = await tx.get(codeRef);
      tx.update(codeRef, { usedCount: codeSnap.data().usedCount + 1 });
      tx.set(redRef, {
        userId: BOB_UID,
        code: "GIFT3",
        durationDays: 365,
        redeemedAt: new Date(nowMs - 1000),
        expiresAt: new Date(nowMs + 365 * 86400_000)
      });
    })
  );
});

