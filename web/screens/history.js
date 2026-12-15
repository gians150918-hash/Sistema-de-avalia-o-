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
  promptNewDivisionModal,
  promptDeleteDivisionModal,
} from '../dom.js';
import {
  EvaluationPersonnelLinker,
  getOperationalStatusMeta,
  getPersonnelRoleMeta,
  getQuestionMarkMeta,
  getTheoreticalStatusMeta,
} from '../models.js';
import {
  buildEvaluationSummaryText,
  buildFullEvaluationText,
  copyTextToClipboard,
  formatDatePtBr,
  sharePlainText,
} from '../formatters.js';
import * as fb from '../firebase.js';

export function createHistoryController() {
  const ui = {
    selectedDivisionFilter: null,
    showTrash: false,
    searchQuery: '',
    expandedId: null,
  };

  function openMoveToTrashModal(ev) {
    openModal({
      title: 'MOVER PARA LIXEIRA',
      confirmLabel: 'MOVER PARA LIXEIRA',
      bodyNodes: [
        el('p', { className: 'section-subtitle' }, `Deseja enviar a avaliação de ${ev.candidateName} (${ev.division}) para a lixeira? Você poderá restaurá-la depois.`),
      ],
      onConfirm: async () => {
        await fb.setEvaluationTrashed(ev.id, true);
        if (ui.expandedId === ev.id) ui.expandedId = null;
        showToast('Avaliação movida para a lixeira.', 'ok');
        return true;
      },
    });
  }

  function openPermanentDeleteModal(ev, personnel) {
    const linked = EvaluationPersonnelLinker.findLinkedPersonnel([ev], personnel);
    let removeLinked = false;
    const bodyNodes = [
      el('p', { className: 'section-subtitle' }, `Esta ação apagará definitivamente a avaliação de ${ev.candidateName} (${ev.division}) do banco global e não poderá ser desfeita.`),
    ];
    if (linked.length > 0) {
      const box = el('label', { className: 'check-box-card' });
      const cb = el('input', {
        type: 'checkbox',
        onChange: (e) => {
          removeLinked = e.target.checked;
          box.classList.toggle('checked', removeLinked);
        },
      });
      box.appendChild(cb);
      box.appendChild(el('span', {}, `Remover também ${ev.candidateName} da Lista de Efetivos (OP-05)`));
      bodyNodes.push(box);
    }

    openModal({
      title: 'EXCLUIR PERMANENTEMENTE',
      confirmLabel: 'EXCLUIR DEFINITIVAMENTE',
      bodyNodes,
      onConfirm: async () => {
        const personnelIds = removeLinked ? linked.map((m) => m.id) : [];
        const res = await fb.deleteEvaluationsPermanentlyBatch([ev.id], personnelIds);
        if (ui.expandedId === ev.id) ui.expandedId = null;
        showToast(
          res.deletedPersonnelCount > 0
            ? 'Avaliação e efetivo vinculado removidos definitivamente.'
            : 'Avaliação excluída definitivamente.',
          'ok'
        );
        return true;
      },
    });
  }

  function openEmptyTrashModal(trashedEvaluations, personnel) {
    const linked = EvaluationPersonnelLinker.findLinkedPersonnel(trashedEvaluations, personnel);
    let removeAllLinked = false;
    const bodyNodes = [
      el('p', { className: 'section-subtitle' }, `Serão excluídas definitivamente todas as ${trashedEvaluations.length} avaliação(ões) da lixeira. Essa ação não pode ser desfeita.`),
    ];
    if (linked.length > 0) {
      const box = el('label', { className: 'check-box-card' });
      const cb = el('input', {
        type: 'checkbox',
        onChange: (e) => {
          removeAllLinked = e.target.checked;
          box.classList.toggle('checked', removeAllLinked);
        },
      });
      box.appendChild(cb);
      box.appendChild(el('span', {}, `Remover também os ${linked.length} membro(s) vinculados da Lista de Efetivos (OP-05)`));
      bodyNodes.push(box);
    }

    openModal({
      title: 'ESVAZIAR LIXEIRA',
      confirmLabel: `ESVAZIAR (${trashedEvaluations.length})`,
      bodyNodes,
      onConfirm: async () => {
        const evalIds = trashedEvaluations.map((e) => e.id).filter(Boolean);
        const personnelIds = removeAllLinked ? linked.map((m) => m.id) : [];
        const res = await fb.deleteEvaluationsPermanentlyBatch(evalIds, personnelIds);
        ui.expandedId = null;
        showToast(
          res.deletedPersonnelCount > 0
            ? `Lixeira esvaziada (${res.deletedEvaluationsCount} avaliações e ${res.deletedPersonnelCount} efetivo(s) removidos).`
            : `Lixeira esvaziada (${res.deletedEvaluationsCount} avaliações excluídas).`,
          'ok'
        );
        return true;
      },
    });
  }

  function render(container, appState, onNavigate, actions) {
    clear(container);
    const root = el('div', { className: 'stack-md' });

    const activeEvaluations = appState.evaluations.filter((e) => !e.trashed);
    const trashedEvaluations = appState.evaluations.filter((e) => e.trashed);

    function requestPermanentDelete(ev) {
      if (appState.adminUnlocked) {
        openPermanentDeleteModal(ev, appState.personnel);
      } else {
        promptAdminUnlockModal({
          subtitle: 'Apenas o administrador pode excluir avaliações permanentemente ou esvaziar a lixeira.',
          onUnlock: (pin) => {
            const ok = actions.unlockAdmin(pin);
            if (ok) {
              setTimeout(() => openPermanentDeleteModal(ev, appState.personnel), 30);
            }
            return ok;
          },
        });
      }
    }

    function requestEmptyTrash() {
      if (trashedEvaluations.length === 0) return;
      if (appState.adminUnlocked) {
        openEmptyTrashModal(trashedEvaluations, appState.personnel);
      } else {
        promptAdminUnlockModal({
          subtitle: 'Apenas o administrador pode excluir avaliações permanentemente ou esvaziar a lixeira.',
          onUnlock: (pin) => {
            const ok = actions.unlockAdmin(pin);
            if (ok) {
              setTimeout(() => openEmptyTrashModal(trashedEvaluations, appState.personnel), 30);
            }
            return ok;
          },
        });
      }
    }

    root.appendChild(buildTopBar(() => onNavigate('home')));
    root.appendChild(
      buildSectionHeader(
        'SETOR OP-03',
        'HISTÓRICO DE CANDIDATOS',
        'Registros de prova por divisão operacional e lixeira.'
      )
    );

    if (appState.adminUnlocked) {
      root.appendChild(buildAdminActiveBanner(actions.lockAdmin));
    }

    root.appendChild(
      el(
        'div',
        { className: 'row-gap' },
        el('button', {
          type: 'button',
          className: 'btn btn-outline flex-1',
          onClick: () => {
            if (appState.adminUnlocked) {
              onNavigate('settings');
            } else {
              promptAdminUnlockModal({
                subtitle: 'Apenas o administrador pode adicionar ou excluir divisões operacionais.',
                onUnlock: actions.unlockAdmin,
              });
            }
          },
        }, appState.adminUnlocked ? 'CONFIGURAÇÕES' : 'DESBLOQUEAR ADMIN'),
        el('button', {
          type: 'button',
          className: 'btn btn-red flex-1',
          onClick: () => {
            if (appState.adminUnlocked) {
              promptNewDivisionModal((name) => fb.createDivision(name));
            } else {
              promptAdminUnlockModal({
                subtitle: 'Apenas o administrador pode adicionar ou excluir divisões operacionais.',
                onUnlock: (pin) => {
                  const ok = actions.unlockAdmin(pin);
                  if (ok) setTimeout(() => promptNewDivisionModal((name) => fb.createDivision(name)), 30);
                  return ok;
                },
              });
            }
          },
        }, '+ NOVA DIVISÃO')
      )
    );

    root.appendChild(el('span', { className: 'field-label' }, 'DIVISÕES OPERACIONAIS'));
    const divsStack = el('div', { className: 'stack-sm' });
    divsStack.appendChild(
      el(
        'button',
        {
          type: 'button',
          className: `tactical-card row-between ${ui.selectedDivisionFilter === null ? 'highlight' : ''}`,
          style: 'cursor:pointer;width:100%;text-align:left;padding:12px 14px',
          onClick: () => {
            ui.selectedDivisionFilter = null;
            render(container, appState, onNavigate, actions);
          },
        },
        el('strong', { style: 'font-family:var(--font-display)' }, 'TODAS AS DIVISÕES'),
        el('span', { className: 'badge' }, `${activeEvaluations.length}`)
      )
    );

    appState.divisions.forEach((div) => {
      const cnt = activeEvaluations.filter((e) => String(e.division || '').toLowerCase() === div.name.toLowerCase()).length;
      const isSelected = ui.selectedDivisionFilter && ui.selectedDivisionFilter.toLowerCase() === div.name.toLowerCase();
      divsStack.appendChild(
        el(
          'div',
          { className: `tactical-card row-between ${isSelected ? 'highlight' : ''}`, style: 'padding:10px 14px' },
          el(
            'button',
            {
              type: 'button',
              className: 'flex-1 row-between',
              style: 'background:transparent;border:0;color:var(--text-main);cursor:pointer;padding:4px 0;text-align:left',
              onClick: () => {
                ui.selectedDivisionFilter = div.name;
                render(container, appState, onNavigate, actions);
              },
            },
            el('strong', { style: 'font-family:var(--font-display)' }, div.name),
            el('span', { className: 'badge' }, `${cnt}`)
          ),
          appState.adminUnlocked
            ? el('button', {
                type: 'button',
                className: 'icon-btn danger',
                title: `Excluir divisão ${div.name}`,
                onClick: () => promptDeleteDivisionModal(div, async (id) => {
                  if (ui.selectedDivisionFilter?.toLowerCase() === div.name.toLowerCase()) {
                    ui.selectedDivisionFilter = null;
                  }
                  await fb.deleteDivision(id);
                  showToast('Divisão removida.', 'ok');
                }),
              }, '🗑')
            : null
        )
      );
    });
    root.appendChild(divsStack);

    root.appendChild(
      el(
        'div',
        { className: 'tabs-row' },
        el('button', {
          type: 'button',
          className: `tab-btn ${!ui.showTrash ? 'active' : ''}`,
          onClick: () => {
            ui.showTrash = false;
            render(container, appState, onNavigate, actions);
          },
        }, `Avaliações (${activeEvaluations.length})`),
        el('button', {
          type: 'button',
          className: `tab-btn ${ui.showTrash ? 'active' : ''}`,
          onClick: () => {
            ui.showTrash = true;
            render(container, appState, onNavigate, actions);
          },
        }, `Lixeira (${trashedEvaluations.length})`)
      )
    );

    const listHeader = el('span', { className: 'field-label' }, '');
    const listWrap = el('div', { className: 'stack-sm' });

    function renderCards() {
      clear(listWrap);
      const base = ui.showTrash ? trashedEvaluations : activeEvaluations;
      const qLower = ui.searchQuery.trim().toLowerCase();
      const filtered = base
        .filter((ev) => !ui.selectedDivisionFilter || String(ev.division || '').toLowerCase() === ui.selectedDivisionFilter.toLowerCase())
        .filter((ev) => !qLower || String(ev.candidateName || '').toLowerCase().includes(qLower) || String(ev.candidateRank || '').toLowerCase().includes(qLower));

      listHeader.textContent = ui.showTrash
        ? `LIXEIRA (${filtered.length})`
        : `REGISTROS DE PROVA (${filtered.length})`;

      if (filtered.length === 0) {
        listWrap.appendChild(
          el('div', { className: 'tactical-card' }, el('p', { className: 'section-subtitle' }, ui.showTrash ? 'Nenhum registro na lixeira.' : 'Nenhuma avaliação registrada para este filtro.'))
        );
        return;
      }

      filtered.forEach((ev) => {
        const isExpanded = ui.expandedId === ev.id;
        const dateText = ev.createdAtDate ? formatDatePtBr(ev.createdAtDate) : 'Hoje';
        const theoMeta = getTheoreticalStatusMeta(ev.theoreticalStatus);
        const opMeta = getOperationalStatusMeta(ev.operationalStatus);

        const card = el('article', { className: `tactical-card stack-sm ${isExpanded ? 'highlight' : ''}` });
        const topRow = el(
          'div',
          { className: 'row-between' },
          el(
            'button',
            {
              type: 'button',
              className: 'flex-1 stack-sm',
              style: 'background:transparent;border:0;color:var(--text-main);text-align:left;cursor:pointer;gap:2px;padding:4px 0',
              onClick: () => {
                ui.expandedId = isExpanded ? null : ev.id;
                renderCards();
              },
            },
            el('span', { className: 'sector-code' }, ev.division),
            el('strong', { style: 'font-family:var(--font-display);font-size:18px' }, ev.candidateName),
            el('span', { className: 'section-subtitle' }, `${ev.candidateRank} • ${dateText}`)
          ),
          el(
            'div',
            { className: 'row-gap', style: 'gap:2px' },
            !ev.trashed
              ? el('button', {
                  type: 'button',
                  className: 'icon-btn danger',
                  title: `Mover avaliação de ${ev.candidateName} para a lixeira`,
                  onClick: () => openMoveToTrashModal(ev),
                }, '🗑')
              : [
                  el('button', {
                    type: 'button',
                    className: 'icon-btn ok',
                    title: `Restaurar avaliação de ${ev.candidateName}`,
                    onClick: async () => {
                      await fb.setEvaluationTrashed(ev.id, false);
                      showToast('Avaliação restaurada!', 'ok');
                    },
                  }, '↩'),
                  el('button', {
                    type: 'button',
                    className: 'icon-btn danger',
                    title: `Excluir permanentemente avaliação de ${ev.candidateName}`,
                    onClick: () => requestPermanentDelete(ev),
                  }, '✖'),
                ],
            el('button', {
              type: 'button',
              className: 'icon-btn',
              title: isExpanded ? 'Recolher' : 'Expandir',
              onClick: () => {
                ui.expandedId = isExpanded ? null : ev.id;
                renderCards();
              },
            }, isExpanded ? '▲' : '▼')
          )
        );
        card.appendChild(topRow);

        if (isExpanded) {
          card.appendChild(el('hr', { className: 'divider' }));
          const passportPart = String(ev.candidatePassportId || '').trim() ? ` • ID: ${ev.candidatePassportId}` : '';
          card.appendChild(
            el('p', { className: 'section-subtitle' }, `Avaliador: ${ev.evaluatorName} (${ev.evaluatorQra}) | Unidade: ${ev.division} • Função: ${getPersonnelRoleMeta(ev.candidateRole).label}${passportPart}`)
          );
          card.appendChild(
            el(
              'div',
              { className: 'row-wrap' },
              el('span', { className: `badge ${theoMeta.tone}` }, `TEÓRICA: ${theoMeta.label} (${ev.theoreticalScorePercent}%)`),
              el('span', { className: `badge ${opMeta.tone}` }, `OPERACIONAL: ${opMeta.label}`)
            )
          );
          card.appendChild(
            el('span', { className: 'section-subtitle' }, `${ev.correctCount} acertos • ${ev.wrongCount} erros • ${ev.pendingCount} pendentes`)
          );
          if (ev.theoreticalNotes) {
            card.appendChild(el('p', { className: 'section-subtitle' }, `Obs. Teórica: ${ev.theoreticalNotes}`));
          }
          if (ev.operationalNotes) {
            card.appendChild(el('p', { className: 'section-subtitle' }, `Obs. Operacional: ${ev.operationalNotes}`));
          }

          if (ev.questionResults?.length) {
            card.appendChild(el('hr', { className: 'divider' }));
            ev.questionResults.forEach((qr, idx) => {
              const markMeta = getQuestionMarkMeta(qr.result);
              const badgeTone = qr.result === 'ACERTOU' ? 'green' : (qr.result === 'ERROU' ? 'red' : 'warn');
              card.appendChild(
                el(
                  'div',
                  { className: 'stack-sm', style: 'gap:2px;padding:4px 0' },
                  el('strong', { style: 'font-size:14px' }, `${idx + 1}. ${qr.prompt}`),
                  el('span', { className: 'section-subtitle' }, `R . ${qr.answer}`),
                  el('span', { className: `badge ${badgeTone}`, style: 'align-self:flex-start' }, markMeta.label)
                )
              );
            });
          }

          const reportData = {
            candidateName: ev.candidateName,
            candidateRank: ev.candidateRank,
            candidatePassportId: ev.candidatePassportId || '',
            candidateRole: ev.candidateRole || 'EFETIVO',
            division: ev.division,
            evaluatorName: ev.evaluatorName,
            evaluatorQra: ev.evaluatorQra,
            dateText,
            scorePercent: Number(ev.theoreticalScorePercent || 0),
            correctCount: Number(ev.correctCount || 0),
            wrongCount: Number(ev.wrongCount || 0),
            pendingCount: Number(ev.pendingCount || 0),
            theoreticalStatus: ev.theoreticalStatus,
            theoreticalNotes: ev.theoreticalNotes,
            operationalStatus: ev.operationalStatus,
            operationalNotes: ev.operationalNotes,
            questionResults: ev.questionResults || [],
          };

          card.appendChild(el('hr', { className: 'divider' }));
          card.appendChild(
            el(
              'div',
              { className: 'row-gap' },
              el('button', {
                type: 'button',
                className: 'btn btn-outline btn-sm flex-1',
                onClick: async () => {
                  await copyTextToClipboard(buildEvaluationSummaryText(reportData));
                  showToast('Resumo copiado para a área de transferência.', 'ok');
                },
              }, 'COPIAR RESUMO'),
              el('button', {
                type: 'button',
                className: 'btn btn-outline btn-sm flex-1',
                onClick: async () => {
                  await copyTextToClipboard(buildFullEvaluationText(reportData));
                  showToast('Avaliação completa copiada.', 'ok');
                },
              }, 'COPIAR COMPLETA')
            )
          );
          card.appendChild(
            el('button', {
              type: 'button',
              className: 'btn btn-outline btn-sm btn-full',
              onClick: async () => {
                const res = await sharePlainText(`TAFF Operacional — ${ev.candidateName}`, buildFullEvaluationText(reportData));
                if (res === 'copied') showToast('Avaliação copiada para compartilhar.', 'ok');
              },
            }, 'COMPARTILHAR AVALIAÇÃO COMPLETA')
          );

          if (!ev.trashed) {
            card.appendChild(
              el('button', {
                type: 'button',
                className: 'btn btn-outline btn-sm btn-full',
                onClick: () => actions.editEvaluation(ev),
              }, 'EDITAR AVALIAÇÃO')
            );
            card.appendChild(
              el('button', {
                type: 'button',
                className: 'btn btn-red btn-sm btn-full',
                onClick: () => openMoveToTrashModal(ev),
              }, 'MOVER PARA LIXEIRA')
            );
          } else {
            card.appendChild(
              el('button', {
                type: 'button',
                className: 'btn btn-outline btn-sm btn-full',
                onClick: async () => {
                  await fb.setEvaluationTrashed(ev.id, false);
                  showToast('Registro restaurado!', 'ok');
                },
              }, 'RESTAURAR REGISTRO')
            );
            card.appendChild(
              el('button', {
                type: 'button',
                className: 'btn btn-red btn-sm btn-full',
                onClick: () => requestPermanentDelete(ev),
              }, appState.adminUnlocked ? 'EXCLUIR PERMANENTEMENTE' : 'EXCLUIR PERMANENTEMENTE (PIN ADMIN)')
            );
          }
        }
        listWrap.appendChild(card);
      });
    }

    root.appendChild(
      buildTextField({
        label: 'PESQUISAR POR NOME OU PATENTE',
        value: ui.searchQuery,
        placeholder: 'Nome ou patente do efetivo',
        onInput: (v) => {
          ui.searchQuery = v;
          renderCards();
        },
      })
    );

    if (ui.showTrash && trashedEvaluations.length > 0) {
      root.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline red-border btn-full',
          onClick: requestEmptyTrash,
        }, appState.adminUnlocked
          ? `ESVAZIAR LIXEIRA (${trashedEvaluations.length})`
          : `ESVAZIAR LIXEIRA (${trashedEvaluations.length}) • ADMIN`)
      );
    }

    root.appendChild(listHeader);
    renderCards();
    root.appendChild(listWrap);

    container.appendChild(root);
  }

  return { render };
}
