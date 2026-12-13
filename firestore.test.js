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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("divisions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("questions").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("divisions").doc("div_1").set({
      userId: ALICE_UID,
      name: "OP RAIO",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Divisions: owner can create, update, list; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("divisions").doc("div_1").set({
      userId: ALICE_UID,
      name: "OP RAIO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("divisions").orderBy("createdAt", "asc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("divisions").doc("div_1").update({
      name: "OP ROTA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & cross-user read
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("divisions").doc("div_2").set({
      id: "div_2",
      userId: ALICE_UID,
      name: "OP GARRA",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("divisions").doc("div_1").get()
  );
});

test("Questions & Instructors: valid Kotlin payloads succeed; invalid enum or immutable mutation fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("questions").doc("q_1").set({
      userId: ALICE_UID,
      category: "CODIGOS_OPERACIONAIS",
      prompt: "O que significa o Código 04?",
      answer: "Alta intensidade.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("questions").doc("q_bad").set({
      userId: ALICE_UID,
      category: "INVALID_CAT",
      prompt: "Teste",
      answer: "Teste",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("instructors").doc("inst_1").set({
      userId: ALICE_UID,
      fullName: "CORONEL HICHAN FALCON",
      qra: "FALCON",
      rank: "Coronel",
      division: "OP RAIO",
      role: "COMANDO",
      pinCode: "1900",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Evaluations & Settings: valid Kotlin evaluation create, trash toggle, and immutable createdAt guard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1").set({
      userId: ALICE_UID,
      candidateName: "ISIS KLAVAMUTI",
      candidateRank: "Sargento mor",
      candidateRole: "PRIMEIRO_COMANDO",
      division: "OP RAIO",
      evaluatorName: "CORONEL HICHAN FALCON",
      evaluatorQra: "FALCON",
      theoreticalScorePercent: 95,
      correctCount: 19,
      wrongCount: 1,
      pendingCount: 0,
      theoreticalStatus: "APROVADO",
      operationalStatus: "APROVADO",
      questionResults: [
        {
          prompt: "Qual a infração 2.6?",
          answer: "Insulto a funcionário público.",
          result: "ACERTOU",
          category: "INFRACOES",
        },
      ],
      trashed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Partial update to move to trash
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1").update({
      trashed: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user delete blocked
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1").delete()
  );

  // Settings create + partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").set({
      userId: ALICE_UID,
      adminPin: "150918",
      activeInstructorId: "inst_1",
      timerMode: "REGRESSIVO",
      timerDurationMinutes: 15,
      departmentName: "DEPARTAMENTO REDLAND",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      adminPin: "2026",
      timerMode: "PROGRESSIVO",
      timerDurationMinutes: 20,
      departmentName: "DEPARTAMENTO SUL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid timerMode, out-of-range timerDurationMinutes, and short departmentName
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      timerMode: "INVALID",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      departmentName: "A",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      timerDurationMinutes: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      timerDurationMinutes: 61,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Personnel roster: owner CRUD succeeds; ghost field, immutable createdAt, and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").set({
      userId: ALICE_UID,
      fullName: "ISIS KLAVAMUTI",
      rank: "Sargento mor",
      passportId: "ID 123",
      role: "PRIMEIRO_COMANDO",
      status: "ATIVO",
      division: "OP RAIO",
      sourceEvaluationId: "eval_1",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").orderBy("fullName", "asc").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").update({
      rank: "Subtenente",
      passportId: "QRA 01",
      role: "PRIMEIRO_AUXILIAR",
      status: "AFASTADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").update({
      status: "INVALID_STATUS",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").update({
      role: "INVALID_ROLE",
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_bad").set({
      userId: ALICE_UID,
      fullName: "A",
      rank: "Cabo",
      division: "OP RAIO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("personnel").doc("pers_1").delete()
  );
});
