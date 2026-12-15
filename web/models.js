export const AppDefaults = {
  GLOBAL_CORP_ID: 'global',
  SETTINGS_DOC_ID: 'app_config',
  DEFAULT_ADMIN_PIN: '150918',
  LEGACY_ADMIN_PIN: '1900',
  DEFAULT_TIMER_MINUTES: 15,
  MIN_TIMER_MINUTES: 1,
  MAX_TIMER_MINUTES: 60,
  DEFAULT_DEPARTMENT_NAME: 'DEPARTAMENTO REDLAND',
};

export const QuestionCategories = [
  {
    name: 'REGRAS_RP',
    code: 'CAT-01',
    title: 'REGRAS DO RP',
    description: 'Espaço destinado às perguntas sobre regras gerais do Roleplay.',
  },
  {
    name: 'REGRAS_DP',
    code: 'CAT-02',
    title: 'REGRAS DA DP',
    description: 'Espaço destinado às perguntas sobre normas, regulamentos, conduta e procedimentos internos do Departamento de Polícia.',
  },
  {
    name: 'CODIGOS_OPERACIONAIS',
    code: 'CAT-03',
    title: 'CÓDIGOS OPERACIONAIS',
    description: 'Espaço destinado às perguntas sobre códigos de comunicação e procedimentos operacionais.',
  },
  {
    name: 'INFRACOES',
    code: 'CAT-04',
    title: 'INFRAÇÕES',
    description: 'Espaço destinado às perguntas sobre infrações, classificações e penalidades.',
  },
];

export function getCategoryMeta(raw) {
  return QuestionCategories.find((c) => c.name === raw) || QuestionCategories[0];
}

export const QuestionMarks = [
  { name: 'ACERTOU', label: 'Acertou' },
  { name: 'ERROU', label: 'Errou' },
  { name: 'PENDENTE', label: 'Pendente' },
];

export function getQuestionMarkMeta(raw) {
  return QuestionMarks.find((m) => m.name === raw) || QuestionMarks[2];
}

export const OperationalStatuses = [
  { name: 'APROVADO', label: 'APROVADO', tone: 'green' },
  { name: 'REPROVADO', label: 'REPROVADO', tone: 'red' },
  { name: 'EM_AVALIACAO', label: 'EM AVALIAÇÃO', tone: 'warn' },
];

export function getOperationalStatusMeta(raw) {
  return OperationalStatuses.find((s) => s.name === raw) || OperationalStatuses[2];
}

export function getTheoreticalStatusMeta(raw) {
  return raw === 'APROVADO'
    ? { name: 'APROVADO', label: 'APROVADO', tone: 'green' }
    : { name: 'REPROVADO', label: 'REPROVADO', tone: 'red' };
}

export const TimerModes = {
  REGRESSIVO: 'REGRESSIVO',
  PROGRESSIVO: 'PROGRESSIVO',
};

export const PersonnelRoles = [
  { name: 'PRIMEIRO_COMANDO', label: '1º Comando', hierarchyOrder: 0, isUniqueSeat: true },
  { name: 'SEGUNDO_COMANDO', label: '2º Comando', hierarchyOrder: 1, isUniqueSeat: true },
  { name: 'TERCEIRO_COMANDO', label: '3º Comando', hierarchyOrder: 2, isUniqueSeat: true },
  { name: 'PRIMEIRO_AUXILIAR', label: '1º Auxiliar', hierarchyOrder: 3, isUniqueSeat: true },
  { name: 'SEGUNDO_AUXILIAR', label: '2º Auxiliar', hierarchyOrder: 4, isUniqueSeat: true },
  { name: 'TERCEIRO_AUXILIAR', label: '3º Auxiliar', hierarchyOrder: 5, isUniqueSeat: true },
  { name: 'EFETIVO', label: 'Efetivo', hierarchyOrder: 6, isUniqueSeat: false },
  { name: 'ESTAGIARIO', label: 'Estagiário', hierarchyOrder: 7, isUniqueSeat: false },
];

export function getPersonnelRoleMeta(raw) {
  const clean = String(raw || '').trim().toLowerCase();
  return (
    PersonnelRoles.find((r) => r.name === raw || r.label.toLowerCase() === clean) ||
    PersonnelRoles[6]
  );
}

export const PersonnelStatuses = [
  { name: 'ATIVO', label: 'ATIVO' },
  { name: 'AFASTADO', label: 'AFASTADO' },
];

export function getPersonnelStatusMeta(raw) {
  const clean = String(raw || '').trim().toUpperCase();
  return PersonnelStatuses.find((s) => s.name === clean) || PersonnelStatuses[0];
}

export const DefaultOperationalSeeds = {
  defaultDivisions: ['OP RAIO', 'OP ROTA'],
  roleChips: ['COMANDO', 'SUBCOMANDO', 'INSTRUTOR CHEFE', 'INSTRUTOR', 'AUXILIAR'],
  baselineQuestions: [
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
  ],
};

export const QuestionDuplicateDetector = {
  normalize(raw) {
    return String(raw || '')
      .trim()
      .toLowerCase()
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .replace(/[?!.:;,()\[\]"'«»\-]+/g, ' ')
      .replace(/\s+/g, ' ')
      .trim();
  },

  audit(questions) {
    const byPrompt = new Map();
    const byAnswer = new Map();

    for (const q of questions) {
      const pKey = this.normalize(q.prompt);
      if (pKey) {
        if (!byPrompt.has(pKey)) byPrompt.set(pKey, []);
        byPrompt.get(pKey).push(q);
      }
      const aKey = this.normalize(q.answer);
      if (aKey) {
        if (!byAnswer.has(aKey)) byAnswer.set(aKey, []);
        byAnswer.get(aKey).push(q);
      }
    }

    const duplicatePromptIds = new Set();
    const redundantPromptCopyIds = [];
    for (const group of byPrompt.values()) {
      if (group.length > 1) {
        for (const q of group) {
          if (q.id) duplicatePromptIds.add(q.id);
        }
        const ordered = [...group].sort((a, b) => {
          const sa = a.createdAtSeconds ?? Number.MAX_SAFE_INTEGER;
          const sb = b.createdAtSeconds ?? Number.MAX_SAFE_INTEGER;
          if (sa !== sb) return sa - sb;
          return String(a.id).localeCompare(String(b.id));
        });
        for (const dup of ordered.slice(1)) {
          if (dup.id && !redundantPromptCopyIds.includes(dup.id)) {
            redundantPromptCopyIds.push(dup.id);
          }
        }
      }
    }

    const duplicateAnswerIds = new Set();
    for (const group of byAnswer.values()) {
      if (group.length > 1) {
        for (const q of group) {
          if (q.id) duplicateAnswerIds.add(q.id);
        }
      }
    }

    let answerOnlyConflictCount = 0;
    for (const id of duplicateAnswerIds) {
      if (!duplicatePromptIds.has(id)) answerOnlyConflictCount++;
    }

    return {
      duplicatePromptIds,
      duplicateAnswerIds,
      redundantPromptCopyIds,
      answerOnlyConflictCount,
      hasAnyDuplicates: duplicatePromptIds.size > 0 || duplicateAnswerIds.size > 0,
    };
  },

  findPromptMatch(prompt, questions, excludeQuestionId = null) {
    const norm = this.normalize(prompt);
    if (norm.length < 3) return null;
    return questions.find((q) => q.id !== excludeQuestionId && this.normalize(q.prompt) === norm) || null;
  },

  findAnswerMatch(answer, questions, excludeQuestionId = null) {
    const norm = this.normalize(answer);
    if (norm.length < 2) return null;
    return questions.find((q) => q.id !== excludeQuestionId && this.normalize(q.answer) === norm) || null;
  },

  parseBulkQaText(raw) {
    const lines = String(raw || '')
      .split(/\r?\n/)
      .map((l) => l.trim())
      .filter(Boolean);
    const results = [];
    let pendingPrompt = null;

    for (const line of lines) {
      if (line.includes('|')) {
        const idx = line.indexOf('|');
        const p = line.slice(0, idx).trim();
        const a = line.slice(idx + 1).trim();
        if (p && a) results.push([p, a]);
        pendingPrompt = null;
      } else if (/^(P:|Pergunta:)/i.test(line)) {
        pendingPrompt = line.slice(line.indexOf(':') + 1).trim();
      } else if (/^(R:|Resposta:)/i.test(line) && pendingPrompt !== null) {
        const ans = line.slice(line.indexOf(':') + 1).trim();
        if (pendingPrompt && ans) results.push([pendingPrompt, ans]);
        pendingPrompt = null;
      } else if (/^R\s*\./i.test(line) && pendingPrompt !== null) {
        const ans = line.replace(/^R\s*\./i, '').trim();
        if (pendingPrompt && ans) results.push([pendingPrompt, ans]);
        pendingPrompt = null;
      } else if (pendingPrompt === null) {
        pendingPrompt = line.replace(/^\d+[.)\-]\s*/, '');
      } else {
        results.push([pendingPrompt, line]);
        pendingPrompt = null;
      }
    }
    return results;
  },

  previewBulkImport(raw, existingQuestions) {
    const parsed = this.parseBulkQaText(raw)
      .map(([p, a]) => [p.trim().slice(0, 400), a.trim().slice(0, 600)])
      .filter(([p, a]) => p.length >= 3 && a.length > 0);

    if (parsed.length === 0) {
      return { totalParsed: 0, uniqueNewCount: 0, duplicateCount: 0 };
    }

    const seen = new Set(
      existingQuestions.map((q) => this.normalize(q.prompt)).filter(Boolean)
    );
    let uniqueNewCount = 0;
    let duplicateCount = 0;
    for (const [prompt] of parsed) {
      const key = this.normalize(prompt);
      if (key && !seen.has(key)) {
        seen.add(key);
        uniqueNewCount++;
      } else {
        duplicateCount++;
      }
    }
    return {
      totalParsed: parsed.length,
      uniqueNewCount,
      duplicateCount,
    };
  },
};

export const EvaluationPersonnelLinker = {
  findLinkedPersonnel(evaluationsToDelete, personnel) {
    if (!evaluationsToDelete?.length || !personnel?.length) return [];
    const targetEvalIds = new Set(evaluationsToDelete.map((e) => e.id).filter(Boolean));
    const targetKeys = new Set();
    for (const ev of evaluationsToDelete) {
      const name = QuestionDuplicateDetector.normalize(ev.candidateName);
      const div = QuestionDuplicateDetector.normalize(ev.division);
      if (name && div) targetKeys.add(`${name}|${div}`);
    }

    const seenIds = new Set();
    const matched = [];
    for (const member of personnel) {
      if (!member.id || seenIds.has(member.id)) continue;
      const bySource = Boolean(member.sourceEvaluationId && targetEvalIds.has(member.sourceEvaluationId));
      const key = `${QuestionDuplicateDetector.normalize(member.fullName)}|${QuestionDuplicateDetector.normalize(member.division)}`;
      const byNameDiv = targetKeys.has(key);
      if (bySource || byNameDiv) {
        seenIds.add(member.id);
        matched.push(member);
      }
    }
    return matched;
  },
};
