import {
  getCategoryMeta,
  getOperationalStatusMeta,
  getPersonnelRoleMeta,
  getPersonnelStatusMeta,
  getQuestionMarkMeta,
  getTheoreticalStatusMeta,
} from './models.js';

export function formatDatePtBr(date = new Date()) {
  const d = date instanceof Date ? date : new Date(date);
  const dd = String(d.getDate()).padStart(2, '0');
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const yyyy = d.getFullYear();
  return `${dd}/${mm}/${yyyy}`;
}

export function buildEvaluationSummaryText(data) {
  const roleLabel = getPersonnelRoleMeta(data.candidateRole).label;
  const theoLabel = getTheoreticalStatusMeta(data.theoreticalStatus).label;
  const opLabel = getOperationalStatusMeta(data.operationalStatus).label;
  const lines = [
    '=== TAFF OPERACIONAL — BOLETIM DE AVALIAÇÃO ===',
    `DIVISÃO: ${data.division || '-'}`,
    `CANDIDATO: ${data.candidateName || '-'} (${data.candidateRank || '-'})`,
  ];
  if (String(data.candidatePassportId || '').trim()) {
    lines.push(`ID / PASSAPORTE: ${data.candidatePassportId.trim()}`);
  }
  lines.push(
    `FUNÇÃO: ${roleLabel}`,
    `DATA: ${data.dateText}`,
    `AVALIADOR: ${data.evaluatorName || '-'} (QRA ${data.evaluatorQra || '-'})`,
    '',
    '[ETAPA 01 • AVALIAÇÃO TEÓRICA]',
    `STATUS: ${theoLabel}`,
    `DESEMPENHO: ${data.scorePercent}% (${data.correctCount} acertos | ${data.wrongCount} erros | ${data.pendingCount} pendentes)`
  );
  if (String(data.theoreticalNotes || '').trim()) {
    lines.push(`OBS. TEÓRICA: ${data.theoreticalNotes.trim()}`);
  }
  lines.push(
    '',
    '[ETAPA 02 • AVALIAÇÃO OPERACIONAL]',
    `STATUS: ${opLabel}`
  );
  if (String(data.operationalNotes || '').trim()) {
    lines.push(`OBS. OPERACIONAL: ${data.operationalNotes.trim()}`);
  }
  lines.push('===============================================');
  return lines.join('\n');
}

export function buildFullEvaluationText(data) {
  const roleLabel = getPersonnelRoleMeta(data.candidateRole).label;
  const theoLabel = getTheoreticalStatusMeta(data.theoreticalStatus).label;
  const opLabel = getOperationalStatusMeta(data.operationalStatus).label;
  const lines = [
    '=== TAFF OPERACIONAL — AVALIAÇÃO COMPLETA ===',
    `DIVISÃO: ${data.division || '-'}`,
    `CANDIDATO: ${data.candidateName || '-'} (${data.candidateRank || '-'})`,
  ];
  if (String(data.candidatePassportId || '').trim()) {
    lines.push(`ID / PASSAPORTE: ${data.candidatePassportId.trim()}`);
  }
  lines.push(
    `FUNÇÃO: ${roleLabel}`,
    `DATA: ${data.dateText}`,
    `AVALIADOR: ${data.evaluatorName || '-'} (QRA ${data.evaluatorQra || '-'})`,
    '',
    '[ETAPA 01 • AVALIAÇÃO TEÓRICA]',
    `STATUS: ${theoLabel}`,
    `DESEMPENHO: ${data.scorePercent}% (${data.correctCount} acertos | ${data.wrongCount} erros | ${data.pendingCount} pendentes)`
  );
  if (String(data.theoreticalNotes || '').trim()) {
    lines.push(`OBS. TEÓRICA: ${data.theoreticalNotes.trim()}`);
  }
  const qList = data.questionResults || [];
  if (qList.length > 0) {
    lines.push('', `--- QUESTÕES APLICADAS (${qList.length}) ---`);
    qList.forEach((item, index) => {
      const catTitle = getCategoryMeta(item.category).title;
      const markLabel = getQuestionMarkMeta(item.result).label.toUpperCase();
      lines.push(
        `${index + 1}. [${catTitle}] ${item.prompt}`,
        `   R: ${item.answer}`,
        `   RESULTADO: ${markLabel}`
      );
    });
  }
  lines.push(
    '',
    '[ETAPA 02 • AVALIAÇÃO OPERACIONAL]',
    `STATUS: ${opLabel}`
  );
  if (String(data.operationalNotes || '').trim()) {
    lines.push(`OBS. OPERACIONAL: ${data.operationalNotes.trim()}`);
  }
  lines.push('=============================================');
  return lines.join('\n');
}

export function buildPersonnelRosterText({
  divisionFilter = null,
  departmentName = 'DEPARTAMENTO REDLAND',
  includeAwayMembers = true,
  personnel = [],
}) {
  const cleanDepartment = String(departmentName || '').trim().toUpperCase() || 'DEPARTAMENTO REDLAND';
  const scoped = includeAwayMembers
    ? personnel
    : personnel.filter((m) => getPersonnelStatusMeta(m.status).name === 'ATIVO');

  const distinctDivs = [...new Set(
    scoped.map((m) => String(m.division || '').trim().toUpperCase()).filter(Boolean)
  )];
  const operationalTitle = divisionFilter && divisionFilter.trim()
    ? divisionFilter.trim().toUpperCase()
    : (distinctDivs.length === 1 ? distinctDivs[0] : 'TODAS AS DIVISÕES');
  const includeDivSuffix = !divisionFilter && distinctDivs.length > 1;

  const sorted = [...scoped].sort((a, b) => {
    const ra = getPersonnelRoleMeta(a.role).hierarchyOrder;
    const rb = getPersonnelRoleMeta(b.role).hierarchyOrder;
    if (ra !== rb) return ra - rb;
    return String(a.fullName || '').localeCompare(String(b.fullName || ''), 'pt-BR');
  });

  function formatMemberDetails(member) {
    const pass = String(member.passportId || '').trim();
    const passPart = pass ? ` | ${pass.toUpperCase()}` : '';
    const divPart = includeDivSuffix ? ` (${String(member.division || '').toUpperCase()})` : '';
    const awayPart = getPersonnelStatusMeta(member.status).name === 'AFASTADO' ? ' [AFASTADO]' : '';
    return `[${String(member.rank || '').trim().toUpperCase()}] ${String(member.fullName || '').trim().toUpperCase()}${passPart}${divPart}${awayPart}`;
  }

  const comandoMembers = sorted.filter((m) => {
    const r = getPersonnelRoleMeta(m.role).name;
    return r === 'PRIMEIRO_COMANDO' || r === 'SEGUNDO_COMANDO' || r === 'TERCEIRO_COMANDO';
  });
  const auxiliarMembers = sorted.filter((m) => {
    const r = getPersonnelRoleMeta(m.role).name;
    return r === 'PRIMEIRO_AUXILIAR' || r === 'SEGUNDO_AUXILIAR' || r === 'TERCEIRO_AUXILIAR';
  });
  const efetivoMembers = sorted.filter((m) => getPersonnelRoleMeta(m.role).name === 'EFETIVO');
  const estagiarioMembers = sorted.filter((m) => getPersonnelRoleMeta(m.role).name === 'ESTAGIARIO');

  const divider = '━━━━━━━━━━━━━━━━━━━━';
  const lines = ['LISTA ATUALIZADA', operationalTitle, '', divider];

  if (comandoMembers.length > 0) {
    lines.push('', '🎖️ COMANDO', '');
    for (const m of comandoMembers) {
      const r = getPersonnelRoleMeta(m.role).name;
      const prefix = r === 'PRIMEIRO_COMANDO'
        ? '🥇 1º CMD:'
        : r === 'SEGUNDO_COMANDO'
          ? '🥈 2º CMD:'
          : '🏅 3º CMD:';
      lines.push(`${prefix} ${formatMemberDetails(m)}`);
    }
    lines.push('', divider);
  }

  if (auxiliarMembers.length > 0) {
    lines.push('', '🛡️ AUXILIARES', '');
    for (const m of auxiliarMembers) {
      const r = getPersonnelRoleMeta(m.role).name;
      const prefix = r === 'PRIMEIRO_AUXILIAR'
        ? '🥇 1º AUX:'
        : r === 'SEGUNDO_AUXILIAR'
          ? '🥈 2º AUX:'
          : '🏅 3º AUX:';
      lines.push(`${prefix} ${formatMemberDetails(m)}`);
    }
    lines.push('', divider);
  }

  if (efetivoMembers.length > 0) {
    lines.push('', '👮 EFETIVO', '');
    for (const m of efetivoMembers) {
      lines.push(`🎖️ ${formatMemberDetails(m)}`);
    }
    lines.push('', divider);
  }

  if (estagiarioMembers.length > 0) {
    lines.push('', '📚 ESTAGIÁRIOS', '');
    for (const m of estagiarioMembers) {
      lines.push(`📝 ${formatMemberDetails(m)}`);
    }
    lines.push('', divider);
  }

  lines.push(
    '',
    cleanDepartment,
    '',
    `DATA:${formatDatePtBr()}`,
    '',
    `EFETIVO TOTAL: ${String(sorted.length).padStart(2, '0')}`
  );
  return lines.join('\n');
}

export async function copyTextToClipboard(text) {
  if (navigator.clipboard && navigator.clipboard.writeText) {
    await navigator.clipboard.writeText(text);
    return true;
  }
  const ta = document.createElement('textarea');
  ta.value = text;
  ta.style.position = 'fixed';
  ta.style.opacity = '0';
  document.body.appendChild(ta);
  ta.select();
  const ok = document.execCommand('copy');
  document.body.removeChild(ta);
  return ok;
}

export async function sharePlainText(title, text) {
  if (navigator.share) {
    try {
      await navigator.share({ title, text });
      return 'shared';
    } catch (err) {
      if (err && err.name === 'AbortError') return 'cancelled';
    }
  }
  await copyTextToClipboard(text);
  return 'copied';
}
