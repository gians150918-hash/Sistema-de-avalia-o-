import { initializeApp } from 'https://www.gstatic.com/firebasejs/11.6.0/firebase-app.js';
import {
  getAuth,
  GoogleAuthProvider,
  signInWithPopup,
  signInWithRedirect,
  getRedirectResult,
  signOut,
  onAuthStateChanged,
} from 'https://www.gstatic.com/firebasejs/11.6.0/firebase-auth.js';
import {
  initializeFirestore,
  persistentLocalCache,
  persistentMultipleTabManager,
  collection,
  doc,
  getDoc,
  getDocs,
  setDoc,
  updateDoc,
  deleteDoc,
  writeBatch,
  query,
  orderBy,
  limit,
  where,
  onSnapshot,
  serverTimestamp,
  deleteField,
} from 'https://www.gstatic.com/firebasejs/11.6.0/firebase-firestore.js';
import {
  AppDefaults,
  DefaultOperationalSeeds,
  QuestionDuplicateDetector,
  TimerModes,
  getPersonnelRoleMeta,
  getPersonnelStatusMeta,
} from './models.js';

const firebaseConfig = {
  apiKey: 'AIzaSyCYc0iOlObunGQVOBlwSv4tAoI4ZP-UiKI',
  authDomain: 'gen-lang-client-0769653772.firebaseapp.com',
  projectId: 'gen-lang-client-0769653772',
  storageBucket: 'gen-lang-client-0769653772.firebasestorage.app',
  messagingSenderId: '275461329049',
};

const FIRESTORE_DATABASE_ID = 'ai-studio-android-taffoper-050b6cbc-2f38-44f5-a94f-9643bff6e266';
const GLOBAL_PATH = `corporations/${AppDefaults.GLOBAL_CORP_ID}`;
const BATCH_LIMIT = 400;

export const app = initializeApp(firebaseConfig);
export const auth = getAuth(app);
export const db = initializeFirestore(
  app,
  {
    localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }),
  },
  FIRESTORE_DATABASE_ID
);

const googleProvider = new GoogleAuthProvider();
googleProvider.setCustomParameters({ prompt: 'select_account' });

function globalCol(name) {
  return collection(db, 'corporations', AppDefaults.GLOBAL_CORP_ID, name);
}

function globalSettingsDoc() {
  return doc(db, 'corporations', AppDefaults.GLOBAL_CORP_ID, 'settings', AppDefaults.SETTINGS_DOC_ID);
}

function userSettingsDoc(uid) {
  return doc(db, 'users', uid, 'settings', AppDefaults.SETTINGS_DOC_ID);
}

function requireUid() {
  const uid = auth.currentUser?.uid;
  if (!uid) throw new Error('Usuário precisa estar autenticado com Google.');
  return uid;
}

export function mapAuthErrorMessage(err) {
  const code = err?.code || '';
  if (code === 'auth/unauthorized-domain') {
    const host = window.location.hostname || 'este domínio';
    return `Domínio "${host}" ainda não autorizado no Firebase Auth. Adicione "${host}" em Firebase Console → Authentication → Settings → Authorized domains.`;
  }
  if (code === 'auth/popup-closed-by-user') {
    return 'Login Google cancelado antes da conclusão.';
  }
  if (code === 'auth/network-request-failed') {
    return 'Sem conexão de rede para autenticar com o Google.';
  }
  return err?.message || 'Falha na autenticação Google.';
}

export async function signInWithGoogle() {
  try {
    return await signInWithPopup(auth, googleProvider);
  } catch (err) {
    if (err?.code === 'auth/popup-blocked' || err?.code === 'auth/operation-not-supported-in-this-environment') {
      await signInWithRedirect(auth, googleProvider);
      return null;
    }
    throw err;
  }
}

export async function completeRedirectSignIn() {
  try {
    return await getRedirectResult(auth);
  } catch (err) {
    throw err;
  }
}

export async function signOutGoogle() {
  await signOut(auth);
}

export function observeAuth(callback) {
  return onAuthStateChanged(auth, callback);
}

export function subscribeGlobalData(uid, handlers) {
  const unsubs = [];

  unsubs.push(
    onSnapshot(
      query(globalCol('divisions'), orderBy('createdAt', 'asc')),
      (snap) => {
        const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        handlers.onDivisions(list);
      },
      (err) => handlers.onError('divisions', err)
    )
  );

  unsubs.push(
    onSnapshot(
      query(globalCol('instructors'), orderBy('createdAt', 'desc')),
      (snap) => {
        const list = snap.docs.map((d) => ({ id: d.id, ...d.data() }));
        handlers.onInstructors(list);
      },
      (err) => handlers.onError('instructors', err)
    )
  );

  unsubs.push(
    onSnapshot(
      query(globalCol('questions'), orderBy('createdAt', 'desc')),
      (snap) => {
        const list = snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            ...data,
            createdAtSeconds: data.createdAt?.seconds ?? null,
          };
        });
        handlers.onQuestions(list);
      },
      (err) => handlers.onError('questions', err)
    )
  );

  unsubs.push(
    onSnapshot(
      query(globalCol('evaluations'), orderBy('createdAt', 'desc')),
      (snap) => {
        const list = snap.docs.map((d) => {
          const data = d.data();
          return {
            id: d.id,
            ...data,
            createdAtDate: data.createdAt?.toDate ? data.createdAt.toDate() : null,
            updatedAtSeconds: data.updatedAt?.seconds ?? data.createdAt?.seconds ?? 0,
          };
        });
        handlers.onEvaluations(list);
      },
      (err) => handlers.onError('evaluations', err)
    )
  );

  unsubs.push(
    onSnapshot(
      globalSettingsDoc(),
      (snap) => {
        if (snap.exists()) {
          handlers.onSettings({ id: snap.id, ...snap.data() });
        } else {
          handlers.onSettings({
            id: AppDefaults.SETTINGS_DOC_ID,
            adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
            timerMode: TimerModes.REGRESSIVO,
            timerDurationMinutes: AppDefaults.DEFAULT_TIMER_MINUTES,
            departmentName: AppDefaults.DEFAULT_DEPARTMENT_NAME,
          });
        }
      },
      (err) => handlers.onError('settings', err)
    )
  );

  unsubs.push(
    onSnapshot(
      userSettingsDoc(uid),
      (snap) => {
        const activeInstructorId = snap.exists() ? (snap.data().activeInstructorId || null) : null;
        handlers.onActiveInstructorId(activeInstructorId);
      },
      (err) => handlers.onError('userSettings', err)
    )
  );

  unsubs.push(
    onSnapshot(
      query(globalCol('personnel'), orderBy('fullName', 'asc')),
      (snap) => {
        const list = snap.docs
          .map((d) => ({ id: d.id, ...d.data() }))
          .sort((a, b) => {
            const ra = getPersonnelRoleMeta(a.role).hierarchyOrder;
            const rb = getPersonnelRoleMeta(b.role).hierarchyOrder;
            if (ra !== rb) return ra - rb;
            return String(a.fullName || '').localeCompare(String(b.fullName || ''), 'pt-BR');
          });
        handlers.onPersonnel(list);
      },
      (err) => handlers.onError('personnel', err)
    )
  );

  return () => unsubs.forEach((fn) => fn());
}

export async function ensureSeededDefaults() {
  const uid = auth.currentUser?.uid;
  if (!uid) return;

  const existingDivs = await getDocs(query(globalCol('divisions'), limit(1)));
  if (existingDivs.empty) {
    const batch = writeBatch(db);
    for (const name of DefaultOperationalSeeds.defaultDivisions) {
      const ref = doc(globalCol('divisions'));
      batch.set(ref, {
        userId: uid,
        name,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  }

  const existingQs = await getDocs(query(globalCol('questions'), limit(1)));
  if (existingQs.empty) {
    const batch = writeBatch(db);
    for (const [category, prompt, answer] of DefaultOperationalSeeds.baselineQuestions) {
      const ref = doc(globalCol('questions'));
      batch.set(ref, {
        userId: uid,
        category,
        prompt,
        answer,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  }

  const settingsRef = globalSettingsDoc();
  const settingsSnap = await getDoc(settingsRef);
  if (!settingsSnap.exists()) {
    await setDoc(settingsRef, {
      userId: uid,
      adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
      timerMode: TimerModes.REGRESSIVO,
      timerDurationMinutes: AppDefaults.DEFAULT_TIMER_MINUTES,
      departmentName: AppDefaults.DEFAULT_DEPARTMENT_NAME,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else if (settingsSnap.data().adminPin === AppDefaults.LEGACY_ADMIN_PIN) {
    await updateDoc(settingsRef, {
      adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
      updatedAt: serverTimestamp(),
    });
  }

  const existingPersonnel = await getDocs(query(globalCol('personnel'), limit(1)));
  if (existingPersonnel.empty) {
    await syncPersonnelFromEvaluations();
  }
}

export async function createDivision(name) {
  const uid = requireUid();
  const cleanName = String(name || '').trim().toUpperCase();
  if (cleanName.length < 2 || cleanName.length > 50) {
    throw new Error('Nome da divisão deve ter entre 2 e 50 caracteres.');
  }
  const ref = doc(globalCol('divisions'));
  await setDoc(ref, {
    userId: uid,
    name: cleanName,
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  });
}

export async function deleteDivision(divisionId) {
  requireUid();
  if (!divisionId) throw new Error('ID da divisão inválido.');
  await deleteDoc(doc(db, GLOBAL_PATH, 'divisions', divisionId));
}

export async function saveInstructor({ instructorId, fullName, qra, rank, division, role, pinCode }) {
  const uid = requireUid();
  const cleanName = String(fullName || '').trim().toUpperCase();
  const cleanQra = String(qra || '').trim().toUpperCase();
  const cleanRank = String(rank || '').trim();
  const cleanDiv = String(division || '').trim().toUpperCase();
  const cleanRole = String(role || '').trim().toUpperCase();
  const cleanPin = String(pinCode || '').trim();

  if (cleanName.length < 2 || cleanName.length > 80) throw new Error('Nome completo deve ter entre 2 e 80 caracteres.');
  if (cleanQra.length < 1 || cleanQra.length > 40) throw new Error('QRA deve ter entre 1 e 40 caracteres.');
  if (cleanRank.length < 1 || cleanRank.length > 50) throw new Error('Patente/graduação é obrigatória.');
  if (cleanDiv.length < 1 || cleanDiv.length > 50) throw new Error('Divisão operacional é obrigatória.');
  if (cleanRole.length < 1 || cleanRole.length > 50) throw new Error('Função na divisão é obrigatória.');
  if (cleanPin.length < 4 || cleanPin.length > 30) throw new Error('Senha do perfil deve ter mínimo de 4 caracteres.');

  if (!instructorId) {
    const ref = doc(globalCol('instructors'));
    await setDoc(ref, {
      userId: uid,
      fullName: cleanName,
      qra: cleanQra,
      rank: cleanRank,
      division: cleanDiv,
      role: cleanRole,
      pinCode: cleanPin,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
    return ref.id;
  } else {
    await updateDoc(doc(db, GLOBAL_PATH, 'instructors', instructorId), {
      fullName: cleanName,
      qra: cleanQra,
      rank: cleanRank,
      division: cleanDiv,
      role: cleanRole,
      pinCode: cleanPin,
      updatedAt: serverTimestamp(),
    });
    return instructorId;
  }
}

export async function deleteInstructor(instructorId) {
  requireUid();
  if (!instructorId) throw new Error('ID inválido.');
  await deleteDoc(doc(db, GLOBAL_PATH, 'instructors', instructorId));
}

export async function setUserActiveInstructorId(activeInstructorId) {
  const uid = requireUid();
  const clean = String(activeInstructorId || '').trim();
  const ref = userSettingsDoc(uid);
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, {
      activeInstructorId: clean || deleteField(),
      updatedAt: serverTimestamp(),
    });
  } else {
    const payload = {
      userId: uid,
      adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (clean) payload.activeInstructorId = clean;
    await setDoc(ref, payload);
  }
}

export async function saveQuestion({ questionId, category, prompt, answer }) {
  const uid = requireUid();
  const cleanPrompt = String(prompt || '').trim();
  const cleanAnswer = String(answer || '').trim();
  if (cleanPrompt.length < 3 || cleanPrompt.length > 400) throw new Error('Pergunta deve ter entre 3 e 400 caracteres.');
  if (cleanAnswer.length < 1 || cleanAnswer.length > 600) throw new Error('Resposta deve ter entre 1 e 600 caracteres.');

  if (!questionId) {
    const ref = doc(globalCol('questions'));
    await setDoc(ref, {
      userId: uid,
      category,
      prompt: cleanPrompt,
      answer: cleanAnswer,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  } else {
    await updateDoc(doc(db, GLOBAL_PATH, 'questions', questionId), {
      category,
      prompt: cleanPrompt,
      answer: cleanAnswer,
      updatedAt: serverTimestamp(),
    });
  }
}

export async function importQuestions(category, pairs) {
  const uid = requireUid();
  const validItems = pairs
    .map(([p, a]) => [String(p || '').trim().slice(0, 400), String(a || '').trim().slice(0, 600)])
    .filter(([p, a]) => p.length >= 3 && a.length > 0);
  if (validItems.length === 0) throw new Error('Nenhuma pergunta válida encontrada no texto.');

  const existingSnap = await getDocs(globalCol('questions'));
  const seenPrompts = new Set(
    existingSnap.docs
      .map((d) => QuestionDuplicateDetector.normalize(d.data().prompt || ''))
      .filter(Boolean)
  );

  const uniqueToInsert = [];
  let skippedDuplicateCount = 0;
  for (const pair of validItems) {
    const key = QuestionDuplicateDetector.normalize(pair[0]);
    if (key && !seenPrompts.has(key)) {
      seenPrompts.add(key);
      uniqueToInsert.push(pair);
    } else {
      skippedDuplicateCount++;
    }
  }

  for (let i = 0; i < uniqueToInsert.length; i += BATCH_LIMIT) {
    const chunk = uniqueToInsert.slice(i, i + BATCH_LIMIT);
    const batch = writeBatch(db);
    for (const [prompt, answer] of chunk) {
      const ref = doc(globalCol('questions'));
      batch.set(ref, {
        userId: uid,
        category,
        prompt,
        answer,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      });
    }
    await batch.commit();
  }

  return { importedCount: uniqueToInsert.length, skippedDuplicateCount };
}

export async function deleteQuestion(questionId) {
  requireUid();
  if (!questionId) throw new Error('ID inválido.');
  await deleteDoc(doc(db, GLOBAL_PATH, 'questions', questionId));
}

export async function deleteQuestionsBatch(questionIds) {
  requireUid();
  const validIds = [...new Set((questionIds || []).filter(Boolean))];
  if (validIds.length === 0) return 0;

  for (let i = 0; i < validIds.length; i += BATCH_LIMIT) {
    const chunk = validIds.slice(i, i + BATCH_LIMIT);
    const batch = writeBatch(db);
    for (const id of chunk) {
      batch.delete(doc(db, GLOBAL_PATH, 'questions', id));
    }
    await batch.commit();
  }
  return validIds.length;
}

export async function saveEvaluation({
  evaluationId,
  candidateName,
  candidateRank,
  candidatePassportId,
  candidateRole,
  division,
  evaluatorName,
  evaluatorQra,
  theoreticalNotes,
  operationalStatus,
  operationalNotes,
  questionResults,
}) {
  const uid = requireUid();
  const cleanName = String(candidateName || '').trim().toUpperCase();
  const cleanRank = String(candidateRank || '').trim();
  const cleanPassportId = String(candidatePassportId || '').trim().toUpperCase().slice(0, 30);
  const cleanDiv = String(division || '').trim().toUpperCase();
  const cleanEvalName = String(evaluatorName || '').trim().toUpperCase();
  const cleanEvalQra = String(evaluatorQra || '').trim().toUpperCase();
  const cleanTheoNotes = String(theoreticalNotes || '').trim().slice(0, 500);
  const cleanOpNotes = String(operationalNotes || '').trim().slice(0, 500);
  const cleanRole = getPersonnelRoleMeta(candidateRole).name;

  if (cleanName.length < 2 || cleanName.length > 80) throw new Error('Nome do candidato deve ter entre 2 e 80 caracteres.');
  if (cleanRank.length < 1 || cleanRank.length > 50) throw new Error('Patente do candidato é obrigatória.');
  if (cleanDiv.length < 1 || cleanDiv.length > 50) throw new Error('Divisão operacional é obrigatória.');
  if (cleanEvalName.length < 2 || cleanEvalName.length > 80) throw new Error('Nome do avaliador inválido.');
  if (cleanEvalQra.length < 1 || cleanEvalQra.length > 40) throw new Error('QRA do avaliador inválido.');

  const trimmedRecords = (questionResults || []).slice(0, 40).map((rec) => ({
    prompt: String(rec.prompt || '').slice(0, 400),
    answer: String(rec.answer || '').slice(0, 600),
    result: rec.result || 'PENDENTE',
    category: rec.category || 'REGRAS_RP',
  }));
  const correctCount = Math.trunc(questionResults.filter((q) => q.result === 'ACERTOU').length);
  const wrongCount = Math.trunc(questionResults.filter((q) => q.result === 'ERROU').length);
  const pendingCount = Math.trunc(questionResults.filter((q) => q.result === 'PENDENTE').length);
  const total = Math.max(1, questionResults.length);
  const scorePercent = Math.min(100, Math.max(0, Math.trunc((correctCount * 100) / total)));
  const theoreticalStatus = scorePercent >= 70 ? 'APROVADO' : 'REPROVADO';

  let savedEvaluationId = evaluationId;
  if (!evaluationId) {
    const ref = doc(globalCol('evaluations'));
    savedEvaluationId = ref.id;
    const payload = {
      userId: uid,
      candidateName: cleanName,
      candidateRank: cleanRank,
      candidateRole: cleanRole,
      division: cleanDiv,
      evaluatorName: cleanEvalName,
      evaluatorQra: cleanEvalQra,
      theoreticalScorePercent: scorePercent,
      correctCount,
      wrongCount,
      pendingCount,
      theoreticalStatus,
      operationalStatus,
      questionResults: trimmedRecords,
      trashed: false,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (cleanPassportId) payload.candidatePassportId = cleanPassportId;
    if (cleanTheoNotes) payload.theoreticalNotes = cleanTheoNotes;
    if (cleanOpNotes) payload.operationalNotes = cleanOpNotes;
    await setDoc(ref, payload);
  } else {
    const ref = doc(db, GLOBAL_PATH, 'evaluations', evaluationId);
    const updatePayload = {
      candidateName: cleanName,
      candidateRank: cleanRank,
      candidateRole: cleanRole,
      division: cleanDiv,
      evaluatorName: cleanEvalName,
      evaluatorQra: cleanEvalQra,
      theoreticalScorePercent: scorePercent,
      correctCount,
      wrongCount,
      pendingCount,
      theoreticalStatus,
      operationalStatus,
      questionResults: trimmedRecords,
      updatedAt: serverTimestamp(),
      candidatePassportId: cleanPassportId || deleteField(),
      theoreticalNotes: cleanTheoNotes || deleteField(),
      operationalNotes: cleanOpNotes || deleteField(),
    };
    await updateDoc(ref, updatePayload);
  }

  await upsertPersonnelFromEvaluationInternal({
    uid,
    fullName: cleanName,
    rank: cleanRank,
    passportId: cleanPassportId || null,
    role: cleanRole,
    division: cleanDiv,
    evaluationId: savedEvaluationId,
  });
}

export async function setEvaluationTrashed(evaluationId, trashed) {
  requireUid();
  if (!evaluationId) throw new Error('ID inválido.');
  await updateDoc(doc(db, GLOBAL_PATH, 'evaluations', evaluationId), {
    trashed: Boolean(trashed),
    updatedAt: serverTimestamp(),
  });
}

export async function deleteEvaluationsPermanentlyBatch(evaluationIds, personnelIdsToRemove = []) {
  requireUid();
  const cleanEvalIds = [...new Set((evaluationIds || []).filter(Boolean))];
  const cleanPersonnelIds = [...new Set((personnelIdsToRemove || []).filter(Boolean))];
  if (cleanEvalIds.length === 0) throw new Error('Nenhuma avaliação selecionada para exclusão.');

  const ops = [];
  for (const id of cleanEvalIds) {
    ops.push((batch) => batch.delete(doc(db, GLOBAL_PATH, 'evaluations', id)));
  }
  for (const id of cleanPersonnelIds) {
    ops.push((batch) => batch.delete(doc(db, GLOBAL_PATH, 'personnel', id)));
  }

  for (let i = 0; i < ops.length; i += BATCH_LIMIT) {
    const chunk = ops.slice(i, i + BATCH_LIMIT);
    const batch = writeBatch(db);
    for (const apply of chunk) apply(batch);
    await batch.commit();
  }

  return {
    deletedEvaluationsCount: cleanEvalIds.length,
    deletedPersonnelCount: cleanPersonnelIds.length,
  };
}

export async function updateAdminPin(adminPin) {
  const uid = requireUid();
  const cleanPin = String(adminPin || '').trim();
  if (cleanPin.length < 4 || cleanPin.length > 20) {
    throw new Error('PIN mestre deve ter entre 4 e 20 caracteres.');
  }
  const ref = globalSettingsDoc();
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, { adminPin: cleanPin, updatedAt: serverTimestamp() });
  } else {
    await setDoc(ref, {
      userId: uid,
      adminPin: cleanPin,
      timerMode: TimerModes.REGRESSIVO,
      timerDurationMinutes: AppDefaults.DEFAULT_TIMER_MINUTES,
      departmentName: AppDefaults.DEFAULT_DEPARTMENT_NAME,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function updateTimerSettings(mode, durationMinutes) {
  const uid = requireUid();
  const mins = Math.trunc(Number(durationMinutes));
  if (Number.isNaN(mins) || mins < AppDefaults.MIN_TIMER_MINUTES || mins > AppDefaults.MAX_TIMER_MINUTES) {
    throw new Error(`Duração do cronômetro deve estar entre ${AppDefaults.MIN_TIMER_MINUTES} e ${AppDefaults.MAX_TIMER_MINUTES} minutos.`);
  }
  const ref = globalSettingsDoc();
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, {
      timerMode: mode,
      timerDurationMinutes: mins,
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
      timerMode: mode,
      timerDurationMinutes: mins,
      departmentName: AppDefaults.DEFAULT_DEPARTMENT_NAME,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function updateDepartmentName(departmentName) {
  const uid = requireUid();
  const cleanDept = String(departmentName || '').trim().toUpperCase();
  if (cleanDept.length < 2 || cleanDept.length > 60) {
    throw new Error('Nome do departamento deve ter entre 2 e 60 caracteres.');
  }
  const ref = globalSettingsDoc();
  const snap = await getDoc(ref);
  if (snap.exists()) {
    await updateDoc(ref, {
      departmentName: cleanDept,
      updatedAt: serverTimestamp(),
    });
  } else {
    await setDoc(ref, {
      userId: uid,
      adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
      timerMode: TimerModes.REGRESSIVO,
      timerDurationMinutes: AppDefaults.DEFAULT_TIMER_MINUTES,
      departmentName: cleanDept,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function savePersonnelMember({ personnelId, fullName, rank, passportId, role, status, division }) {
  const uid = requireUid();
  const cleanName = String(fullName || '').trim().toUpperCase();
  const cleanRank = String(rank || '').trim();
  const cleanPassportId = String(passportId || '').trim().toUpperCase().slice(0, 30);
  const cleanDiv = String(division || '').trim().toUpperCase();
  const cleanRole = getPersonnelRoleMeta(role).name;
  const cleanStatus = getPersonnelStatusMeta(status).name;

  if (cleanName.length < 2 || cleanName.length > 80) throw new Error('Nome completo deve ter entre 2 e 80 caracteres.');
  if (cleanRank.length < 1 || cleanRank.length > 50) throw new Error('Patente ou graduação é obrigatória.');
  if (cleanDiv.length < 1 || cleanDiv.length > 50) throw new Error('Divisão operacional é obrigatória.');

  if (!personnelId) {
    const ref = doc(globalCol('personnel'));
    const payload = {
      userId: uid,
      fullName: cleanName,
      rank: cleanRank,
      role: cleanRole,
      status: cleanStatus,
      division: cleanDiv,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (cleanPassportId) payload.passportId = cleanPassportId;
    await setDoc(ref, payload);
  } else {
    await updateDoc(doc(db, GLOBAL_PATH, 'personnel', personnelId), {
      fullName: cleanName,
      rank: cleanRank,
      role: cleanRole,
      status: cleanStatus,
      division: cleanDiv,
      passportId: cleanPassportId || deleteField(),
      updatedAt: serverTimestamp(),
    });
  }
}

export async function quickUpdatePersonnel({ personnelId, rank, role, status }) {
  requireUid();
  const cleanRank = String(rank || '').trim();
  if (!personnelId) throw new Error('ID do efetivo inválido.');
  if (cleanRank.length < 1 || cleanRank.length > 50) throw new Error('Patente ou graduação é obrigatória.');

  await updateDoc(doc(db, GLOBAL_PATH, 'personnel', personnelId), {
    rank: cleanRank,
    role: getPersonnelRoleMeta(role).name,
    status: getPersonnelStatusMeta(status).name,
    updatedAt: serverTimestamp(),
  });
}

export async function deletePersonnelMember(personnelId) {
  requireUid();
  if (!personnelId) throw new Error('ID do efetivo inválido.');
  await deleteDoc(doc(db, GLOBAL_PATH, 'personnel', personnelId));
}

async function upsertPersonnelFromEvaluationInternal({ uid, fullName, rank, passportId, role, division, evaluationId }) {
  const col = globalCol('personnel');
  const matches = await getDocs(query(col, where('fullName', '==', fullName)));
  const existingDoc = matches.docs.find(
    (d) => String(d.data().division || '').toUpperCase() === division.toUpperCase()
  );
  const cleanSourceId = String(evaluationId || '').slice(0, 128);

  if (existingDoc) {
    const payload = {
      fullName,
      rank,
      role,
      division,
      updatedAt: serverTimestamp(),
    };
    if (passportId) payload.passportId = passportId;
    if (cleanSourceId) payload.sourceEvaluationId = cleanSourceId;
    await updateDoc(existingDoc.ref, payload);
  } else {
    const payload = {
      userId: uid,
      fullName,
      rank,
      role,
      status: 'ATIVO',
      division,
      createdAt: serverTimestamp(),
      updatedAt: serverTimestamp(),
    };
    if (passportId) payload.passportId = passportId;
    if (cleanSourceId) payload.sourceEvaluationId = cleanSourceId;
    await setDoc(doc(col), payload);
  }
}

export async function syncPersonnelFromEvaluations() {
  const uid = requireUid();
  const evalSnap = await getDocs(query(globalCol('evaluations'), where('trashed', '==', false)));
  const evaluations = evalSnap.docs
    .map((d) => ({
      id: d.id,
      ...d.data(),
      sortTime: d.data().updatedAt?.seconds ?? d.data().createdAt?.seconds ?? 0,
    }))
    .sort((a, b) => b.sortTime - a.sortTime);

  if (evaluations.length === 0) return 0;

  const existingSnap = await getDocs(globalCol('personnel'));
  const existingMap = new Map();
  for (const d of existingSnap.docs) {
    const data = d.data();
    const key = `${String(data.fullName || '').trim().toUpperCase()}|${String(data.division || '').trim().toUpperCase()}`;
    existingMap.set(key, d);
  }

  const seenKeys = new Set();
  const ops = [];
  let syncedCount = 0;

  for (const ev of evaluations) {
    const cleanName = String(ev.candidateName || '').trim().toUpperCase();
    const cleanRank = String(ev.candidateRank || '').trim();
    const cleanPassportId = String(ev.candidatePassportId || '').trim().toUpperCase().slice(0, 30);
    const cleanRole = getPersonnelRoleMeta(ev.candidateRole).name;
    const cleanDiv = String(ev.division || '').trim().toUpperCase();
    if (cleanName.length < 2 || cleanName.length > 80 || !cleanRank || !cleanDiv) continue;

    const key = `${cleanName}|${cleanDiv}`;
    if (seenKeys.has(key)) continue;
    seenKeys.add(key);

    const existing = existingMap.get(key);
    const cleanSourceId = String(ev.id || '').slice(0, 128);

    if (!existing) {
      const payload = {
        userId: uid,
        fullName: cleanName,
        rank: cleanRank,
        role: cleanRole,
        status: 'ATIVO',
        division: cleanDiv,
        createdAt: serverTimestamp(),
        updatedAt: serverTimestamp(),
      };
      if (cleanPassportId) payload.passportId = cleanPassportId;
      if (cleanSourceId) payload.sourceEvaluationId = cleanSourceId;
      const newRef = doc(globalCol('personnel'));
      ops.push((batch) => batch.set(newRef, payload));
      syncedCount++;
    } else {
      const data = existing.data();
      const currentRank = String(data.rank || '');
      const currentRole = String(data.role || '');
      const currentPassport = String(data.passportId || '');
      const needsPassportUpdate = Boolean(cleanPassportId && currentPassport !== cleanPassportId);
      if (currentRank.toLowerCase() !== cleanRank.toLowerCase() || currentRole !== cleanRole || needsPassportUpdate) {
        const upd = {
          rank: cleanRank,
          role: cleanRole,
          updatedAt: serverTimestamp(),
        };
        if (cleanPassportId) upd.passportId = cleanPassportId;
        if (cleanSourceId) upd.sourceEvaluationId = cleanSourceId;
        ops.push((batch) => batch.update(existing.ref, upd));
        syncedCount++;
      }
    }
  }

  for (let i = 0; i < ops.length; i += BATCH_LIMIT) {
    const chunk = ops.slice(i, i + BATCH_LIMIT);
    const batch = writeBatch(db);
    for (const apply of chunk) apply(batch);
    await batch.commit();
  }
  return syncedCount;
}
