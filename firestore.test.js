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
