/**
 * TAFF OPERACIONAL — Versão Exclusiva Google Planilhas (Google Apps Script)
 * Cole este arquivo em: Extensões > Apps Script > Código.gs
 */

const SHEETS = {
  DIVISIONS: 'Divisoes',
  INSTRUCTORS: 'Instrutores',
  QUESTIONS: 'Questoes',
  EVALUATIONS: 'Avaliacoes',
  PERSONNEL: 'Efetivos',
  SETTINGS: 'Configuracoes',
};

const DEFAULTS = {
  ADMIN_PIN: '150918',
  LEGACY_PIN: '1900',
  TIMER_MODE: 'REGRESSIVO',
  TIMER_MINUTES: 15,
  DEPARTMENT_NAME: 'DEPARTAMENTO REDLAND',
};

const BASELINE_QUESTIONS = [
  ['REGRAS_RP', 'É permitido prender um cidadão sem uma causa justificável?', 'Não. Toda detenção ou prisão deve possuir uma causa legítima e justificável dentro do RolePlay.'],
  ['REGRAS_RP', 'O que caracteriza PowerGaming (PG)?', 'Executar ações impossíveis na vida real ou forçar situações sem dar chance de reação.'],
  ['REGRAS_RP', 'O que caracteriza MetaGaming (MG)?', 'Utilizar informações obtidas fora do jogo (Discord, stream, chat OOC) dentro do RolePlay.'],
  ['REGRAS_RP', 'O que é Dark RP e qual a penalidade padrão?', 'Práticas extremas e antiéticas proibidas pelas diretrizes gerais, sujeitas a banimento imediato.'],
  ['REGRAS_RP', 'O que significa Combat Logging (CL)?', 'Desconectar-se intencionalmente do servidor para evitar uma abordagem, prisão ou consequência em andamento.'],
  ['REGRAS_DP', 'É permitido utilizar veículos da corporação para benefício pessoal?', 'Não. Os veículos oficiais devem ser utilizados exclusivamente para atividades relacionadas ao serviço policial.'],
  ['REGRAS_DP', 'Qual a conduta obrigatória ao dar voz de abordagem a um suspeito?', 'Comunicar-se de forma clara, respeitosa e firme, informando o motivo da abordagem sempre que seguro.'],
  ['REGRAS_DP', 'Como proceder com itens ilícitos apreendidos em ocorrência?', 'Registrar no boletim de ocorrência e encaminhar imediatamente para apreensão/depósito oficial da DP.'],
  ['REGRAS_DP', 'Em uma perseguição, quem assume a modulação prioritária na rede de rádio?', 'A primeira viatura em contato visual (primária), mantendo informações claras de direção e velocidade.'],
  ['REGRAS_DP', 'Qual o uso correto da força letal segundo o regulamento da DP?', 'Somente em legítima defesa própria ou de terceiros diante de ameaça iminente à vida.'],
  ['CODIGOS_OPERACIONAIS', 'O que significa o Código 04?', 'Alta intensidade / Situação crítica exigindo prioridade e atenção máxima na frequência.'],
  ['CODIGOS_OPERACIONAIS', 'O que significa o Código 0 (QTH / Ocorrência em andamento)?', 'Situação sob controle, sem necessidade de apoio adicional imediato.'],
  ['CODIGOS_OPERACIONAIS', 'O que significa QRR no padrão de comunicação policial?', 'Solicitação de reforço / apoio imediato no local informado.'],
  ['CODIGOS_OPERACIONAIS', 'O que significa QAP na modulação operacional?', 'Na escuta / atento à frequência de rádio.'],
  ['CODIGOS_OPERACIONAIS', 'O que significa QTH na comunicação tática?', 'Localização exata ou endereço atual da equipe ou ocorrência.'],
  ['INFRACOES', 'Qual a infração 1.2?', 'Tomada do poder pela força.'],
  ['INFRACOES', 'Qual a infração 1.10?', 'Suborno de policial.'],
  ['INFRACOES', 'Qual a infração 1.12?', 'Ataque a policial.'],
  ['INFRACOES', 'Qual a infração 2.6?', 'Insulto a funcionário público.'],
  ['INFRACOES', 'Como agir diante de desacato seguido de fuga?', 'Modular o ocorrido na rede, iniciar acompanhamento seguro e aplicar as tipificações acumuladas na prisão.'],
];

const ROLE_ORDER = {
  PRIMEIRO_COMANDO: 0,
  SEGUNDO_COMANDO: 1,
  TERCEIRO_COMANDO: 2,
  PRIMEIRO_AUXILIAR: 3,
  SEGUNDO_AUXILIAR: 4,
  TERCEIRO_AUXILIAR: 5,
  EFETIVO: 6,
  ESTAGIARIO: 7,
};

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu('TAFF OPERACIONAL')
    .addItem('Abrir Terminal TAFF', 'openTerminalModal')
    .addItem('Abrir Painel Lateral', 'openTerminalSidebar')
    .addSeparator()
    .addItem('Inicializar Abas e Dados Padrão', 'initializeDatabaseMenu')
    .addItem('Sincronizar Efetivos do Histórico', 'syncPersonnelMenu')
    .addToUi();
}

function doGet() {
  ensureInitialized_();
  return HtmlService.createHtmlOutputFromFile('Index')
    .setTitle('TAFF Operacional — Google Planilhas')
    .setXFrameOptionsMode(HtmlService.XFrameOptionsMode.ALLOWALL);
}

function openTerminalModal() {
  ensureInitialized_();
  const html = HtmlService.createHtmlOutputFromFile('Index')
    .setWidth(980)
    .setHeight(760);
  SpreadsheetApp.getUi().showModalDialog(html, 'TAFF OPERACIONAL — TERMINAL INTERNO');
}

function openTerminalSidebar() {
  ensureInitialized_();
  const html = HtmlService.createHtmlOutputFromFile('Index')
    .setTitle('TAFF OPERACIONAL');
  SpreadsheetApp.getUi().showSidebar(html);
}

function initializeDatabaseMenu() {
  ensureInitialized_();
  SpreadsheetApp.getUi().alert('Abas e dados iniciais do TAFF Operacional configurados com sucesso!');
}

function syncPersonnelMenu() {
  ensureInitialized_();
  const count = syncPersonnelFromEvaluations();
  SpreadsheetApp.getUi().alert('Sincronização concluída: ' + count + ' registro(s) atualizado(s) na aba Efetivos.');
}

function normalizeText_(raw) {
  return String(raw || '')
    .trim()
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .replace(/[?!.:;,()\[\]"'«»\-]+/g, ' ')
    .replace(/\s+/g, ' ')
    .trim();
}

function withLock_(fn) {
  const lock = LockService.getScriptLock();
  lock.waitLock(15000);
  try {
    return fn();
  } finally {
    lock.releaseLock();
  }
}

function ensureSheet_(ss, name, headers) {
  let sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    sheet.setTabColor('#D91C24');
  }
  if (sheet.getLastRow() === 0) {
    sheet.getRange(1, 1, 1, headers.length).setValues([headers]);
    sheet.getRange(1, 1, 1, headers.length)
      .setBackground('#101014')
      .setFontColor('#F4F4F6')
      .setFontWeight('bold');
    sheet.setFrozenRows(1);
  }
  return sheet;
}

function ensureInitialized_() {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const divSheet = ensureSheet_(ss, SHEETS.DIVISIONS, ['ID', 'Nome', 'CriadoEm', 'AtualizadoEm']);
    ensureSheet_(ss, SHEETS.INSTRUCTORS, ['ID', 'NomeCompleto', 'QRA', 'Patente', 'Divisao', 'Funcao', 'SenhaPIN', 'CriadoEm', 'AtualizadoEm']);
    const qSheet = ensureSheet_(ss, SHEETS.QUESTIONS, ['ID', 'Categoria', 'Pergunta', 'Resposta', 'CriadoEm', 'AtualizadoEm']);
    ensureSheet_(ss, SHEETS.EVALUATIONS, [
      'ID', 'Candidato', 'Patente', 'PassaporteID', 'Funcao', 'Divisao',
      'Avaliador', 'AvaliadorQRA', 'NotaPercent', 'Acertos', 'Erros', 'Pendentes',
      'StatusTeorico', 'ObsTeorica', 'StatusOperacional', 'ObsOperacional',
      'Lixeira', 'QuestoesJSON', 'CriadoEm', 'AtualizadoEm',
    ]);
    ensureSheet_(ss, SHEETS.PERSONNEL, [
      'ID', 'NomeCompleto', 'Patente', 'PassaporteID', 'Funcao',
      'Status', 'Divisao', 'OrigemAvaliacaoID', 'CriadoEm', 'AtualizadoEm',
    ]);
    const setSheet = ensureSheet_(ss, SHEETS.SETTINGS, ['Chave', 'Valor']);

    const now = new Date().toISOString();

    if (divSheet.getLastRow() <= 1) {
      const divRows = ['OP RAIO', 'OP ROTA'].map((name) => [Utilities.getUuid(), name, now, now]);
      divSheet.getRange(2, 1, divRows.length, 4).setValues(divRows);
    }

    if (qSheet.getLastRow() <= 1) {
      const qRows = BASELINE_QUESTIONS.map(([cat, p, a]) => [Utilities.getUuid(), cat, p, a, now, now]);
      qSheet.getRange(2, 1, qRows.length, 6).setValues(qRows);
    }

    if (setSheet.getLastRow() <= 1) {
      setSheet.getRange(2, 1, 4, 2).setValues([
        ['adminPin', DEFAULTS.ADMIN_PIN],
        ['timerMode', DEFAULTS.TIMER_MODE],
        ['timerDurationMinutes', String(DEFAULTS.TIMER_MINUTES)],
        ['departmentName', DEFAULTS.DEPARTMENT_NAME],
      ]);
    }
  });
}

function readRows_(sheet) {
  const lastRow = sheet.getLastRow();
  const lastCol = sheet.getLastColumn();
  if (lastRow <= 1 || lastCol === 0) return [];
  return sheet.getRange(2, 1, lastRow - 1, lastCol).getValues();
}

function findRowIndexById_(sheet, id) {
  const rows = readRows_(sheet);
  for (let i = 0; i < rows.length; i++) {
    if (String(rows[i][0]) === String(id)) return i + 2;
  }
  return -1;
}

function getSettingsMap_(ss) {
  const sheet = ss.getSheetByName(SHEETS.SETTINGS);
  const map = {
    adminPin: DEFAULTS.ADMIN_PIN,
    timerMode: DEFAULTS.TIMER_MODE,
    timerDurationMinutes: DEFAULTS.TIMER_MINUTES,
    departmentName: DEFAULTS.DEPARTMENT_NAME,
  };
  if (!sheet) return map;
  readRows_(sheet).forEach(([k, v]) => {
    const key = String(k || '').trim();
    if (!key) return;
    if (key === 'timerDurationMinutes') {
      const n = parseInt(v, 10);
      map[key] = isNaN(n) ? DEFAULTS.TIMER_MINUTES : Math.min(60, Math.max(1, n));
    } else if (key === 'adminPin') {
      const p = String(v || '').trim();
      map[key] = (!p || p === DEFAULTS.LEGACY_PIN) ? DEFAULTS.ADMIN_PIN : p;
    } else {
      map[key] = String(v || '');
    }
  });
  return map;
}

function getBootstrapData() {
  ensureInitialized_();
  const ss = SpreadsheetApp.getActiveSpreadsheet();

  const divisions = readRows_(ss.getSheetByName(SHEETS.DIVISIONS))
    .filter((r) => r[0] && r[1])
    .map((r) => ({ id: String(r[0]), name: String(r[1]), createdAt: String(r[2] || '') }));

  const instructors = readRows_(ss.getSheetByName(SHEETS.INSTRUCTORS))
    .filter((r) => r[0] && r[1])
    .map((r) => ({
      id: String(r[0]),
      fullName: String(r[1]),
      qra: String(r[2] || ''),
      rank: String(r[3] || ''),
      division: String(r[4] || ''),
      role: String(r[5] || ''),
      pinCode: String(r[6] || ''),
      createdAt: String(r[7] || ''),
    }))
    .reverse();

  const questions = readRows_(ss.getSheetByName(SHEETS.QUESTIONS))
    .filter((r) => r[0] && r[2])
    .map((r) => {
      const ts = r[4] ? Date.parse(String(r[4])) : NaN;
      return {
        id: String(r[0]),
        category: String(r[1] || 'REGRAS_RP'),
        prompt: String(r[2] || ''),
        answer: String(r[3] || ''),
        createdAtSeconds: isNaN(ts) ? null : Math.floor(ts / 1000),
      };
    })
    .reverse();

  const evaluations = readRows_(ss.getSheetByName(SHEETS.EVALUATIONS))
    .filter((r) => r[0] && r[1])
    .map((r) => {
      let qr = [];
      try {
        qr = r[17] ? JSON.parse(String(r[17])) : [];
      } catch (e) {
        qr = [];
      }
      return {
        id: String(r[0]),
        candidateName: String(r[1] || ''),
        candidateRank: String(r[2] || ''),
        candidatePassportId: String(r[3] || ''),
        candidateRole: String(r[4] || 'EFETIVO'),
        division: String(r[5] || ''),
        evaluatorName: String(r[6] || ''),
        evaluatorQra: String(r[7] || ''),
        theoreticalScorePercent: Number(r[8] || 0),
        correctCount: Number(r[9] || 0),
        wrongCount: Number(r[10] || 0),
        pendingCount: Number(r[11] || 0),
        theoreticalStatus: String(r[12] || 'REPROVADO'),
        theoreticalNotes: String(r[13] || ''),
        operationalStatus: String(r[14] || 'EM_AVALIACAO'),
        operationalNotes: String(r[15] || ''),
        trashed: r[16] === true || String(r[16]).toUpperCase() === 'TRUE' || String(r[16]).toUpperCase() === 'SIM',
        questionResults: qr,
        createdAt: String(r[18] || ''),
        updatedAt: String(r[19] || ''),
      };
    })
    .reverse();

  const personnel = readRows_(ss.getSheetByName(SHEETS.PERSONNEL))
    .filter((r) => r[0] && r[1])
    .map((r) => ({
      id: String(r[0]),
      fullName: String(r[1] || ''),
      rank: String(r[2] || ''),
      passportId: String(r[3] || ''),
      role: String(r[4] || 'EFETIVO'),
      status: String(r[5] || 'ATIVO'),
      division: String(r[6] || ''),
      sourceEvaluationId: String(r[7] || ''),
    }))
    .sort((a, b) => {
      const oa = ROLE_ORDER[a.role] !== undefined ? ROLE_ORDER[a.role] : 6;
      const ob = ROLE_ORDER[b.role] !== undefined ? ROLE_ORDER[b.role] : 6;
      if (oa !== ob) return oa - ob;
      return a.fullName.localeCompare(b.fullName, 'pt-BR');
    });

  const settings = getSettingsMap_(ss);
  const activeInstructorId = PropertiesService.getUserProperties().getProperty('ACTIVE_INSTRUCTOR_ID') || null;
  let userEmail = '';
  try {
    userEmail = Session.getActiveUser().getEmail() || '';
  } catch (e) {
    userEmail = '';
  }

  return {
    divisions,
    instructors,
    questions,
    evaluations,
    personnel,
    settings,
    activeInstructorId,
    userEmail: userEmail || 'Planilha Google Compartilhada',
  };
}

function saveDivision(name) {
  return withLock_(() => {
    const clean = String(name || '').trim().toUpperCase();
    if (clean.length < 2 || clean.length > 50) throw new Error('Nome da divisão deve ter entre 2 e 50 caracteres.');
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.DIVISIONS);
    const now = new Date().toISOString();
    sheet.appendRow([Utilities.getUuid(), clean, now, now]);
    return getBootstrapData();
  });
}

function deleteDivision(id) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.DIVISIONS);
    const rowIdx = findRowIndexById_(sheet, id);
    if (rowIdx > 1) sheet.deleteRow(rowIdx);
    return getBootstrapData();
  });
}

function saveInstructor(payload) {
  return withLock_(() => {
    const cleanName = String(payload.fullName || '').trim().toUpperCase();
    const cleanQra = String(payload.qra || '').trim().toUpperCase();
    const cleanRank = String(payload.rank || '').trim();
    const cleanDiv = String(payload.division || '').trim().toUpperCase();
    const cleanRole = String(payload.role || '').trim().toUpperCase();
    const cleanPin = String(payload.pinCode || '').trim();

    if (cleanName.length < 2) throw new Error('Informe o nome completo.');
    if (!cleanQra || !cleanRank || !cleanDiv || !cleanRole) throw new Error('Preencha QRA, patente, divisão e função.');
    if (cleanPin.length < 4) throw new Error('A senha deve ter no mínimo 4 caracteres.');

    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.INSTRUCTORS);
    const now = new Date().toISOString();
    let savedId = payload.instructorId;

    if (!savedId) {
      savedId = Utilities.getUuid();
      sheet.appendRow([savedId, cleanName, cleanQra, cleanRank, cleanDiv, cleanRole, cleanPin, now, now]);
    } else {
      const rowIdx = findRowIndexById_(sheet, savedId);
      if (rowIdx > 1) {
        const created = sheet.getRange(rowIdx, 8).getValue() || now;
        sheet.getRange(rowIdx, 1, 1, 9).setValues([
          [savedId, cleanName, cleanQra, cleanRank, cleanDiv, cleanRole, cleanPin, created, now],
        ]);
      }
    }
    PropertiesService.getUserProperties().setProperty('ACTIVE_INSTRUCTOR_ID', savedId);
    return { data: getBootstrapData(), savedId };
  });
}

function setActiveInstructorId(id) {
  if (id) {
    PropertiesService.getUserProperties().setProperty('ACTIVE_INSTRUCTOR_ID', String(id));
  } else {
    PropertiesService.getUserProperties().deleteProperty('ACTIVE_INSTRUCTOR_ID');
  }
  return getBootstrapData();
}

function deleteInstructor(id) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.INSTRUCTORS);
    const rowIdx = findRowIndexById_(sheet, id);
    if (rowIdx > 1) sheet.deleteRow(rowIdx);
    const current = PropertiesService.getUserProperties().getProperty('ACTIVE_INSTRUCTOR_ID');
    if (current === id) PropertiesService.getUserProperties().deleteProperty('ACTIVE_INSTRUCTOR_ID');
    return getBootstrapData();
  });
}

function saveQuestion(payload) {
  return withLock_(() => {
    const cleanPrompt = String(payload.prompt || '').trim();
    const cleanAnswer = String(payload.answer || '').trim();
    if (cleanPrompt.length < 3 || !cleanAnswer) throw new Error('Informe pergunta (mín. 3 caracteres) e resposta.');

    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.QUESTIONS);
    const now = new Date().toISOString();

    if (!payload.questionId) {
      sheet.appendRow([Utilities.getUuid(), payload.category, cleanPrompt, cleanAnswer, now, now]);
    } else {
      const rowIdx = findRowIndexById_(sheet, payload.questionId);
      if (rowIdx > 1) {
        const created = sheet.getRange(rowIdx, 5).getValue() || now;
        sheet.getRange(rowIdx, 1, 1, 6).setValues([
          [payload.questionId, payload.category, cleanPrompt, cleanAnswer, created, now],
        ]);
      }
    }
    return getBootstrapData();
  });
}

function importQuestions(category, pairs) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.QUESTIONS);
    const existing = readRows_(sheet);
    const seen = new Set(existing.map((r) => normalizeText_(r[2])).filter(Boolean));
    const now = new Date().toISOString();
    const toInsert = [];
    let skippedDuplicateCount = 0;

    for (let i = 0; i < pairs.length; i++) {
      const cp = String(pairs[i][0] || '').trim().slice(0, 400);
      const ca = String(pairs[i][1] || '').trim().slice(0, 600);
      if (cp.length < 3 || !ca) continue;
      const key = normalizeText_(cp);
      if (key && !seen.has(key)) {
        seen.add(key);
        toInsert.push([Utilities.getUuid(), category, cp, ca, now, now]);
      } else {
        skippedDuplicateCount++;
      }
    }

    if (toInsert.length > 0) {
      sheet.getRange(sheet.getLastRow() + 1, 1, toInsert.length, 6).setValues(toInsert);
    }

    return {
      data: getBootstrapData(),
      importedCount: toInsert.length,
      skippedDuplicateCount,
    };
  });
}

function deleteQuestion(id) {
  return deleteQuestionsBatch([id]);
}

function deleteQuestionsBatch(ids) {
  return withLock_(() => {
    const targetIds = new Set((ids || []).filter(Boolean).map(String));
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.QUESTIONS);
    const rows = readRows_(sheet);
    let removed = 0;
    for (let i = rows.length - 1; i >= 0; i--) {
      if (targetIds.has(String(rows[i][0]))) {
        sheet.deleteRow(i + 2);
        removed++;
      }
    }
    return { data: getBootstrapData(), removed };
  });
}

function upsertPersonnelFromEvaluation_(ss, payload, evalId) {
  const pSheet = ss.getSheetByName(SHEETS.PERSONNEL);
  const rows = readRows_(pSheet);
  const now = new Date().toISOString();
  const cleanName = payload.candidateName;
  const cleanDiv = payload.division;

  let matchRow = -1;
  for (let i = 0; i < rows.length; i++) {
    if (String(rows[i][1]).trim().toUpperCase() === cleanName &&
        String(rows[i][6]).trim().toUpperCase() === cleanDiv) {
      matchRow = i + 2;
      break;
    }
  }

  if (matchRow > 1) {
    const existing = pSheet.getRange(matchRow, 1, 1, 10).getValues()[0];
    pSheet.getRange(matchRow, 1, 1, 10).setValues([[
      existing[0],
      cleanName,
      payload.candidateRank,
      payload.candidatePassportId || existing[3] || '',
      payload.candidateRole,
      existing[5] || 'ATIVO',
      cleanDiv,
      evalId,
      existing[8] || now,
      now,
    ]]);
  } else {
    pSheet.appendRow([
      Utilities.getUuid(),
      cleanName,
      payload.candidateRank,
      payload.candidatePassportId || '',
      payload.candidateRole,
      'ATIVO',
      cleanDiv,
      evalId,
      now,
      now,
    ]);
  }
}

function saveEvaluation(payload) {
  return withLock_(() => {
    const cleanName = String(payload.candidateName || '').trim().toUpperCase();
    const cleanRank = String(payload.candidateRank || '').trim();
    const cleanPassportId = String(payload.candidatePassportId || '').trim().toUpperCase().slice(0, 30);
    const cleanDiv = String(payload.division || '').trim().toUpperCase();
    const cleanEvalName = String(payload.evaluatorName || '').trim().toUpperCase();
    const cleanEvalQra = String(payload.evaluatorQra || '').trim().toUpperCase();
    const cleanRole = String(payload.candidateRole || 'EFETIVO');

    if (cleanName.length < 2 || !cleanRank || !cleanDiv) {
      throw new Error('Informe nome, patente e divisão do candidato.');
    }

    const qResults = (payload.questionResults || []).slice(0, 40);
    const correct = qResults.filter((q) => q.result === 'ACERTOU').length;
    const wrong = qResults.filter((q) => q.result === 'ERROU').length;
    const pending = qResults.filter((q) => q.result === 'PENDENTE').length;
    const total = Math.max(1, qResults.length);
    const scorePercent = Math.min(100, Math.max(0, Math.trunc((correct * 100) / total)));
    const theoStatus = scorePercent >= 70 ? 'APROVADO' : 'REPROVADO';

    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.EVALUATIONS);
    const now = new Date().toISOString();
    let evalId = payload.evaluationId;

    if (!evalId) {
      evalId = Utilities.getUuid();
      sheet.appendRow([
        evalId, cleanName, cleanRank, cleanPassportId, cleanRole, cleanDiv,
        cleanEvalName, cleanEvalQra, scorePercent, correct, wrong, pending,
        theoStatus, String(payload.theoreticalNotes || '').trim(),
        payload.operationalStatus || 'EM_AVALIACAO', String(payload.operationalNotes || '').trim(),
        false, JSON.stringify(qResults), now, now,
      ]);
    } else {
      const rowIdx = findRowIndexById_(sheet, evalId);
      if (rowIdx > 1) {
        const prev = sheet.getRange(rowIdx, 1, 1, 20).getValues()[0];
        sheet.getRange(rowIdx, 1, 1, 20).setValues([[
          evalId, cleanName, cleanRank, cleanPassportId, cleanRole, cleanDiv,
          cleanEvalName, cleanEvalQra, scorePercent, correct, wrong, pending,
          theoStatus, String(payload.theoreticalNotes || '').trim(),
          payload.operationalStatus || 'EM_AVALIACAO', String(payload.operationalNotes || '').trim(),
          prev[16] || false, JSON.stringify(qResults), prev[18] || now, now,
        ]]);
      }
    }

    upsertPersonnelFromEvaluation_(ss, {
      candidateName: cleanName,
      candidateRank: cleanRank,
      candidatePassportId: cleanPassportId,
      candidateRole: cleanRole,
      division: cleanDiv,
    }, evalId);

    return getBootstrapData();
  });
}

function setEvaluationTrashed(id, trashed) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.EVALUATIONS);
    const rowIdx = findRowIndexById_(sheet, id);
    if (rowIdx > 1) {
      sheet.getRange(rowIdx, 17).setValue(Boolean(trashed));
      sheet.getRange(rowIdx, 20).setValue(new Date().toISOString());
    }
    return getBootstrapData();
  });
}

function deleteEvaluationsPermanentlyBatch(evalIds, personnelIds) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const eSheet = ss.getSheetByName(SHEETS.EVALUATIONS);
    const pSheet = ss.getSheetByName(SHEETS.PERSONNEL);

    const eSet = new Set((evalIds || []).filter(Boolean).map(String));
    const pSet = new Set((personnelIds || []).filter(Boolean).map(String));

    let deletedEvaluationsCount = 0;
    const eRows = readRows_(eSheet);
    for (let i = eRows.length - 1; i >= 0; i--) {
      if (eSet.has(String(eRows[i][0]))) {
        eSheet.deleteRow(i + 2);
        deletedEvaluationsCount++;
      }
    }

    let deletedPersonnelCount = 0;
    if (pSet.size > 0) {
      const pRows = readRows_(pSheet);
      for (let i = pRows.length - 1; i >= 0; i--) {
        if (pSet.has(String(pRows[i][0]))) {
          pSheet.deleteRow(i + 2);
          deletedPersonnelCount++;
        }
      }
    }

    return {
      data: getBootstrapData(),
      deletedEvaluationsCount,
      deletedPersonnelCount,
    };
  });
}

function updateSettings(patch) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.SETTINGS);
    const current = getSettingsMap_(ss);
    const next = Object.assign({}, current, patch || {});
    sheet.getRange(2, 1, 4, 2).setValues([
      ['adminPin', String(next.adminPin || DEFAULTS.ADMIN_PIN).trim()],
      ['timerMode', String(next.timerMode || DEFAULTS.TIMER_MODE)],
      ['timerDurationMinutes', String(Math.min(60, Math.max(1, parseInt(next.timerDurationMinutes, 10) || DEFAULTS.TIMER_MINUTES)))],
      ['departmentName', String(next.departmentName || DEFAULTS.DEPARTMENT_NAME).trim().toUpperCase()],
    ]);
    return getBootstrapData();
  });
}

function savePersonnel(payload) {
  return withLock_(() => {
    const cleanName = String(payload.fullName || '').trim().toUpperCase();
    const cleanRank = String(payload.rank || '').trim();
    const cleanPassportId = String(payload.passportId || '').trim().toUpperCase().slice(0, 30);
    const cleanDiv = String(payload.division || '').trim().toUpperCase();
    const cleanRole = String(payload.role || 'EFETIVO');
    const cleanStatus = String(payload.status || 'ATIVO');

    if (cleanName.length < 2 || !cleanRank || !cleanDiv) {
      throw new Error('Informe nome completo, patente e divisão.');
    }

    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.PERSONNEL);
    const now = new Date().toISOString();

    if (!payload.personnelId) {
      sheet.appendRow([
        Utilities.getUuid(), cleanName, cleanRank, cleanPassportId,
        cleanRole, cleanStatus, cleanDiv, '', now, now,
      ]);
    } else {
      const rowIdx = findRowIndexById_(sheet, payload.personnelId);
      if (rowIdx > 1) {
        const prev = sheet.getRange(rowIdx, 1, 1, 10).getValues()[0];
        sheet.getRange(rowIdx, 1, 1, 10).setValues([[
          payload.personnelId, cleanName, cleanRank, cleanPassportId,
          cleanRole, cleanStatus, cleanDiv, prev[7] || '', prev[8] || now, now,
        ]]);
      }
    }
    return getBootstrapData();
  });
}

function quickUpdatePersonnel(payload) {
  return withLock_(() => {
    const cleanRank = String(payload.rank || '').trim();
    if (!payload.personnelId || !cleanRank) throw new Error('Patente obrigatória.');
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.PERSONNEL);
    const rowIdx = findRowIndexById_(sheet, payload.personnelId);
    if (rowIdx > 1) {
      sheet.getRange(rowIdx, 3).setValue(cleanRank);
      sheet.getRange(rowIdx, 5).setValue(String(payload.role || 'EFETIVO'));
      sheet.getRange(rowIdx, 6).setValue(String(payload.status || 'ATIVO'));
      sheet.getRange(rowIdx, 10).setValue(new Date().toISOString());
    }
    return getBootstrapData();
  });
}

function deletePersonnel(id) {
  return withLock_(() => {
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const sheet = ss.getSheetByName(SHEETS.PERSONNEL);
    const rowIdx = findRowIndexById_(sheet, id);
    if (rowIdx > 1) sheet.deleteRow(rowIdx);
    return getBootstrapData();
  });
}

function syncPersonnelFromEvaluations() {
  return withLock_(() => {
    ensureInitialized_();
    const ss = SpreadsheetApp.getActiveSpreadsheet();
    const eRows = readRows_(ss.getSheetByName(SHEETS.EVALUATIONS));
    const pSheet = ss.getSheetByName(SHEETS.PERSONNEL);
    const pRows = readRows_(pSheet);

    const existingKeys = new Set(
      pRows.map((r) => String(r[1] || '').trim().toUpperCase() + '|' + String(r[6] || '').trim().toUpperCase())
    );
    const now = new Date().toISOString();
    const toAppend = [];

    for (let i = eRows.length - 1; i >= 0; i--) {
      const r = eRows[i];
      const trashed = r[16] === true || String(r[16]).toUpperCase() === 'TRUE';
      if (trashed) continue;
      const name = String(r[1] || '').trim().toUpperCase();
      const rank = String(r[2] || '').trim();
      const div = String(r[5] || '').trim().toUpperCase();
      if (!name || !rank || !div) continue;
      const key = name + '|' + div;
      if (!existingKeys.has(key)) {
        existingKeys.add(key);
        toAppend.push([
          Utilities.getUuid(), name, rank, String(r[3] || ''),
          String(r[4] || 'EFETIVO'), 'ATIVO', div, String(r[0] || ''), now, now,
        ]);
      }
    }

    if (toAppend.length > 0) {
      pSheet.getRange(pSheet.getLastRow() + 1, 1, toAppend.length, 10).setValues(toAppend);
    }
    return toAppend.length;
  });
}

function syncPersonnelFromEvaluationsRpc() {
  const count = syncPersonnelFromEvaluations();
  return { data: getBootstrapData(), count };
}
