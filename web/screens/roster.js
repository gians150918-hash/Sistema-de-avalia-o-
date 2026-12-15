import {
  el,
  clear,
  showToast,
  openModal,
  closeModal,
  buildTopBar,
  buildSectionHeader,
  buildAdminActiveBanner,
  buildTextField,
  buildSelectField,
  promptAdminUnlockModal,
} from '../dom.js';
import {
  AppDefaults,
  PersonnelRoles,
  PersonnelStatuses,
  getPersonnelRoleMeta,
  getPersonnelStatusMeta,
} from '../models.js';
import {
  buildPersonnelRosterText,
  copyTextToClipboard,
  sharePlainText,
} from '../formatters.js';
import * as fb from '../firebase.js';

export function createRosterController() {
  const ui = {
    searchQuery: '',
    selectedDivisionFilter: null,
    selectedRoleFilter: null,
    selectedStatusFilter: null,
    includeAwayInExport: true,
    showPreview: false,
  };

  function openPersonnelFormModal(appState, divisionOptions, initial = null) {
    let fullName = initial?.fullName || '';
    let rank = initial?.rank || '';
    let passportId = initial?.passportId || '';
    let division = initial?.division || ui.selectedDivisionFilter || divisionOptions[0] || 'OP RAIO';
    let role = initial ? getPersonnelRoleMeta(initial.role).name : 'EFETIVO';
    let status = initial ? getPersonnelStatusMeta(initial.status).name : 'ATIVO';

    const occupiedWarn = el('div', { className: 'alert-box warn', style: 'display:none' });
    const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });

    function refreshOccupiedWarn() {
      const roleMeta = getPersonnelRoleMeta(role);
      if (!roleMeta.isUniqueSeat) {
        occupiedWarn.style.display = 'none';
        return;
      }
      const cleanName = fullName.trim().toLowerCase();
      const occ = appState.personnel.find((m) =>
        m.id !== initial?.id &&
        String(m.division || '').toLowerCase() === division.toLowerCase() &&
        getPersonnelRoleMeta(m.role).name === roleMeta.name &&
        String(m.fullName || '').trim().toLowerCase() !== cleanName
      );
      if (occ) {
        occupiedWarn.textContent = `Cargo já ocupado em ${division} por ${occ.fullName} (${occ.rank}).`;
        occupiedWarn.style.display = 'flex';
      } else {
        occupiedWarn.style.display = 'none';
      }
    }

    const nameFieldWrap = buildTextField({
      label: 'NOME COMPLETO',
      value: fullName,
      placeholder: 'Ex.: HICHAN FALCON',
      onInput: (v) => {
        fullName = v;
        errNode.style.display = 'none';
        refreshOccupiedWarn();
      },
    });
    const rankFieldWrap = buildTextField({
      label: 'PATENTE OU GRADUAÇÃO',
      value: rank,
      placeholder: 'Ex.: 2º TEN, SUB TEN, CB, SD',
      onInput: (v) => {
        rank = v;
        errNode.style.display = 'none';
      },
    });
    const passportFieldWrap = buildTextField({
      label: 'ID / PASSAPORTE (OPCIONAL)',
      value: passportId,
      placeholder: 'Ex.: ID 189 ou PASSAPORTE 402',
      onInput: (v) => { passportId = v; },
    });

    async function submitMember(keepOpen) {
      if (fullName.trim().length < 2 || !rank.trim()) {
        errNode.textContent = 'Informe nome completo (mín. 2 caracteres) e patente.';
        errNode.style.display = 'block';
        return false;
      }
      try {
        await fb.savePersonnelMember({
          personnelId: initial?.id || null,
          fullName,
          rank,
          passportId,
          role,
          status,
          division,
        });
        showToast(initial ? 'Efetivo atualizado!' : 'Efetivo adicionado!', 'ok');
        if (keepOpen) {
          fullName = '';
          rank = '';
          passportId = '';
          nameFieldWrap.querySelector('input').value = '';
          rankFieldWrap.querySelector('input').value = '';
          passportFieldWrap.querySelector('input').value = '';
          refreshOccupiedWarn();
          return false;
        }
        return true;
      } catch (err) {
        errNode.textContent = err?.message || 'Erro ao salvar efetivo.';
        errNode.style.display = 'block';
        return false;
      }
    }

    refreshOccupiedWarn();

    const saveAndNextBtn = !initial
      ? el('button', {
          type: 'button',
          className: 'btn btn-outline btn-sm btn-full',
          onClick: () => submitMember(true),
        }, '+ SALVAR E ADICIONAR PRÓXIMO')
      : null;

    openModal({
      title: initial ? 'EDITAR EFETIVO' : 'ADICIONAR EFETIVO',
      bodyNodes: [
        nameFieldWrap,
        rankFieldWrap,
        passportFieldWrap,
        buildSelectField({
          label: 'DIVISÃO OPERACIONAL',
          value: division,
          options: divisionOptions,
          onChange: (v) => {
            division = v;
            refreshOccupiedWarn();
          },
        }),
        buildSelectField({
          label: 'FUNÇÃO NA DIVISÃO',
          value: role,
          options: PersonnelRoles.map((r) => ({ value: r.name, label: r.label })),
          onChange: (v) => {
            role = v;
            refreshOccupiedWarn();
          },
        }),
        occupiedWarn,
        buildSelectField({
          label: 'STATUS OPERACIONAL',
          value: status,
          options: PersonnelStatuses.map((s) => ({ value: s.name, label: s.label })),
          onChange: (v) => { status = v; },
        }),
        errNode,
        saveAndNextBtn,
      ],
      confirmLabel: 'SALVAR',
      onConfirm: () => submitMember(false),
    });
  }

  function openQuickPromoteModal(appState, member) {
    let rank = member.rank || '';
    let role = getPersonnelRoleMeta(member.role).name;
    let status = getPersonnelStatusMeta(member.status).name;
    const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });

    openModal({
      title: `PROMOÇÃO / FUNÇÃO RÁPIDA`,
      bodyNodes: [
        el('p', { className: 'section-subtitle' }, `${member.fullName} • ${member.division}`),
        buildTextField({
          label: 'PATENTE OU GRADUAÇÃO',
          value: rank,
          onInput: (v) => {
            rank = v;
            errNode.style.display = 'none';
          },
        }),
        buildSelectField({
          label: 'FUNÇÃO NA DIVISÃO',
          value: role,
          options: PersonnelRoles.map((r) => ({ value: r.name, label: r.label })),
          onChange: (v) => { role = v; },
        }),
        buildSelectField({
          label: 'STATUS OPERACIONAL',
          value: status,
          options: PersonnelStatuses.map((s) => ({ value: s.name, label: s.label })),
          onChange: (v) => { status = v; },
        }),
        errNode,
      ],
      confirmLabel: 'APLICAR',
      onConfirm: async () => {
        if (!rank.trim()) {
          errNode.textContent = 'Patente obrigatória.';
          errNode.style.display = 'block';
          return false;
        }
        await fb.quickUpdatePersonnel({ personnelId: member.id, rank, role, status });
        showToast('Alteração rápida aplicada!', 'ok');
        return true;
      },
    });
  }

  function openDepartmentFooterModal(currentDept) {
    let dept = currentDept || AppDefaults.DEFAULT_DEPARTMENT_NAME;
    const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });
    openModal({
      title: 'RODAPÉ DA EXPORTAÇÃO',
      bodyNodes: [
        buildTextField({
          label: 'NOME DO DEPARTAMENTO',
          value: dept,
          placeholder: 'Ex.: DEPARTAMENTO REDLAND',
          onInput: (v) => {
            dept = v;
            errNode.style.display = 'none';
          },
        }),
        errNode,
      ],
      confirmLabel: 'SALVAR',
      onConfirm: async () => {
        if (dept.trim().length < 2) {
          errNode.textContent = 'Informe ao menos 2 caracteres.';
          errNode.style.display = 'block';
          return false;
        }
        await fb.updateDepartmentName(dept);
        showToast('Rodapé da exportação atualizado!', 'ok');
        return true;
      },
    });
  }

  function render(container, appState, onNavigate, actions) {
    clear(container);
    const root = el('div', { className: 'stack-md' });
    const departmentName = appState.settings.departmentName || AppDefaults.DEFAULT_DEPARTMENT_NAME;

    const divisionOptions = [...new Set(
      [...appState.divisions.map((d) => d.name), ...appState.personnel.map((p) => p.division)]
        .map((s) => String(s || '').trim().toUpperCase())
        .filter(Boolean)
    )];
    if (divisionOptions.length === 0) divisionOptions.push('OP RAIO', 'OP ROTA');

    root.appendChild(buildTopBar(() => onNavigate('home')));
    root.appendChild(
      buildSectionHeader(
        'SETOR OP-05',
        'LISTA DE EFETIVOS',
        'Quadro hierárquico por comando, auxiliares, efetivo, estagiários e status operacional.'
      )
    );

    if (appState.adminUnlocked) {
      root.appendChild(buildAdminActiveBanner(actions.lockAdmin));
      root.appendChild(
        el(
          'div',
          { className: 'row-gap' },
          el('button', {
            type: 'button',
            className: 'btn btn-red flex-1',
            onClick: () => openPersonnelFormModal(appState, divisionOptions, null),
          }, '+ EFETIVO'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: async () => {
              const count = await fb.syncPersonnelFromEvaluations();
              showToast(count > 0 ? `${count} efetivo(s) sincronizado(s) das avaliações.` : 'Lista já está sincronizada.', 'ok');
            },
          }, '↻ SINCRONIZAR')
        )
      );
    } else {
      root.appendChild(
        el(
          'section',
          { className: 'tactical-card stack-sm' },
          el('p', { className: 'section-subtitle' }, '🔒 Modo consulta — desbloqueie o PIN Admin para adicionar, promover, editar ou excluir efetivos.'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-full',
            onClick: () => promptAdminUnlockModal({
              subtitle: 'Apenas o administrador com PIN pode adicionar, promover, editar ou excluir efetivos da lista.',
              onUnlock: actions.unlockAdmin,
            }),
          }, 'DESBLOQUEAR ADMIN')
        )
      );
    }

    const dynamicBody = el('div', { className: 'stack-md' });

    function getFilteredList() {
      const divFiltered = appState.personnel.filter(
        (m) => !ui.selectedDivisionFilter || String(m.division || '').toUpperCase() === ui.selectedDivisionFilter.toUpperCase()
      );
      const qLower = ui.searchQuery.trim().toLowerCase();
      return {
        divFiltered,
        filtered: divFiltered
          .filter((m) => !ui.selectedRoleFilter || getPersonnelRoleMeta(m.role).name === ui.selectedRoleFilter)
          .filter((m) => !ui.selectedStatusFilter || getPersonnelStatusMeta(m.status).name === ui.selectedStatusFilter)
          .filter((m) => {
            if (!qLower) return true;
            return (
              String(m.fullName || '').toLowerCase().includes(qLower) ||
              String(m.rank || '').toLowerCase().includes(qLower) ||
              String(m.passportId || '').toLowerCase().includes(qLower) ||
              String(m.division || '').toLowerCase().includes(qLower) ||
              getPersonnelRoleMeta(m.role).label.toLowerCase().includes(qLower)
            );
          })
          .sort((a, b) => {
            const ra = getPersonnelRoleMeta(a.role).hierarchyOrder;
            const rb = getPersonnelRoleMeta(b.role).hierarchyOrder;
            if (ra !== rb) return ra - rb;
            return String(a.fullName || '').localeCompare(String(b.fullName || ''), 'pt-BR');
          }),
      };
    }

    function renderDynamicBody() {
      clear(dynamicBody);
      const { divFiltered, filtered } = getFilteredList();

      // Division Filter Chips
      dynamicBody.appendChild(
        el(
          'div',
          { className: 'stack-sm' },
          el('span', { className: 'sector-code' }, 'FILTRAR POR DIVISÃO'),
          el(
            'div',
            { className: 'row-wrap' },
            el('button', {
              type: 'button',
              className: `chip ${ui.selectedDivisionFilter === null ? 'selected' : ''}`,
              onClick: () => { ui.selectedDivisionFilter = null; renderDynamicBody(); },
            }, `TODAS (${appState.personnel.length})`),
            divisionOptions.map((divName) => {
              const cnt = appState.personnel.filter((m) => String(m.division || '').toUpperCase() === divName).length;
              return el('button', {
                type: 'button',
                className: `chip ${ui.selectedDivisionFilter === divName ? 'selected' : ''}`,
                onClick: () => { ui.selectedDivisionFilter = divName; renderDynamicBody(); },
              }, `${divName} (${cnt})`);
            })
          )
        )
      );

      // Role Filter Chips
      dynamicBody.appendChild(
        el(
          'div',
          { className: 'stack-sm' },
          el('span', { className: 'sector-code' }, 'FILTRAR POR FUNÇÃO'),
          el(
            'div',
            { className: 'row-wrap' },
            el('button', {
              type: 'button',
              className: `chip ${ui.selectedRoleFilter === null ? 'selected' : ''}`,
              onClick: () => { ui.selectedRoleFilter = null; renderDynamicBody(); },
            }, `TODAS (${divFiltered.length})`),
            PersonnelRoles.map((r) => {
              const cnt = divFiltered.filter((m) => getPersonnelRoleMeta(m.role).name === r.name).length;
              return el('button', {
                type: 'button',
                className: `chip ${ui.selectedRoleFilter === r.name ? 'selected' : ''}`,
                onClick: () => { ui.selectedRoleFilter = r.name; renderDynamicBody(); },
              }, `${r.label} (${cnt})`);
            })
          )
        )
      );

      // Status Filter Chips
      dynamicBody.appendChild(
        el(
          'div',
          { className: 'stack-sm' },
          el('span', { className: 'sector-code' }, 'STATUS OPERACIONAL'),
          el(
            'div',
            { className: 'row-wrap' },
            el('button', {
              type: 'button',
              className: `chip ${ui.selectedStatusFilter === null ? 'selected' : ''}`,
              onClick: () => { ui.selectedStatusFilter = null; renderDynamicBody(); },
            }, `TODOS (${divFiltered.length})`),
            PersonnelStatuses.map((st) => {
              const cnt = divFiltered.filter((m) => getPersonnelStatusMeta(m.status).name === st.name).length;
              const tone = st.name === 'ATIVO' ? 'green' : 'warn';
              return el('button', {
                type: 'button',
                className: `chip ${tone} ${ui.selectedStatusFilter === st.name ? 'selected' : ''}`,
                onClick: () => { ui.selectedStatusFilter = st.name; renderDynamicBody(); },
              }, `${st.label} (${cnt})`);
            })
          )
        )
      );

      // Footer Dept + Export Toggle
      dynamicBody.appendChild(
        el(
          'section',
          { className: 'tactical-card stack-sm' },
          el(
            'div',
            { className: 'row-between' },
            el(
              'div',
              { className: 'stack-sm', style: 'gap:2px' },
              el('span', { className: 'field-label' }, 'RODAPÉ DA EXPORTAÇÃO'),
              el('strong', {}, departmentName)
            ),
            el('button', {
              type: 'button',
              className: 'icon-btn danger',
              title: 'Editar nome do departamento no rodapé',
              onClick: () => openDepartmentFooterModal(departmentName),
            }, '✎')
          ),
          el('button', {
            type: 'button',
            className: `chip btn-full ${!ui.includeAwayInExport ? 'warn selected' : ''}`,
            style: 'text-align:left',
            onClick: () => {
              ui.includeAwayInExport = !ui.includeAwayInExport;
              renderDynamicBody();
            },
          }, ui.includeAwayInExport
            ? 'NA CÓPIA/EXPORTAÇÃO: INCLUIR AFASTADOS (COM TAG [AFASTADO])'
            : 'NA CÓPIA/EXPORTAÇÃO: OCULTANDO AFASTADOS')
        )
      );

      if (filtered.length > 0) {
        const exportText = buildPersonnelRosterText({
          divisionFilter: ui.selectedDivisionFilter,
          departmentName,
          includeAwayMembers: ui.includeAwayInExport,
          personnel: filtered,
        });

        dynamicBody.appendChild(
          el(
            'div',
            { className: 'row-gap' },
            el('button', {
              type: 'button',
              className: 'btn btn-outline flex-1',
              onClick: async () => {
                await copyTextToClipboard(exportText);
                showToast('Lista atualizada copiada para a área de transferência.', 'ok');
              },
            }, 'COPIAR LISTA'),
            el('button', {
              type: 'button',
              className: 'btn btn-outline flex-1',
              onClick: async () => {
                const res = await sharePlainText(`LISTA ATUALIZADA — ${ui.selectedDivisionFilter || 'EFETIVO'}`, exportText);
                if (res === 'copied') showToast('Lista copiada para compartilhar.', 'ok');
              },
            }, 'COMPARTILHAR')
          )
        );
        dynamicBody.appendChild(
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-full',
            onClick: () => {
              ui.showPreview = !ui.showPreview;
              renderDynamicBody();
            },
          }, ui.showPreview ? 'OCULTAR PRÉ-VISUALIZAÇÃO' : 'PRÉ-VISUALIZAR LISTA ANTES DE COPIAR')
        );
        if (ui.showPreview) {
          dynamicBody.appendChild(
            el(
              'section',
              { className: 'tactical-card stack-sm' },
              el('span', { className: 'sector-code' }, 'PRÉ-VISUALIZAÇÃO DA MENSAGEM'),
              el('pre', { className: 'mono-preview' }, exportText)
            )
          );
        }
      }

      dynamicBody.appendChild(el('span', { className: 'field-label' }, `EFETIVO REGISTRADO (${filtered.length})`));

      if (filtered.length === 0) {
        dynamicBody.appendChild(
          el(
            'div',
            { className: 'tactical-card' },
            el(
              'p',
              { className: 'section-subtitle' },
              appState.personnel.length === 0
                ? 'Nenhum efetivo registrado ainda. Salve uma avaliação em OP-01 ou adicione como Administrador.'
                : 'Nenhum efetivo encontrado para o filtro selecionado.'
            )
          )
        );
      } else {
        filtered.forEach((member) => {
          const roleMeta = getPersonnelRoleMeta(member.role);
          const stMeta = getPersonnelStatusMeta(member.status);
          const roleTone = roleMeta.name.includes('COMANDO')
            ? 'red'
            : (roleMeta.name.includes('AUXILIAR') ? 'warn' : (roleMeta.name === 'EFETIVO' ? 'green' : ''));
          const stTone = stMeta.name === 'ATIVO' ? 'green' : 'warn';
          const passportPart = String(member.passportId || '').trim() ? ` • ID: ${member.passportId}` : '';

          dynamicBody.appendChild(
            el(
              'article',
              { className: 'tactical-card row-between' },
              el(
                'div',
                { className: 'flex-1 stack-sm', style: 'gap:6px' },
                el(
                  'div',
                  { className: 'row-wrap' },
                  el('span', { className: 'sector-code' }, member.division),
                  el('span', { className: `badge ${roleTone}` }, roleMeta.label.toUpperCase()),
                  el('span', { className: `badge ${stTone}` }, stMeta.label)
                ),
                el('strong', {
                  style: `font-family:var(--font-display);font-size:18px;color:${stMeta.name === 'AFASTADO' ? 'var(--text-muted)' : 'var(--text-main)'}`,
                }, member.fullName),
                el('span', { className: 'section-subtitle', style: 'font-size:13px' }, `PATENTE: ${member.rank}${passportPart}`)
              ),
              appState.adminUnlocked
                ? el(
                    'div',
                    { className: 'row-gap', style: 'gap:2px' },
                    el('button', {
                      type: 'button',
                      className: 'icon-btn warn',
                      title: 'Alteração rápida de patente, função ou status',
                      onClick: () => openQuickPromoteModal(appState, member),
                    }, '★'),
                    el('button', {
                      type: 'button',
                      className: 'icon-btn',
                      title: 'Editar efetivo',
                      onClick: () => openPersonnelFormModal(appState, divisionOptions, member),
                    }, '✎'),
                    el('button', {
                      type: 'button',
                      className: 'icon-btn danger',
                      title: 'Excluir efetivo',
                      onClick: () => {
                        openModal({
                          title: 'EXCLUIR EFETIVO',
                          confirmLabel: 'EXCLUIR',
                          bodyNodes: [
                            el('p', { className: 'section-subtitle' }, `Tem certeza que deseja remover "[${roleMeta.label}] ${member.rank} — ${member.fullName}" da lista de efetivos?`),
                            el('p', { className: 'section-subtitle', style: 'font-size:12px' }, 'Os registros históricos de provas em OP-03 não serão apagados.'),
                          ],
                          onConfirm: async () => {
                            await fb.deletePersonnelMember(member.id);
                            showToast('Efetivo removido da lista.', 'ok');
                            return true;
                          },
                        });
                      },
                    }, '🗑')
                  )
                : null
            )
          );
        });
      }
    }

    root.appendChild(
      buildTextField({
        label: 'PESQUISAR POR NOME, PATENTE, ID OU FUNÇÃO',
        value: ui.searchQuery,
        placeholder: 'Digite nome, patente, ID/QRA, função ou divisão',
        onInput: (v) => {
          ui.searchQuery = v;
          renderDynamicBody();
        },
      })
    );

    renderDynamicBody();
    root.appendChild(dynamicBody);
    container.appendChild(root);
  }

  return { render };
}
