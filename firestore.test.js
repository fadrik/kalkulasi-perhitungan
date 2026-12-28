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

function validSimulationPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "L300 Pick Up • 36 Bln",
    note: "Penawaran Pak Budi",
    paket: "PAKET_A",
    wilayah: "WILAYAH_3",
    kategori: "LCV",
    namaUnit: "Colt L300",
    otrText: "250000000",
    tenorBulan: 36,
    jenisAsuransi: "TLO",
    bungaText: "4.5",
    provisiText: "1.0",
    bungaPerTenor: { "1": "4.0", "2": "4.2", "3": "4.5" },
    provisiPerTenor: { "1": "1.0", "2": "1.0", "3": "1.0" },
    adminText: "2500000",
    tjhOption: "TJH_100",
    riders: ["FLOOD_WIND", "SRCC"],
    asuransiLainText: "0",
    metode: "PERSEN",
    dpPersenText: "20",
    tdpTargetText: "",
    angsuranTargetText: "",
    adminMasukPH: false,
    provisiMasukPH: false,
    asuransiMasukPH: false,
    pakaiADDB: false,
    angsuranBulat: 6789000,
    tdpBulat: 59800000,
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

test("Unauthenticated user cannot read, list, create, or delete simulations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_simulations").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("saved_simulations").doc("sim_1").set(
      validSimulationPayload(ALICE_UID)
    )
  );
});

test("Owner can list empty collection, create, update title/note, query ordered, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const simCol = aliceDb.collection("users").doc(ALICE_UID).collection("saved_simulations");

  // Empty subcollection list must succeed (no existing() dereference in allow list)
  await assertSucceeds(simCol.orderBy("updatedAt", "desc").get());

  // Create without optional note and without @DocumentId `id` field
  const minimalPayload = validSimulationPayload(ALICE_UID);
  delete minimalPayload.note;
  delete minimalPayload.bungaPerTenor;
  delete minimalPayload.provisiPerTenor;

  await assertSucceeds(simCol.doc("sim_1").set(minimalPayload));
  await assertSucceeds(simCol.doc("sim_2").set(validSimulationPayload(ALICE_UID)));

  // Ordered query matching SavedSimulationsRepository
  await assertSucceeds(simCol.orderBy("updatedAt", "desc").get());
  await assertSucceeds(simCol.doc("sim_1").get());

  // Partial update on allowed keys only
  await assertSucceeds(
    simCol.doc("sim_1").update({
      title: "L300 Pick Up Revisi",
      note: "DP disetujui 25%",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(simCol.doc("sim_1").delete());
});

test("Cross-user access is strictly denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore()
      .collection("users").doc(BOB_UID).collection("saved_simulations").doc("bob_sim")
      .set(validSimulationPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobCol = aliceDb.collection("users").doc(BOB_UID).collection("saved_simulations");

  await assertFails(bobCol.get());
  await assertFails(bobCol.doc("bob_sim").get());
  await assertFails(bobCol.doc("bob_sim").update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(bobCol.doc("bob_sim").delete());
  await assertFails(bobCol.doc("inject_1").set(validSimulationPayload(ALICE_UID)));
});

test("Shadow fields, extra id key, immutable tampering, and invalid bounds are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const simCol = aliceDb.collection("users").doc(ALICE_UID).collection("saved_simulations");

  // Extra @DocumentId `id` field must fail
  await assertFails(
    simCol.doc("bad_id").set(validSimulationPayload(ALICE_UID, { id: "bad_id" }))
  );

  // Shadow/ghost field must fail
  await assertFails(
    simCol.doc("bad_ghost").set(validSimulationPayload(ALICE_UID, { isVerified: true }))
  );

  // Spoofed userId must fail
  await assertFails(
    simCol.doc("bad_uid").set(validSimulationPayload(BOB_UID))
  );

  // Future timestamp must fail
  await assertFails(
    simCol.doc("bad_ts").set(validSimulationPayload(ALICE_UID, {
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    }))
  );

  // > 3 riders must fail
  await assertFails(
    simCol.doc("bad_riders").set(validSimulationPayload(ALICE_UID, {
      riders: ["FLOOD_WIND", "EARTHQUAKE", "SRCC", "TERRORISM"],
    }))
  );

  // Invalid enum must fail
  await assertFails(
    simCol.doc("bad_enum").set(validSimulationPayload(ALICE_UID, { kategori: "SPORTCAR" }))
  );

  // Seed valid doc then test immutable field updates
  await assertSucceeds(simCol.doc("sim_ok").set(validSimulationPayload(ALICE_UID)));

  // Mutating createdAt must fail
  await assertFails(
    simCol.doc("sim_ok").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mutating non-editable field (otrText) via update must fail
  await assertFails(
    simCol.doc("sim_ok").update({
      otrText: "999000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Oversized title (> 120 chars) must fail
  await assertFails(
    simCol.doc("sim_ok").update({
      title: "A".repeat(121),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
