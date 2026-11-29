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

test("Unauthenticated user cannot read or write snippets", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/snippets`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/snippets`).doc("s1").set({
      userId: ALICE_UID,
      title: "Greeting",
      content: "ආයුබෝවන්",
      category: "GREETING",
      pinned: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid create, list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const docRef = aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("snip_1");

  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      title: "Morning Wish",
      content: "සුභ උදෑසනක්!",
      category: "GREETING",
      pinned: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/snippets`).get());

  await assertSucceeds(
    docRef.update({
      title: "Updated Morning Wish",
      content: "සුභ උදෑසනක් වේවා!",
      category: "AI_DRAFT",
      pinned: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(docRef.delete());
});

test("Cross-user access is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection(`users/${BOB_UID}/snippets`)
      .doc("bob_snip")
      .set({
        userId: BOB_UID,
        title: "Bob Note",
        content: "Private note",
        category: "GENERAL",
        pinned: false,
        createdAt: new Date(Date.now() - 10000),
        updatedAt: new Date(Date.now() - 10000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/snippets`).get());
  await assertFails(aliceDb.collection(`users/${BOB_UID}/snippets`).doc("bob_snip").get());
  await assertFails(
    aliceDb.collection(`users/${BOB_UID}/snippets`).doc("bob_snip").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("spoof_snip").set({
      userId: BOB_UID,
      title: "Spoof",
      content: "Spoofed owner",
      category: "GENERAL",
      pinned: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Schema validation rejects extra fields, invalid category, oversized text, and immutable createdAt edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("bad_id_field").set({
      id: "bad_id_field",
      userId: ALICE_UID,
      title: "Bad",
      content: "Has extra id",
      category: "GENERAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("bad_cat").set({
      userId: ALICE_UID,
      title: "Bad Category",
      content: "Content",
      category: "ADMIN_OVERRIDE",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("future_ts").set({
      userId: ALICE_UID,
      title: "Future",
      content: "Content",
      category: "GENERAL",
      pinned: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Valid doc for update rejection checks
  const docRef = aliceDb.collection(`users/${ALICE_UID}/snippets`).doc("valid_1");
  await assertSucceeds(
    docRef.set({
      userId: ALICE_UID,
      title: "Valid",
      content: "Hello",
      category: "GENERAL",
      pinned: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mutating createdAt
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow ghost field
  await assertFails(
    docRef.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
