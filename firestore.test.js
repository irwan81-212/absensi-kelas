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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    sekolah: "SDN Klender 03 Pg.",
    kelas: "Kelas V-A",
    tahunAjaran: "2026/2027",
    kota: "Jakarta",
    kepsekNama: "Ovi Oktavia, M.Pd",
    kepsekNip: "198810142011012009",
    guruNama: "Irwan Maulana, S.Sos.I",
    guruNip: "198111102025211162",
    activeRombelId: "r_default",
    selectedYear: 2026,
    selectedMonth: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("rombels").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("attendance").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("holidays").get());
});

test("Authenticated owner: school profile create, partial updates, and validation bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts))
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedYear: 2027,
      selectedMonth: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set(
      validProfilePayload(BOB_UID, new Date(Date.now() + 60000))
    )
  );
});

test("Authenticated owner: rombels, students, attendance, and holidays CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Empty subcollection list queries must succeed
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("rombels").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("attendance").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("holidays").get());

  // Rombel create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("rombels").doc("r_default").set({
      userId: ALICE_UID,
      nama: "Kelas V-A",
      peran: "Guru Kelas",
      guruNama: "Irwan Maulana, S.Sos.I",
      guruNip: "198111102025211162",
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Student create (reject @DocumentId "id" key)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      id: "s1",
      userId: ALICE_UID,
      rombelId: "r_default",
      nis: "2026001",
      nama: "Aditya Pratama",
      jk: "L",
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      userId: ALICE_UID,
      rombelId: "r_default",
      nis: "2026001",
      nama: "Aditya Pratama",
      jk: "L",
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Attendance create, partial update, and invalid status rejection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026_0_5_s1").set({
      userId: ALICE_UID,
      year: 2026,
      month: 0,
      day: 5,
      studentId: "s1",
      status: "H",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026_0_5_s1").update({
      status: "S",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("2026_0_5_s1").update({
      status: "X",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Holiday month create & update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("holidays").doc("2026-0").set({
      userId: ALICE_UID,
      periodKey: "2026-0",
      note: "Tahun Baru",
      days: { "1": true },
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("holidays").doc("2026-0").update({
      note: "Tahun Baru Masehi",
      days: { "1": true, "6": false },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    const ts = new Date(Date.now() - 5000);
    await db.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, ts));
    await db.collection("users").doc(ALICE_UID).collection("students").doc("s1").set({
      userId: ALICE_UID,
      rombelId: "r_default",
      nis: "2026001",
      nama: "Aditya Pratama",
      jk: "L",
      sortOrder: 0,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("students").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").doc("s1").update({
      nama: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("students").doc("s2").set({
      userId: BOB_UID,
      rombelId: "r_default",
      nis: "999",
      nama: "Spoof",
      jk: "L",
      sortOrder: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
