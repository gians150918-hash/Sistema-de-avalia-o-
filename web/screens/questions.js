import {
  el,
  clear,
  showToast,
  openModal,
  buildTopBar,
  buildSectionHeader,
  buildAdminActiveBanner,
  buildTextField,
  promptAdminUnlockModal,
} from '../dom.js';
import {
  QuestionCategories,
  QuestionDuplicateDetector,
  getCategoryMeta,
} from '../models.js';
import * as fb from '../firebase.js';

export function createQuestionsController() {
  const ui = {
    selectedCategory: 'REGRAS_RP',
    searchQuery: '',
    filterOnlyDuplicates: false,
  };

  function openQuestionEditor(appState, initial = null) {
    let prompt = initial?.prompt || '';
    let answer = initial?.answer || '';
    const catMeta = getCategoryMeta(ui.selectedCategory);

    const dupPromptWarn = el('div', { className: 'alert-box warn', style: 'display:none' });
    const dupAnswerWarn = el('div', { className: 'alert-box warn', style: 'display:none' });
    const errText = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });

    function refreshWarnings() {
      const mPrompt = QuestionDuplicateDetector.findPromptMatch(prompt, appState.questions, initial?.id || null);
      if (mPrompt) {
        dupPromptWarn.textContent = `Pergunta já cadastrada em ${getCategoryMeta(mPrompt.category).title}.`;
        dupPromptWarn.style.display = 'flex';
      } else {
        dupPromptWarn.style.display = 'none';
      }
      const mAnswer = QuestionDuplicateDetector.findAnswerMatch(answer, appState.questions, initial?.id || null);
      if (mAnswer) {
        dupAnswerWarn.textContent = `Resposta idêntica já existe em ${getCategoryMeta(mAnswer.category).title} ("${String(mAnswer.prompt || '').slice(0, 55)}").`;
        dupAnswerWarn.style.display = 'flex';
      } else {
        dupAnswerWarn.style.display = 'none';
      }
    }

    const promptField = buildTextField({
      label: 'PERGUNTA',
      value: prompt,
      placeholder: 'Ex.: Qual a infração 1.12?',
      multiline: true,
      rows: 2,
      onInput: (v) => {
        prompt = v;
        errText.style.display = 'none';
        refreshWarnings();
      },
    });
    const answerField = buildTextField({
      label: 'RESPOSTA ESPERADA',
      value: answer,
      placeholder: 'Ex.: Ataque a policial.',
      multiline: true,
      rows: 3,
      onInput: (v) => {
        answer = v;
        errText.style.display = 'none';
        refreshWarnings();
      },
    });

    refreshWarnings();
    openModal({
      title: initial ? 'EDITAR PERGUNTA' : `NOVA PERGUNTA • ${catMeta.code}`,
      bodyNodes: [promptField, dupPromptWarn, answerField, dupAnswerWarn, errText],
      confirmLabel: 'SALVAR',
      onConfirm: async () => {
        if (prompt.trim().length < 3 || !answer.trim()) {
          errText.textContent = 'Preencha a pergunta (mín. 3 caracteres) e a resposta.';
          errText.style.display = 'block';
          return false;
        }
        try {
          await fb.saveQuestion({
            questionId: initial?.id || null,
            category: ui.selectedCategory,
            prompt,
            answer,
          });
          showToast(initial ? 'Pergunta atualizada!' : 'Pergunta adicionada ao banco global!', 'ok');
          return true;
        } catch (err) {
          errText.textContent = err?.message || 'Erro ao salvar pergunta.';
          errText.style.display = 'block';
          return false;
        }
      },
    });
  }

  function openImportDialog(appState) {
    let rawText = '';
    const catMeta = getCategoryMeta(ui.selectedCategory);
    const previewBox = el('div', { className: 'tactical-card', style: 'padding:10px;background:var(--bg-input);display:none' });
    const errText = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });

    function refreshPreview() {
      if (!rawText.trim()) {
        previewBox.style.display = 'none';
        return;
      }
      const p = QuestionDuplicateDetector.previewBulkImport(rawText, appState.questions);
      if (p.totalParsed === 0) {
        previewBox.style.display = 'none';
        return;
      }
      previewBox.style.display = 'block';
      previewBox.style.borderColor = p.duplicateCount > 0 ? 'var(--amber-warn)' : 'var(--border-subtle)';
      previewBox.style.color = p.duplicateCount > 0 ? 'var(--amber-warn)' : 'var(--text-main)';
      previewBox.style.fontSize = '12px';
      previewBox.style.fontWeight = '600';
      previewBox.textContent = `Detectadas: ${p.totalParsed} • Novas: ${p.uniqueNewCount} • Repetidas (puladas): ${p.duplicateCount}`;
    }

    openModal({
      title: `IMPORTAR TEXTO • ${catMeta.title}`,
      bodyNodes: [
        el('p', { className: 'section-subtitle' }, 'Cole perguntas no formato "Pergunta | Resposta" (uma por linha) ou blocos "P: ..." / "R: ...". Repetidas serão ignoradas automaticamente.'),
        buildTextField({
          label: 'CONTEÚDO',
          placeholder: 'O que significa Código 04? | Alta intensidade.',
          multiline: true,
          rows: 6,
          onInput: (v) => {
            rawText = v;
            errText.style.display = 'none';
            refreshPreview();
          },
        }),
        previewBox,
        errText,
      ],
      confirmLabel: 'IMPORTAR',
      onConfirm: async () => {
        const pairs = QuestionDuplicateDetector.parseBulkQaText(rawText);
        if (pairs.length === 0) {
          errText.textContent = 'Nenhuma pergunta válida reconhecida.';
          errText.style.display = 'block';
          return false;
        }
        try {
          const res = await fb.importQuestions(ui.selectedCategory, pairs);
          if (res.skippedDuplicateCount > 0) {
            showToast(`Importadas ${res.importedCount} nova(s); ${res.skippedDuplicateCount} repetida(s) ignorada(s).`, 'ok');
          } else {
            showToast(`${res.importedCount} pergunta(s) importada(s)!`, 'ok');
          }
          return true;
        } catch (err) {
          errText.textContent = err?.message || 'Erro ao importar questões.';
          errText.style.display = 'block';
          return false;
        }
      },
    });
  }

  function openCleanDuplicatesDialog(audit, onSuccessResetFilter) {
    const count = audit.redundantPromptCopyIds.length;
    openModal({
      title: 'LIMPAR PERGUNTAS REPETIDAS',
      confirmLabel: `REMOVER (${count})`,
      confirmTone: 'warn',
      bodyNodes: [
        el('p', { className: 'section-subtitle' }, `Serão removidas ${count} cópia(s) repetida(s) do banco global, preservando automaticamente o registro mais antigo de cada pergunta.`),
      ],
      onConfirm: async () => {
        try {
          const removed = await fb.deleteQuestionsBatch(audit.redundantPromptCopyIds);
          onSuccessResetFilter();
          showToast(`${removed} cópia(s) repetida(s) removida(s)!`, 'ok');
          return true;
        } catch (err) {
          showToast(err?.message || 'Erro ao limpar perguntas repetidas.');
          return false;
        }
      },
    });
  }

  function render(container, appState, onNavigate, actions) {
    clear(container);
    const root = el('div', { className: 'stack-md' });

    root.appendChild(buildTopBar(() => onNavigate('home')));
    root.appendChild(
      buildSectionHeader(
        'SETOR OP-02',
        'BANCO DE QUESTÕES',
        'Banco global sincronizado • Verificação automática de repetições.'
      )
    );

    if (appState.adminUnlocked) {
      root.appendChild(buildAdminActiveBanner(actions.lockAdmin));
    } else {
      root.appendChild(
        el(
          'section',
          { className: 'tactical-card stack-sm' },
          el('span', { className: 'sector-code' }, 'MODO LEITURA • DESBLOQUEIE PARA EDITAR'),
          el('p', { className: 'section-subtitle' }, 'Você pode consultar o banco compartilhado livremente ou autenticar como administrador para adicionar, importar ou limpar questões.'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-full',
            onClick: () => promptAdminUnlockModal({
              subtitle: 'Digite o PIN tático do administrador para liberar a edição.',
              onUnlock: actions.unlockAdmin,
            }),
          }, 'DESBLOQUEAR ADMIN')
        )
      );
    }

    const audit = QuestionDuplicateDetector.audit(appState.questions);
    if (audit.hasAnyDuplicates) {
      const parts = [];
      if (audit.redundantPromptCopyIds.length > 0) {
        parts.push(`${audit.redundantPromptCopyIds.length} cópia(s) de pergunta repetida`);
      }
      if (audit.answerOnlyConflictCount > 0) {
        parts.push(`${audit.answerOnlyConflictCount} questão(ões) com resposta idêntica`);
      }

      const banner = el(
        'section',
        { className: 'tactical-card warn-border stack-sm' },
        el('span', { className: 'sector-code', style: 'color:var(--amber-warn)' }, '⚠ AUDITORIA • REPETIÇÕES DETECTADAS'),
        el('p', { style: 'margin:0;font-size:14px' }, parts.join(' • ') || 'Foram detectados itens repetidos.'),
        el(
          'div',
          { className: 'row-wrap' },
          el('button', {
            type: 'button',
            className: `chip warn ${ui.filterOnlyDuplicates ? 'selected' : ''}`,
            onClick: () => {
              ui.filterOnlyDuplicates = !ui.filterOnlyDuplicates;
              render(container, appState, onNavigate, actions);
            },
          }, ui.filterOnlyDuplicates ? 'MOSTRAR TODAS' : 'FILTRAR REPETIDAS')
        )
      );

      if (audit.redundantPromptCopyIds.length > 0) {
        if (appState.adminUnlocked) {
          banner.appendChild(
            el('button', {
              type: 'button',
              className: 'btn btn-outline warn-border btn-full',
              onClick: () => openCleanDuplicatesDialog(audit, () => {
                ui.filterOnlyDuplicates = false;
              }),
            }, `LIMPAR REPETIDAS (${audit.redundantPromptCopyIds.length})`)
          );
        } else {
          banner.appendChild(
            el('p', { className: 'section-subtitle', style: 'font-size:12px' }, 'Desbloqueie o modo Admin para remover cópias duplicadas automaticamente.')
          );
        }
      }
      root.appendChild(banner);
    }

    // 4 Category Cards
    QuestionCategories.forEach((cat) => {
      const catList = appState.questions.filter((q) => q.category === cat.name);
      const dupCount = catList.filter((q) => audit.duplicatePromptIds.has(q.id) || audit.duplicateAnswerIds.has(q.id)).length;
      const selected = ui.selectedCategory === cat.name;

      const card = el(
        'button',
        {
          type: 'button',
          className: `menu-card ${selected ? 'featured' : ''}`,
          style: 'flex-direction:column;align-items:stretch;gap:6px',
          onClick: () => {
            ui.selectedCategory = cat.name;
            render(container, appState, onNavigate, actions);
          },
        },
        el(
          'div',
          { className: 'row-between' },
          el('span', { className: 'sector-code' }, `${cat.code.slice(0, 3)} - ${cat.code.slice(-2)}`),
          el(
            'div',
            { className: 'row-gap', style: 'gap:6px' },
            dupCount > 0 ? el('span', { className: 'badge warn' }, `${dupCount} REP.`) : null,
            el('span', { className: `badge ${selected ? 'red' : ''}` }, `${catList.length} PERGUNTAS`)
          )
        ),
        el('div', { className: 'menu-card-title' }, cat.title),
        el('div', { className: 'menu-card-desc' }, cat.description)
      );
      root.appendChild(card);
    });

    // Active Category List Card
    const activeCat = getCategoryMeta(ui.selectedCategory);
    const activeCatQuestions = appState.questions.filter((q) => q.category === activeCat.name);
    const listWrap = el('div', { className: 'stack-sm' });

    function renderListItems() {
      clear(listWrap);
      const qLower = ui.searchQuery.trim().toLowerCase();
      const filtered = activeCatQuestions
        .filter((q) => !ui.filterOnlyDuplicates || audit.duplicatePromptIds.has(q.id) || audit.duplicateAnswerIds.has(q.id))
        .filter((q) => !qLower || String(q.prompt || '').toLowerCase().includes(qLower) || String(q.answer || '').toLowerCase().includes(qLower));

      if (filtered.length === 0) {
        listWrap.appendChild(
          el(
            'p',
            { className: 'section-subtitle', style: 'text-align:center;padding:18px 0' },
            ui.filterOnlyDuplicates
              ? 'Nenhuma pergunta ou resposta repetida nesta categoria.'
              : 'Nenhuma pergunta encontrada nesta categoria.'
          )
        );
        return;
      }

      filtered.forEach((q, idx) => {
        const isDupP = audit.duplicatePromptIds.has(q.id);
        const isDupA = audit.duplicateAnswerIds.has(q.id);

        const row = el('div', { className: 'stack-sm', style: 'padding:10px 0' });
        if (isDupP || isDupA) {
          row.appendChild(
            el(
              'div',
              { className: 'row-wrap' },
              isDupP ? el('span', { className: 'badge warn' }, 'PERGUNTA REPETIDA') : null,
              isDupA ? el('span', { className: 'badge warn' }, 'RESPOSTA REPETIDA') : null
            )
          );
        }

        const headerRow = el(
          'div',
          { className: 'row-between', style: 'align-items:flex-start' },
          el(
            'div',
            { className: 'flex-1 stack-sm', style: 'gap:4px' },
            el('strong', { style: 'font-size:15px' }, `${idx + 1}. ${q.prompt}`),
            el('span', { className: 'section-subtitle' }, `R . ${q.answer}`)
          ),
          appState.adminUnlocked
            ? el(
                'div',
                { className: 'row-gap', style: 'gap:2px' },
                el('button', {
                  type: 'button',
                  className: 'icon-btn',
                  title: 'Editar pergunta',
                  onClick: () => openQuestionEditor(appState, q),
                }, '✎'),
                el('button', {
                  type: 'button',
                  className: 'icon-btn danger',
                  title: 'Excluir pergunta',
                  onClick: () => {
                    openModal({
                      title: 'EXCLUIR PERGUNTA',
                      confirmLabel: 'EXCLUIR',
                      bodyNodes: [el('p', { className: 'section-subtitle' }, `Excluir "${q.prompt}" do banco global?`)],
                      onConfirm: async () => {
                        await fb.deleteQuestion(q.id);
                        showToast('Pergunta removida.', 'ok');
                        return true;
                      },
                    });
                  },
                }, '🗑')
              )
            : null
        );
        row.appendChild(headerRow);
        if (idx < filtered.length - 1) row.appendChild(el('hr', { className: 'divider', style: 'margin-top:8px' }));
        listWrap.appendChild(row);
      });
    }

    const activeBox = el(
      'section',
      { className: 'tactical-card red-top stack-md' },
      el('span', { className: 'sector-code' }, `${activeCat.code} • ${activeCatQuestions.length} PERGUNTAS`),
      el('h2', { className: 'section-title', style: 'font-size:20px' }, activeCat.title),
      el('p', { className: 'section-subtitle' }, activeCat.description)
    );

    if (appState.adminUnlocked) {
      activeBox.appendChild(
        el(
          'div',
          { className: 'row-gap' },
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: () => openImportDialog(appState),
          }, 'IMPORTAR TEXTO'),
          el('button', {
            type: 'button',
            className: 'btn btn-red flex-1',
            onClick: () => openQuestionEditor(appState, null),
          }, '+ ADICIONAR')
        )
      );
    } else {
      activeBox.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: () => promptAdminUnlockModal({
            subtitle: 'Digite o PIN tático do administrador para editar o banco de questões.',
            onUnlock: actions.unlockAdmin,
          }),
        }, 'DESBLOQUEAR ADMIN PARA EDITAR')
      );
    }

    activeBox.appendChild(
      buildTextField({
        label: 'FILTRAR NESTA CATEGORIA',
        value: ui.searchQuery,
        placeholder: 'Buscar pergunta ou resposta...',
        onInput: (v) => {
          ui.searchQuery = v;
          renderListItems();
        },
      })
    );
    activeBox.appendChild(el('hr', { className: 'divider' }));
    renderListItems();
    activeBox.appendChild(listWrap);

    root.appendChild(activeBox);
    container.appendChild(root);
  }

  return { render };
}
