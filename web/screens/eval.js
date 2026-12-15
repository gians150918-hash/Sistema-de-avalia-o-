import {
  el,
  clear,
  showToast,
  buildTopBar,
  buildSectionHeader,
  buildTextField,
  buildSelectField,
} from '../dom.js';
import {
  AppDefaults,
  OperationalStatuses,
  PersonnelRoles,
  QuestionCategories,
  QuestionMarks,
  TimerModes,
  getCategoryMeta,
  getPersonnelRoleMeta,
} from '../models.js';
import {
  buildFullEvaluationText,
  copyTextToClipboard,
  formatDatePtBr,
  sharePlainText,
} from '../formatters.js';
import * as fb from '../firebase.js';

function playBeepAlert() {
  try {
    const AudioCtx = window.AudioContext || window.webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    [0, 0.25].forEach((delay) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'square';
      osc.frequency.value = 880;
      gain.gain.value = 0.08;
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(ctx.currentTime + delay);
      osc.stop(ctx.currentTime + delay + 0.16);
    });
  } catch {
    // Ignore audio restrictions
  }
}

export function createEvaluationController() {
  let timerInterval = null;

  const form = {
    editId: null,
    candidateName: '',
    candidateRank: '',
    candidatePassportId: '',
    selectedRole: 'EFETIVO',
    selectedDivision: '',
    theoreticalNotes: '',
    operationalStatus: 'EM_AVALIACAO',
    operationalNotes: '',
    questionsPerCategory: 5,
    started: false,
    drawnQuestions: [],
    timerMode: TimerModes.REGRESSIVO,
    displaySeconds: AppDefaults.DEFAULT_TIMER_MINUTES * 60,
    timerRunning: false,
    hasUserInteractedTimer: false,
    saving: false,
  };

  function stopTimer() {
    if (timerInterval) {
      clearInterval(timerInterval);
      timerInterval = null;
    }
    form.timerRunning = false;
  }

  function resetForNew(appState) {
    stopTimer();
    const divOpts = appState.divisions.map((d) => d.name);
    const defaultDiv = appState.activeInstructor?.division || divOpts[0] || 'OP RAIO';
    const defaultMode = appState.settings.timerMode || TimerModes.REGRESSIVO;
    const mins = Math.min(
      AppDefaults.MAX_TIMER_MINUTES,
      Math.max(AppDefaults.MIN_TIMER_MINUTES, Number(appState.settings.timerDurationMinutes || AppDefaults.DEFAULT_TIMER_MINUTES))
    );

    Object.assign(form, {
      editId: null,
      candidateName: '',
      candidateRank: '',
      candidatePassportId: '',
      selectedRole: 'EFETIVO',
      selectedDivision: defaultDiv,
      theoreticalNotes: '',
      operationalStatus: 'EM_AVALIACAO',
      operationalNotes: '',
      questionsPerCategory: 5,
      started: false,
      drawnQuestions: [],
      timerMode: defaultMode,
      displaySeconds: defaultMode === TimerModes.REGRESSIVO ? mins * 60 : 0,
      timerRunning: false,
      hasUserInteractedTimer: false,
      saving: false,
    });
  }

  function loadForEdit(ev, appState) {
    stopTimer();
    const defaultMode = appState.settings.timerMode || TimerModes.REGRESSIVO;
    const mins = Math.min(
      AppDefaults.MAX_TIMER_MINUTES,
      Math.max(AppDefaults.MIN_TIMER_MINUTES, Number(appState.settings.timerDurationMinutes || AppDefaults.DEFAULT_TIMER_MINUTES))
    );
    const drawn = (ev.questionResults || []).map((q) => ({ ...q }));
    const inferred = drawn.length > 0 ? Math.min(10, Math.max(1, Math.floor(drawn.length / 4))) : 5;

    Object.assign(form, {
      editId: ev.id,
      candidateName: ev.candidateName || '',
      candidateRank: ev.candidateRank || '',
      candidatePassportId: ev.candidatePassportId || '',
      selectedRole: getPersonnelRoleMeta(ev.candidateRole).name,
      selectedDivision: ev.division || appState.divisions[0]?.name || 'OP RAIO',
      theoreticalNotes: ev.theoreticalNotes || '',
      operationalStatus: ev.operationalStatus || 'EM_AVALIACAO',
      operationalNotes: ev.operationalNotes || '',
      questionsPerCategory: inferred,
      started: true,
      drawnQuestions: drawn,
      timerMode: defaultMode,
      displaySeconds: defaultMode === TimerModes.REGRESSIVO ? mins * 60 : 0,
      timerRunning: false,
      hasUserInteractedTimer: false,
      saving: false,
    });
  }

  function formatClock(sec) {
    const s = Math.max(0, Math.trunc(sec));
    const mm = String(Math.floor(s / 60)).padStart(2, '0');
    const ss = String(s % 60).padStart(2, '0');
    return `${mm}:${ss}`;
  }

  function drawBalancedQuestions(allQuestions) {
    const perCat = form.questionsPerCategory;
    const targetTotal = Math.min(40, Math.max(4, perCat * QuestionCategories.length));
    const picked = [];
    const shuffle = (arr) => {
      const copy = [...arr];
      for (let i = copy.length - 1; i > 0; i--) {
        const j = Math.floor(Math.random() * (i + 1));
        [copy[i], copy[j]] = [copy[j], copy[i]];
      }
      return copy;
    };

    for (const cat of QuestionCategories) {
      const pool = shuffle(allQuestions.filter((q) => q.category === cat.name));
      for (const q of pool.slice(0, perCat)) {
        picked.push({
          prompt: q.prompt,
          answer: q.answer,
          result: 'PENDENTE',
          category: q.category,
        });
      }
    }

    if (picked.length < targetTotal) {
      const usedPrompts = new Set(picked.map((p) => p.prompt));
      const extras = shuffle(allQuestions.filter((q) => !usedPrompts.has(q.prompt)));
      for (const q of extras.slice(0, targetTotal - picked.length)) {
        picked.push({
          prompt: q.prompt,
          answer: q.answer,
          result: 'PENDENTE',
          category: q.category,
        });
      }
    }
    form.drawnQuestions = picked;
  }

  function render(container, appState, onNavigate) {
    clear(container);

    const divisionOptions = appState.divisions.length > 0
      ? appState.divisions.map((d) => d.name)
      : ['OP RAIO', 'OP ROTA'];
    if (!form.selectedDivision || !divisionOptions.includes(form.selectedDivision)) {
      form.selectedDivision = appState.activeInstructor?.division || divisionOptions[0];
    }

    const safeDefaultMinutes = Math.min(
      AppDefaults.MAX_TIMER_MINUTES,
      Math.max(AppDefaults.MIN_TIMER_MINUTES, Number(appState.settings.timerDurationMinutes || AppDefaults.DEFAULT_TIMER_MINUTES))
    );

    if (!form.hasUserInteractedTimer && !form.timerRunning) {
      form.timerMode = appState.settings.timerMode || TimerModes.REGRESSIVO;
      form.displaySeconds = form.timerMode === TimerModes.REGRESSIVO ? safeDefaultMinutes * 60 : 0;
    }

    const evaluatorName = appState.activeInstructor?.fullName || appState.user?.displayName || 'AVALIADOR INTERNO';
    const evaluatorQra = appState.activeInstructor?.qra || 'COMANDO';

    const root = el('div', { className: 'stack-md' });
    root.appendChild(buildTopBar(() => {
      stopTimer();
      onNavigate('home');
    }));

    // Sticky Timer Bar
    const clockNode = el('span', { className: 'timer-clock' }, formatClock(form.displaySeconds));
    const timerModeBadge = el('span', { className: 'badge red' }, form.timerMode);
    const playPauseBtn = el('button', {
      type: 'button',
      className: 'btn btn-red btn-sm',
      onClick: () => {
        form.hasUserInteractedTimer = true;
        if (form.timerRunning) {
          stopTimer();
          playPauseBtn.textContent = 'INICIAR';
        } else {
          if (form.timerMode === TimerModes.REGRESSIVO && form.displaySeconds <= 0) {
            form.displaySeconds = safeDefaultMinutes * 60;
          }
          startTick();
          playPauseBtn.textContent = 'PAUSAR';
        }
        updateClockVisual();
      },
    }, form.timerRunning ? 'PAUSAR' : 'INICIAR');

    function updateClockVisual() {
      clockNode.textContent = formatClock(form.displaySeconds);
      clockNode.classList.toggle(
        'critical',
        form.timerMode === TimerModes.REGRESSIVO && form.displaySeconds <= 60
      );
    }

    function startTick() {
      if (timerInterval) clearInterval(timerInterval);
      form.timerRunning = true;
      timerInterval = setInterval(() => {
        if (!form.timerRunning) return;
        if (form.timerMode === TimerModes.REGRESSIVO) {
          form.displaySeconds = Math.max(0, form.displaySeconds - 1);
          updateClockVisual();
          if (form.displaySeconds <= 0) {
            stopTimer();
            playPauseBtn.textContent = 'INICIAR';
            playBeepAlert();
            showToast('Tempo do cronômetro esgotado!', 'info');
          }
        } else {
          form.displaySeconds++;
          updateClockVisual();
        }
      }, 1000);
    }

    if (form.timerRunning && !timerInterval) startTick();
    updateClockVisual();

    const timerWrap = el(
      'div',
      { className: 'sticky-timer-wrap' },
      el(
        'div',
        { className: 'timer-bar' },
        el(
          'div',
          { className: 'row-gap' },
          timerModeBadge,
          clockNode
        ),
        el(
          'div',
          { className: 'row-gap' },
          playPauseBtn,
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            onClick: () => {
              form.hasUserInteractedTimer = true;
              stopTimer();
              form.displaySeconds = form.timerMode === TimerModes.REGRESSIVO ? safeDefaultMinutes * 60 : 0;
              playPauseBtn.textContent = 'INICIAR';
              updateClockVisual();
            },
          }, 'ZERAR'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            onClick: () => {
              form.hasUserInteractedTimer = true;
              stopTimer();
              form.timerMode = form.timerMode === TimerModes.REGRESSIVO ? TimerModes.PROGRESSIVO : TimerModes.REGRESSIVO;
              form.displaySeconds = form.timerMode === TimerModes.REGRESSIVO ? safeDefaultMinutes * 60 : 0;
              timerModeBadge.textContent = form.timerMode;
              playPauseBtn.textContent = 'INICIAR';
              updateClockVisual();
            },
          }, 'MODO')
        )
      )
    );
    root.appendChild(timerWrap);

    root.appendChild(
      buildSectionHeader(
        'SETOR OP-01',
        form.editId ? 'EDITAR AVALIAÇÃO' : 'INICIAR AVALIAÇÃO',
        'Aplicação de prova teórica e avaliação operacional de campo.'
      )
    );

    const occupiedWarningBox = el('div', { className: 'alert-box warn', style: 'display:none' });

    function refreshOccupyingWarning() {
      const roleMeta = getPersonnelRoleMeta(form.selectedRole);
      if (!roleMeta.isUniqueSeat) {
        occupiedWarningBox.style.display = 'none';
        return;
      }
      const cleanName = form.candidateName.trim().toLowerCase();
      const occ = appState.personnel.find((m) =>
        String(m.division || '').toLowerCase() === form.selectedDivision.toLowerCase() &&
        getPersonnelRoleMeta(m.role).name === roleMeta.name &&
        String(m.fullName || '').trim().toLowerCase() !== cleanName
      );
      if (occ) {
        occupiedWarningBox.textContent = `Atenção: ${occ.fullName} (${occ.rank}) já ocupa ${roleMeta.label} em ${form.selectedDivision}.`;
        occupiedWarningBox.style.display = 'flex';
      } else {
        occupiedWarningBox.style.display = 'none';
      }
    }

    const setupCard = el('section', { className: 'tactical-card red-top stack-md' });
    setupCard.appendChild(el('span', { className: 'sector-code' }, 'DADOS DO CANDIDATO'));
    setupCard.appendChild(
      buildTextField({
        label: 'NOME DO CANDIDATO',
        value: form.candidateName,
        placeholder: 'Ex.: Isis Klavamuti',
        onInput: (v) => {
          form.candidateName = v;
          refreshOccupyingWarning();
        },
      })
    );
    setupCard.appendChild(
      buildTextField({
        label: 'PATENTE OU GRADUAÇÃO',
        value: form.candidateRank,
        placeholder: 'Ex.: Soldado, Cabo, Sargento',
        onInput: (v) => { form.candidateRank = v; },
      })
    );
    setupCard.appendChild(
      buildTextField({
        label: 'ID / PASSAPORTE OU QRA (OPCIONAL)',
        value: form.candidatePassportId,
        placeholder: 'Ex.: ID 123 ou QRA 01',
        onInput: (v) => { form.candidatePassportId = v; },
      })
    );
    setupCard.appendChild(
      buildSelectField({
        label: 'DIVISÃO OPERACIONAL',
        value: form.selectedDivision,
        options: divisionOptions,
        onChange: (v) => {
          form.selectedDivision = v;
          refreshOccupyingWarning();
        },
      })
    );
    setupCard.appendChild(
      buildSelectField({
        label: 'FUNÇÃO NA DIVISÃO',
        value: form.selectedRole,
        options: PersonnelRoles.map((r) => ({ value: r.name, label: r.label })),
        onChange: (v) => {
          form.selectedRole = v;
          refreshOccupyingWarning();
        },
      })
    );
    setupCard.appendChild(occupiedWarningBox);
    refreshOccupyingWarning();

    const perCatLabel = el('span', { className: 'stepper-val' }, `${form.questionsPerCategory}`);
    const stepperInfo = el('span', { className: 'section-subtitle' }, `${form.questionsPerCategory * 4} questões no total (${form.questionsPerCategory} por categoria)`);

    function syncQtyLabels() {
      perCatLabel.textContent = String(form.questionsPerCategory);
      stepperInfo.textContent = `${form.questionsPerCategory * 4} questões no total (${form.questionsPerCategory} por categoria)`;
      const drawBtn = root.querySelector('#eval-draw-btn');
      if (drawBtn) drawBtn.textContent = `SORTEAR ${form.questionsPerCategory * 4} PERGUNTAS`;
    }

    setupCard.appendChild(
      el(
        'div',
        { className: 'stepper' },
        el(
          'div',
          { className: 'stack-sm', style: 'gap:2px' },
          el('span', { className: 'field-label' }, 'QUANTIDADE POR CATEGORIA'),
          stepperInfo
        ),
        el(
          'div',
          { className: 'stepper-controls' },
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            onClick: () => {
              if (form.questionsPerCategory > 1) {
                form.questionsPerCategory--;
                syncQtyLabels();
              }
            },
          }, '−'),
          perCatLabel,
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            onClick: () => {
              if (form.questionsPerCategory < 10) {
                form.questionsPerCategory++;
                syncQtyLabels();
              }
            },
          }, '+')
        )
      )
    );

    setupCard.appendChild(
      el(
        'div',
        { className: 'tactical-card', style: 'background:var(--bg-input);padding:12px' },
        el('div', { className: 'field-label' }, 'AVALIADOR RESPONSÁVEL'),
        el('div', { style: 'margin-top:4px;font-weight:600' }, `${evaluatorName} (${evaluatorQra})`)
      )
    );

    if (!form.started) {
      setupCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-red btn-full',
          onClick: () => {
            if (form.candidateName.trim().length < 2 || !form.candidateRank.trim()) {
              showToast('Informe nome e patente do candidato antes de iniciar.');
              return;
            }
            form.started = true;
            if (form.drawnQuestions.length === 0) {
              drawBalancedQuestions(appState.questions);
            }
            form.hasUserInteractedTimer = true;
            startTick();
            render(container, appState, onNavigate);
          },
        }, '▶ INICIAR AVALIAÇÃO')
      );
      setupCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: () => {
            stopTimer();
            onNavigate('home');
          },
        }, '← VOLTAR À TELA INICIAL')
      );
    }

    root.appendChild(setupCard);

    if (form.started) {
      // Dynamic Theoretical & Operational Stages
      const theoCard = el('section', { className: 'tactical-card stack-md' });
      const scoreSummaryBox = el('div', { className: 'tactical-card stack-sm', style: 'background:var(--bg-input);padding:12px' });
      const questionsListWrap = el('div', { className: 'stack-md' });

      function computeStats() {
        const total = form.drawnQuestions.length;
        const correct = form.drawnQuestions.filter((q) => q.result === 'ACERTOU').length;
        const wrong = form.drawnQuestions.filter((q) => q.result === 'ERROU').length;
        const pending = form.drawnQuestions.filter((q) => q.result === 'PENDENTE').length;
        const pct = total > 0 ? (correct * 100) / total : 0;
        const approved = total > 0 && pct >= 70;
        return { total, correct, wrong, pending, pct, approved };
      }

      function renderScoreSummary() {
        clear(scoreSummaryBox);
        const { total, correct, wrong, pending, pct, approved } = computeStats();
        if (total === 0) {
          scoreSummaryBox.appendChild(el('span', { className: 'section-subtitle' }, 'Clique em "SORTEAR PERGUNTAS" para gerar a prova.'));
          return;
        }
        scoreSummaryBox.appendChild(
          el(
            'div',
            { className: 'row-between' },
            el('span', {
              className: 'sector-code',
              style: `color:${approved ? 'var(--green-ok)' : 'var(--red-primary)'}`,
            }, approved ? 'TEÓRICA: APROVADO' : 'TEÓRICA: EM PROGRESSO / REPROVADO'),
            el('strong', { style: 'font-family:var(--font-mono)' }, `${pct.toFixed(1)}%`)
          )
        );
        scoreSummaryBox.appendChild(
          el('div', { className: 'section-subtitle' }, `${correct} acertos • ${wrong} erros • ${pending} pendentes`)
        );
        scoreSummaryBox.appendChild(
          el(
            'div',
            { className: 'progress-track' },
            el('div', {
              className: `progress-fill ${approved ? 'green' : ''}`,
              style: `width:${Math.min(100, Math.max(0, pct))}%`,
            })
          )
        );
      }

      function renderQuestionsList() {
        clear(questionsListWrap);
        form.drawnQuestions.forEach((item, idx) => {
          const catMeta = getCategoryMeta(item.category);
          const itemBox = el('div', { className: 'stack-sm' });
          itemBox.appendChild(el('span', { className: 'sector-code' }, catMeta.title));
          itemBox.appendChild(el('strong', { style: 'font-size:15px' }, `${idx + 1}. ${item.prompt}`));
          itemBox.appendChild(el('span', { className: 'section-subtitle' }, `R . ${item.answer}`));

          const marksRow = el('div', { className: 'row-gap', style: 'margin-top:4px' });
          QuestionMarks.forEach((mark) => {
            const active = item.result === mark.name;
            const toneClass = mark.name === 'ACERTOU' ? 'green' : (mark.name === 'PENDENTE' ? 'warn' : '');
            marksRow.appendChild(
              el('button', {
                type: 'button',
                className: `chip flex-1 ${toneClass} ${active ? 'selected' : ''}`,
                onClick: () => {
                  item.result = mark.name;
                  renderScoreSummary();
                  renderQuestionsList();
                },
              }, mark.label.toUpperCase())
            );
          });
          itemBox.appendChild(marksRow);
          if (idx < form.drawnQuestions.length - 1) {
            itemBox.appendChild(el('hr', { className: 'divider', style: 'margin-top:6px' }));
          }
          questionsListWrap.appendChild(itemBox);
        });
      }

      const activeTotalGoal = form.drawnQuestions.length || form.questionsPerCategory * 4;
      const minHitsGoal = Math.ceil(activeTotalGoal * 0.7);

      theoCard.appendChild(el('span', { className: 'sector-code' }, 'ETAPA 01 • CONHECIMENTO'));
      theoCard.appendChild(el('h2', { className: 'section-title', style: 'font-size:20px' }, 'AVALIAÇÃO TEÓRICA'));
      theoCard.appendChild(
        el('p', { className: 'section-subtitle' }, `${activeTotalGoal} perguntas • ${form.questionsPerCategory} por categoria • Aprovação: ${minHitsGoal} acertos (mínimo de 70%)`)
      );
      theoCard.appendChild(
        el('button', {
          id: 'eval-draw-btn',
          type: 'button',
          className: 'btn btn-red btn-full',
          onClick: () => {
            drawBalancedQuestions(appState.questions);
            renderScoreSummary();
            renderQuestionsList();
          },
        }, `SORTEAR ${form.questionsPerCategory * 4} PERGUNTAS`)
      );
      theoCard.appendChild(scoreSummaryBox);
      theoCard.appendChild(questionsListWrap);
      theoCard.appendChild(
        buildTextField({
          label: 'OBSERVAÇÕES TEÓRICAS',
          value: form.theoreticalNotes,
          placeholder: 'Observações sobre a avaliação teórica...',
          multiline: true,
          rows: 3,
          onInput: (v) => { form.theoreticalNotes = v; },
        })
      );
      renderScoreSummary();
      renderQuestionsList();
      root.appendChild(theoCard);

      // ETAPA 02: OPERACIONAL
      const opCard = el('section', { className: 'tactical-card red-top stack-md' });
      opCard.appendChild(el('span', { className: 'sector-code' }, 'ETAPA 02 • CAMPO'));
      opCard.appendChild(el('h2', { className: 'section-title', style: 'font-size:20px' }, 'AVALIAÇÃO OPERACIONAL'));
      opCard.appendChild(el('p', { className: 'section-subtitle' }, 'Registro da conduta tática, postura e execução prática do candidato.'));
      opCard.appendChild(el('span', { className: 'field-label' }, 'RESULTADO'));

      const statusBtnsWrap = el('div', { className: 'stack-sm' });
      function renderStatusButtons() {
        clear(statusBtnsWrap);
        OperationalStatuses.forEach((st) => {
          const selected = form.operationalStatus === st.name;
          statusBtnsWrap.appendChild(
            el('button', {
              type: 'button',
              className: `chip btn-full ${st.tone === 'green' ? 'green' : (st.tone === 'warn' ? 'warn' : '')} ${selected ? 'selected' : ''}`,
              style: 'min-height:46px',
              onClick: () => {
                form.operationalStatus = st.name;
                renderStatusButtons();
              },
            }, st.label)
          );
        });
      }
      renderStatusButtons();
      opCard.appendChild(statusBtnsWrap);
      opCard.appendChild(
        buildTextField({
          label: 'OBSERVAÇÕES OPERACIONAIS',
          value: form.operationalNotes,
          placeholder: 'Registre desempenho prático, disciplina tática, tempo de resposta e observações de campo...',
          multiline: true,
          rows: 4,
          onInput: (v) => { form.operationalNotes = v; },
        })
      );
      root.appendChild(opCard);

      function buildReportPayload() {
        const stats = computeStats();
        return {
          candidateName: form.candidateName.trim().toUpperCase(),
          candidateRank: form.candidateRank.trim(),
          candidatePassportId: form.candidatePassportId.trim().toUpperCase(),
          candidateRole: form.selectedRole,
          division: form.selectedDivision,
          evaluatorName,
          evaluatorQra,
          dateText: formatDatePtBr(),
          scorePercent: Math.trunc(stats.pct),
          correctCount: stats.correct,
          wrongCount: stats.wrong,
          pendingCount: stats.pending,
          theoreticalStatus: stats.approved ? 'APROVADO' : 'REPROVADO',
          theoreticalNotes: form.theoreticalNotes,
          operationalStatus: form.operationalStatus,
          operationalNotes: form.operationalNotes,
          questionResults: form.drawnQuestions,
        };
      }

      root.appendChild(
        el(
          'div',
          { className: 'row-gap' },
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: async () => {
              const txt = buildFullEvaluationText(buildReportPayload());
              await copyTextToClipboard(txt);
              showToast('Avaliação completa copiada.', 'ok');
            },
          }, 'COPIAR COMPLETA'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: async () => {
              const txt = buildFullEvaluationText(buildReportPayload());
              const res = await sharePlainText(`TAFF Operacional — ${form.candidateName || 'Avaliação'}`, txt);
              if (res === 'copied') showToast('Avaliação copiada para compartilhar.', 'ok');
            },
          }, 'COMPARTILHAR')
        )
      );

      const saveBtn = el('button', {
        type: 'button',
        className: 'btn btn-red btn-full',
        disabled: form.saving,
        onClick: async () => {
          if (form.candidateName.trim().length < 2 || !form.candidateRank.trim()) {
            showToast('Informe nome e patente do candidato.');
            return;
          }
          form.saving = true;
          saveBtn.disabled = true;
          saveBtn.textContent = 'SALVANDO...';
          try {
            const wasEdit = Boolean(form.editId);
            await fb.saveEvaluation({
              evaluationId: form.editId,
              candidateName: form.candidateName,
              candidateRank: form.candidateRank,
              candidatePassportId: form.candidatePassportId,
              candidateRole: form.selectedRole,
              division: form.selectedDivision,
              evaluatorName,
              evaluatorQra,
              theoreticalNotes: form.theoreticalNotes,
              operationalStatus: form.operationalStatus,
              operationalNotes: form.operationalNotes,
              questionResults: form.drawnQuestions,
            });
            stopTimer();
            showToast(wasEdit ? 'Avaliação atualizada no histórico global!' : 'Avaliação salva no histórico e efetivos!', 'ok');
            onNavigate('history');
          } catch (err) {
            form.saving = false;
            saveBtn.disabled = false;
            saveBtn.textContent = form.editId ? 'ATUALIZAR AVALIAÇÃO NO HISTÓRICO' : 'REGISTRAR AVALIAÇÃO NO HISTÓRICO';
            showToast(err?.message || 'Erro ao salvar avaliação.');
          }
        },
      }, form.editId ? 'ATUALIZAR AVALIAÇÃO NO HISTÓRICO' : 'REGISTRAR AVALIAÇÃO NO HISTÓRICO');

      root.appendChild(saveBtn);
      root.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: () => {
            stopTimer();
            onNavigate('home');
          },
        }, '← VOLTAR À TELA INICIAL')
      );
    }

    container.appendChild(root);
  }

  return { resetForNew, loadForEdit, stopTimer, render };
}
