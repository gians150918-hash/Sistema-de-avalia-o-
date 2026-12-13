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

test("Unauthenticated user: cannot read or write global or user collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("corporations").doc("global").collection("divisions").get());
  await assertFails(unauthDb.collection("corporations").doc("global").collection("questions").get());
  await assertFails(unauthDb.collection("corporations").doc("global").collection("evaluations").get());
  await assertFails(unauthDb.collection("corporations").doc("global").collection("personnel").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("settings").get());
  await assertFails(
    unauthDb.collection("corporations").doc("global").collection("divisions").doc("div_1").set({
      userId: ALICE_UID,
      name: "OP RAIO",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Global divisions & questions: Alice and Bob share workspace; tampering userId or createdAt fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const globalAlice = aliceDb.collection("corporations").doc("global");
  const globalBob = bobDb.collection("corporations").doc("global");

  // Alice creates a division and question
  await assertSucceeds(
    globalAlice.collection("divisions").doc("div_1").set({
      userId: ALICE_UID,
      name: "OP RAIO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    globalAlice.collection("questions").doc("q_1").set({
      userId: ALICE_UID,
      category: "CODIGOS_OPERACIONAIS",
      prompt: "O que significa o Código 04?",
      answer: "Alta intensidade.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob lists and updates shared division/question created by Alice
  await assertSucceeds(
    globalBob.collection("divisions").orderBy("createdAt", "asc").get()
  );
  await assertSucceeds(
    globalBob.collection("questions").orderBy("createdAt", "desc").get()
  );
  await assertSucceeds(
    globalBob.collection("questions").doc("q_1").update({
      answer: "Alta intensidade / ocorrência sob controle.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject creating with spoofed userId or ghost @DocumentId `id`
  await assertFails(
    globalBob.collection("divisions").doc("div_spoof").set({
      userId: ALICE_UID,
      name: "OP SPOOF",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    globalBob.collection("divisions").doc("div_ghost").set({
      id: "div_ghost",
      userId: BOB_UID,
      name: "OP GHOST",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Reject mutating original userId or createdAt
  await assertFails(
    globalBob.collection("questions").doc("q_1").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    globalBob.collection("questions").doc("q_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Global evaluations, settings, instructors & personnel: multi-user read/write succeeds; user private session stays isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  const globalAlice = aliceDb.collection("corporations").doc("global");
  const globalBob = bobDb.collection("corporations").doc("global");

  // Alice creates shared evaluation and personnel member
  await assertSucceeds(
    globalAlice.collection("evaluations").doc("eval_1").set({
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

  await assertSucceeds(
    globalAlice.collection("personnel").doc("pers_1").set({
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

  // Bob queries shared evaluations & personnel, and updates personnel promotion
  await assertSucceeds(
    globalBob.collection("evaluations").orderBy("createdAt", "desc").get()
  );
  await assertSucceeds(
    globalBob.collection("personnel").orderBy("fullName", "asc").get()
  );
  await assertSucceeds(
    globalBob.collection("personnel").doc("pers_1").update({
      rank: "Subtenente",
      role: "PRIMEIRO_AUXILIAR",
      status: "AFASTADO",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob moves Alice's evaluation to trash and restores it
  await assertSucceeds(
    globalBob.collection("evaluations").doc("eval_1").update({
      trashed: true,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Shared global app_config settings
  await assertSucceeds(
    globalAlice.collection("settings").doc("app_config").set({
      userId: ALICE_UID,
      adminPin: "150918",
      timerMode: "REGRESSIVO",
      timerDurationMinutes: 15,
      departmentName: "DEPARTAMENTO REDLAND",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    globalBob.collection("settings").doc("app_config").update({
      departmentName: "DEPARTAMENTO SUL",
      timerMode: "PROGRESSIVO",
      timerDurationMinutes: 20,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Per-user private activeInstructorId session stays strictly isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").set({
      userId: ALICE_UID,
      adminPin: "150918",
      activeInstructorId: "inst_alice",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("settings").doc("app_config").set({
      userId: BOB_UID,
      adminPin: "150918",
      activeInstructorId: "inst_bob",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("app_config").update({
      activeInstructorId: "hijack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Reject invalid enums, out-of-range timer, and invalid personnel status on global path", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const globalAlice = aliceDb.collection("corporations").doc("global");

  await assertFails(
    globalAlice.collection("questions").doc("q_bad").set({
      userId: ALICE_UID,
      category: "INVALID_CAT",
      prompt: "Teste",
      answer: "Teste",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    globalAlice.collection("personnel").doc("pers_bad").set({
      userId: ALICE_UID,
      fullName: "A",
      rank: "Cabo",
      division: "OP RAIO",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    globalAlice.collection("settings").doc("app_config").set({
      userId: ALICE_UID,
      adminPin: "150918",
      timerMode: "REGRESSIVO",
      timerDurationMinutes: 15,
      departmentName: "DEPARTAMENTO REDLAND",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    globalAlice.collection("settings").doc("app_config").update({
      timerDurationMinutes: 61,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
