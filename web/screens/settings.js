import {
  el,
  clear,
  showToast,
  openModal,
  buildTopBar,
  buildSectionHeader,
  buildAdminActiveBanner,
  buildTextField,
  buildSelectField,
  promptNewDivisionModal,
  promptDeleteDivisionModal,
} from '../dom.js';
import {
  AppDefaults,
  DefaultOperationalSeeds,
  TimerModes,
} from '../models.js';
import * as fb from '../firebase.js';

export function createSettingsController() {
  const ui = {
    createMode: true,
    editingInstructor: null,
    selectedLoginId: '',
    loginPin: '',
    adminPinInput: '',
    timerMode: null,
    timerMinutes: null,
  };

  function openChangeAdminPinModal() {
    let newPin = '';
    const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });
    openModal({
      title: 'ALTERAR PIN MESTRE',
      bodyNodes: [
        buildTextField({
          label: 'NOVO PIN TÁTICO (MÍN. 4 DÍGITOS)',
          type: 'password',
          placeholder: 'Digite o novo PIN',
          onInput: (v) => {
            newPin = v;
            errNode.style.display = 'none';
          },
        }),
        errNode,
      ],
      confirmLabel: 'SALVAR',
      onConfirm: async () => {
        if (newPin.trim().length < 4) {
          errNode.textContent = 'O PIN mestre deve ter ao menos 4 caracteres.';
          errNode.style.display = 'block';
          return false;
        }
        await fb.updateAdminPin(newPin);
        showToast('PIN mestre atualizado globalmente!', 'ok');
        return true;
      },
    });
  }

  function render(container, appState, onNavigate, actions) {
    clear(container);
    const root = el('div', { className: 'stack-md' });
    const divisionOptions = appState.divisions.length > 0
      ? appState.divisions.map((d) => d.name)
      : ['OP RAIO', 'OP ROTA'];

    if (!ui.timerMode) ui.timerMode = appState.settings.timerMode || TimerModes.REGRESSIVO;
    if (!ui.timerMinutes) {
      ui.timerMinutes = Math.min(
        AppDefaults.MAX_TIMER_MINUTES,
        Math.max(AppDefaults.MIN_TIMER_MINUTES, Number(appState.settings.timerDurationMinutes || AppDefaults.DEFAULT_TIMER_MINUTES))
      );
    }

    root.appendChild(buildTopBar(() => onNavigate('home')));
    root.appendChild(
      buildSectionHeader(
        'SETOR OP-04',
        'CONFIGURAÇÕES',
        'Parâmetros gerais da unidade e da aplicação de provas.'
      )
    );

    // System Info Card
    const infoCard = el('section', { className: 'tactical-card red-top stack-sm' });
    const rows = [
      ['SISTEMA', 'TAFF OPERACIONAL'],
      ['FINALIDADE', 'Recrutamento e Avaliação Operacional'],
      ['SINCRONIZAÇÃO', 'Banco Global Compartilhado (Tempo Real)'],
      ['CONTA GOOGLE CONECTADA', appState.user?.email || 'Sessão autenticada'],
    ];
    rows.forEach(([k, v]) => {
      infoCard.appendChild(
        el(
          'div',
          { className: 'tactical-card', style: 'background:var(--bg-input);padding:12px' },
          el('div', { className: 'field-label' }, k),
          el('div', { style: 'margin-top:4px;font-weight:600;word-break:break-word' }, v)
        )
      );
    });
    infoCard.appendChild(
      el('button', {
        type: 'button',
        className: 'btn btn-outline btn-full',
        onClick: actions.googleSignOut,
      }, 'ENCERRAR CONTA GOOGLE')
    );
    root.appendChild(infoCard);

    // Timer Settings Card
    const timerCard = el('section', { className: 'tactical-card red-top stack-md' });
    timerCard.appendChild(el('span', { className: 'sector-code' }, 'PADRÃO DE APLICAÇÃO DA PROVA'));
    timerCard.appendChild(el('h2', { className: 'section-title', style: 'font-size:20px' }, 'CONFIGURAÇÃO DO CRONÔMETRO'));
    timerCard.appendChild(el('p', { className: 'section-subtitle' }, 'Escolha o modo padrão (regressivo ou progressivo) e o tempo inicial para avaliações regressivas.'));

    const modeTabs = el(
      'div',
      { className: 'tabs-row' },
      el('button', {
        type: 'button',
        className: `tab-btn ${ui.timerMode === TimerModes.REGRESSIVO ? 'active' : ''}`,
        onClick: () => {
          ui.timerMode = TimerModes.REGRESSIVO;
          render(container, appState, onNavigate, actions);
        },
      }, 'REGRESSIVO'),
      el('button', {
        type: 'button',
        className: `tab-btn ${ui.timerMode === TimerModes.PROGRESSIVO ? 'active' : ''}`,
        onClick: () => {
          ui.timerMode = TimerModes.PROGRESSIVO;
          render(container, appState, onNavigate, actions);
        },
      }, 'PROGRESSIVO')
    );
    timerCard.appendChild(modeTabs);

    const minsVal = el('span', { className: 'stepper-val' }, `${ui.timerMinutes}m`);
    const minsTitle = el('strong', {}, `${ui.timerMinutes} minutos`);

    function updateTimerMinutes(next) {
      ui.timerMinutes = Math.min(AppDefaults.MAX_TIMER_MINUTES, Math.max(AppDefaults.MIN_TIMER_MINUTES, next));
      minsVal.textContent = `${ui.timerMinutes}m`;
      minsTitle.textContent = `${ui.timerMinutes} minutos`;
      render(container, appState, onNavigate, actions);
    }

    const durationBox = el(
      'div',
      { className: 'tactical-card stack-sm', style: 'background:var(--bg-input);padding:12px' },
      el('span', { className: 'sector-code' }, ui.timerMode === TimerModes.REGRESSIVO ? 'DURAÇÃO DA PROVA (MODO REGRESSIVO)' : 'TEMPO DE REFERÊNCIA PARA MODO REGRESSIVO'),
      ui.timerMode === TimerModes.PROGRESSIVO
        ? el('p', { className: 'section-subtitle', style: 'font-size:12px' }, 'No modo progressivo o cronômetro parte de 00:00 sem limite fixo. Este valor é usado ao alternar para regressivo.')
        : null,
      el(
        'div',
        { className: 'row-between' },
        el('div', { className: 'stack-sm', style: 'gap:2px' }, minsTitle, el('span', { className: 'section-subtitle', style: 'font-size:12px' }, 'Faixa permitida: 1 a 60 min')),
        el(
          'div',
          { className: 'stepper-controls' },
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            disabled: ui.timerMinutes <= 1,
            onClick: () => updateTimerMinutes(ui.timerMinutes - 1),
          }, '−'),
          minsVal,
          el('button', {
            type: 'button',
            className: 'btn btn-outline btn-sm',
            disabled: ui.timerMinutes >= 60,
            onClick: () => updateTimerMinutes(ui.timerMinutes + 1),
          }, '+')
        )
      ),
      el(
        'div',
        { className: 'row-wrap' },
        [5, 10, 15, 20, 30].map((preset) => el('button', {
          type: 'button',
          className: `chip ${ui.timerMinutes === preset ? 'selected' : ''}`,
          onClick: () => updateTimerMinutes(preset),
        }, `${preset} MIN`))
      )
    );
    timerCard.appendChild(durationBox);
    timerCard.appendChild(
      el('button', {
        type: 'button',
        className: 'btn btn-red btn-full',
        onClick: async () => {
          try {
            await fb.updateTimerSettings(ui.timerMode, ui.timerMinutes);
            showToast('Configuração do cronômetro salva!', 'ok');
          } catch (err) {
            showToast(err?.message || 'Erro ao salvar cronômetro.');
          }
        },
      }, 'SALVAR CONFIGURAÇÃO DO CRONÔMETRO')
    );
    root.appendChild(timerCard);

    // Instructor Profile Card
    const instCard = el('section', { className: 'tactical-card red-top stack-md' });
    instCard.appendChild(el('span', { className: 'sector-code' }, 'PERFIL INDIVIDUAL • ACESSO PROTEGIDO POR SENHA'));
    instCard.appendChild(el('h2', { className: 'section-title', style: 'font-size:20px' }, 'PERFIL DO INSTRUTOR'));
    instCard.appendChild(el('p', { className: 'section-subtitle' }, 'Crie seu perfil com divisão, função e senha própria. Apenas você ou o administrador podem editar ou excluir seu perfil.'));

    if (appState.activeInstructor && !ui.editingInstructor) {
      const act = appState.activeInstructor;
      instCard.appendChild(
        el(
          'div',
          { className: 'tactical-card highlight stack-sm', style: 'background:var(--bg-input)' },
          el('strong', { style: 'font-family:var(--font-display);font-size:18px' }, `✓ ${act.fullName}`),
          el('span', { className: 'section-subtitle' }, `QRA ${act.qra} • ${act.role}`),
          el('span', { className: 'sector-code' }, `DIVISÃO: ${act.division}`)
        )
      );
      instCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: () => {
            ui.editingInstructor = act;
            ui.createMode = true;
            render(container, appState, onNavigate, actions);
          },
        }, 'EDITAR PERFIL')
      );
      instCard.appendChild(
        el(
          'div',
          { className: 'row-gap' },
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: async () => {
              await fb.deleteInstructor(act.id);
              await fb.setUserActiveInstructorId(null);
              showToast('Perfil de instrutor excluído.', 'ok');
            },
          }, 'EXCLUIR PERFIL'),
          el('button', {
            type: 'button',
            className: 'btn btn-outline flex-1',
            onClick: async () => {
              await fb.setUserActiveInstructorId(null);
              showToast('Sessão do instrutor encerrada.', 'ok');
            },
          }, 'SAIR')
        )
      );
    } else {
      instCard.appendChild(
        el(
          'div',
          { className: 'tabs-row' },
          el('button', {
            type: 'button',
            className: `tab-btn ${ui.createMode ? 'active' : ''}`,
            onClick: () => {
              ui.createMode = true;
              render(container, appState, onNavigate, actions);
            },
          }, ui.editingInstructor ? 'EDITAR PERFIL' : 'CRIAR PERFIL'),
          el('button', {
            type: 'button',
            className: `tab-btn ${!ui.createMode ? 'active' : ''}`,
            onClick: () => {
              ui.editingInstructor = null;
              ui.createMode = false;
              render(container, appState, onNavigate, actions);
            },
          }, 'ACESSAR PERFIL')
        )
      );

      if (ui.createMode) {
        const edit = ui.editingInstructor;
        let fullName = edit?.fullName || '';
        let qra = edit?.qra || '';
        let rank = edit?.rank || '';
        let selectedDiv = edit?.division || divisionOptions[0];
        let role = edit?.role || '';
        let pinCode = edit?.pinCode || '';
        let confirmPin = edit?.pinCode || '';
        const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });

        const roleFieldInput = el('input', {
          className: 'input',
          type: 'text',
          value: role,
          placeholder: 'Ex.: Comando, Subcomando, Auxiliar',
          onInput: (e) => { role = e.target.value; },
        });

        instCard.appendChild(buildTextField({ label: 'NOME COMPLETO', value: fullName, placeholder: 'Ex.: Marcos Andrade', onInput: (v) => { fullName = v; } }));
        instCard.appendChild(buildTextField({ label: 'QRA', value: qra, placeholder: 'Ex.: ÁGUIA 01', onInput: (v) => { qra = v; } }));
        instCard.appendChild(buildTextField({ label: 'PATENTE OU GRADUAÇÃO', value: rank, placeholder: 'Ex.: 1º Sargento', onInput: (v) => { rank = v; } }));
        instCard.appendChild(buildSelectField({ label: 'DIVISÃO OPERACIONAL', value: selectedDiv, options: divisionOptions, onChange: (v) => { selectedDiv = v; } }));
        instCard.appendChild(el('label', { className: 'field-group' }, el('span', { className: 'field-label' }, 'FUNÇÃO NA DIVISÃO'), roleFieldInput));
        instCard.appendChild(
          el(
            'div',
            { className: 'row-wrap' },
            DefaultOperationalSeeds.roleChips.map((chip) => el('button', {
              type: 'button',
              className: 'chip',
              onClick: () => {
                role = chip;
                roleFieldInput.value = chip;
              },
            }, chip))
          )
        );
        instCard.appendChild(buildTextField({ label: 'SENHA DO PERFIL', type: 'password', value: pinCode, placeholder: 'Mínimo 4 caracteres', onInput: (v) => { pinCode = v; } }));
        instCard.appendChild(buildTextField({ label: 'CONFIRMAR SENHA', type: 'password', value: confirmPin, placeholder: 'Repita sua senha', onInput: (v) => { confirmPin = v; } }));
        instCard.appendChild(errNode);

        instCard.appendChild(
          el('button', {
            type: 'button',
            className: 'btn btn-red btn-full',
            onClick: async () => {
              if (fullName.trim().length < 2) errNode.textContent = 'Informe o nome completo.';
              else if (!qra.trim()) errNode.textContent = 'Informe o QRA.';
              else if (!rank.trim()) errNode.textContent = 'Informe a patente.';
              else if (!role.trim()) errNode.textContent = 'Informe a função na divisão.';
              else if (pinCode.trim().length < 4) errNode.textContent = 'A senha deve ter no mínimo 4 caracteres.';
              else if (pinCode !== confirmPin) errNode.textContent = 'As senhas não conferem.';
              else {
                try {
                  const id = await fb.saveInstructor({
                    instructorId: edit?.id || null,
                    fullName,
                    qra,
                    rank,
                    division: selectedDiv,
                    role,
                    pinCode,
                  });
                  await fb.setUserActiveInstructorId(id);
                  ui.editingInstructor = null;
                  showToast('Perfil de instrutor salvo e ativado!', 'ok');
                  return;
                } catch (err) {
                  errNode.textContent = err?.message || 'Erro ao salvar perfil.';
                }
              }
              errNode.style.display = 'block';
            },
          }, edit ? 'SALVAR ALTERAÇÕES DO PERFIL' : 'CRIAR MEU PERFIL DE INSTRUTOR')
        );
        if (edit) {
          instCard.appendChild(
            el('button', {
              type: 'button',
              className: 'btn btn-outline btn-full',
              onClick: () => {
                ui.editingInstructor = null;
                render(container, appState, onNavigate, actions);
              },
            }, 'CANCELAR EDIÇÃO')
          );
        }
      } else {
        if (appState.instructors.length === 0) {
          instCard.appendChild(el('p', { className: 'section-subtitle' }, 'Nenhum instrutor cadastrado ainda. Crie um perfil ao lado.'));
        } else {
          if (!ui.selectedLoginId || !appState.instructors.some((i) => i.id === ui.selectedLoginId)) {
            ui.selectedLoginId = appState.instructors[0].id;
          }
          instCard.appendChild(
            buildSelectField({
              label: 'SELECIONE O INSTRUTOR',
              value: ui.selectedLoginId,
              options: appState.instructors.map((i) => ({ value: i.id, label: `${i.fullName} (${i.qra})` })),
              onChange: (v) => { ui.selectedLoginId = v; },
            })
          );
          instCard.appendChild(
            buildTextField({
              label: 'SENHA DO PERFIL',
              type: 'password',
              value: ui.loginPin,
              placeholder: 'Digite a senha do perfil',
              onInput: (v) => { ui.loginPin = v; },
            })
          );
          instCard.appendChild(
            el('button', {
              type: 'button',
              className: 'btn btn-red btn-full',
              onClick: async () => {
                const inst = appState.instructors.find((i) => i.id === ui.selectedLoginId);
                if (!inst) return;
                if (inst.pinCode !== ui.loginPin.trim()) {
                  showToast('Senha do instrutor incorreta.');
                  return;
                }
                await fb.setUserActiveInstructorId(inst.id);
                ui.loginPin = '';
                showToast(`Instrutor ${inst.fullName} conectado.`, 'ok');
              },
            }, 'ACESSAR PERFIL')
          );
        }
      }
    }
    root.appendChild(instCard);

    // Central Admin Control Card
    const adminCard = el('section', { className: 'tactical-card red-top stack-md' });
    adminCard.appendChild(el('span', { className: 'sector-code' }, 'CONTROLE CENTRAL'));
    adminCard.appendChild(el('h2', { className: 'section-title', style: 'font-size:20px' }, 'ADMINISTRADOR DO APLICATIVO'));
    adminCard.appendChild(el('p', { className: 'section-subtitle' }, 'Apenas o administrador único controla a criação de divisões e pode editar ou excluir qualquer perfil de instrutor.'));

    if (!appState.adminUnlocked) {
      const unlockBox = el('div', { className: 'tactical-card stack-sm', style: 'background:var(--bg-input)' });
      unlockBox.appendChild(el('span', { className: 'sector-code' }, 'ADMINISTRADOR ÚNICO • SENHA MESTRE / PIN TÁTICO'));
      unlockBox.appendChild(el('p', { className: 'section-subtitle' }, 'Digite a senha mestre para desbloquear funções administrativas.'));
      unlockBox.appendChild(
        buildTextField({
          label: 'SENHA MESTRE / PIN TÁTICO',
          type: 'password',
          value: ui.adminPinInput,
          placeholder: 'Digite a senha mestre / PIN tático',
          onInput: (v) => { ui.adminPinInput = v; },
        })
      );
      unlockBox.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-red btn-full',
          onClick: () => {
            if (actions.unlockAdmin(ui.adminPinInput)) {
              ui.adminPinInput = '';
            }
          },
        }, 'DESBLOQUEAR ADMIN')
      );
      adminCard.appendChild(unlockBox);
    } else {
      adminCard.appendChild(buildAdminActiveBanner(actions.lockAdmin));
      adminCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: openChangeAdminPinModal,
        }, 'ALTERAR PIN MESTRE')
      );

      adminCard.appendChild(el('span', { className: 'field-label' }, `DIVISÕES CADASTRADAS (${appState.divisions.length})`));
      adminCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-red btn-full',
          onClick: () => promptNewDivisionModal(async (name) => {
            await fb.createDivision(name);
            showToast('Divisão criada!', 'ok');
          }),
        }, '+ NOVA DIVISÃO')
      );

      appState.divisions.forEach((div) => {
        adminCard.appendChild(
          el(
            'div',
            { className: 'tactical-card row-between', style: 'background:var(--bg-input);padding:10px 14px' },
            el('strong', {}, div.name),
            el('button', {
              type: 'button',
              className: 'icon-btn danger',
              title: `Excluir divisão ${div.name}`,
              onClick: () => promptDeleteDivisionModal(div, async (id) => {
                await fb.deleteDivision(id);
                showToast('Divisão removida.', 'ok');
              }),
            }, '🗑')
          )
        );
      });

      adminCard.appendChild(
        el('button', {
          type: 'button',
          className: 'btn btn-outline btn-full',
          onClick: () => onNavigate('history'),
        }, 'VER DIVISÕES NO HISTÓRICO')
      );

      adminCard.appendChild(el('span', { className: 'field-label' }, `INSTRUTORES REGISTRADOS (${appState.instructors.length})`));
      if (appState.instructors.length === 0) {
        adminCard.appendChild(el('p', { className: 'section-subtitle' }, 'Nenhum instrutor registrado.'));
      } else {
        appState.instructors.forEach((inst) => {
          adminCard.appendChild(
            el(
              'div',
              { className: 'tactical-card stack-sm', style: 'background:var(--bg-input)' },
              el('strong', { style: 'font-family:var(--font-display);font-size:17px' }, inst.fullName),
              el('span', { className: 'section-subtitle' }, `QRA ${inst.qra} • ${inst.role}`),
              el('span', { className: 'sector-code' }, `DIVISÃO: ${inst.division}`),
              el(
                'div',
                { className: 'row-gap' },
                el('button', {
                  type: 'button',
                  className: 'btn btn-outline btn-sm flex-1',
                  onClick: () => {
                    ui.editingInstructor = inst;
                    ui.createMode = true;
                    render(container, appState, onNavigate, actions);
                  },
                }, 'EDITAR'),
                el('button', {
                  type: 'button',
                  className: 'btn btn-outline btn-sm flex-1',
                  onClick: async () => {
                    await fb.deleteInstructor(inst.id);
                    if (appState.activeInstructor?.id === inst.id) {
                      await fb.setUserActiveInstructorId(null);
                    }
                    showToast('Instrutor removido.', 'ok');
                  },
                }, 'EXCLUIR')
              )
            )
          );
        });
      }
    }

    root.appendChild(adminCard);
    container.appendChild(root);
  }

  return { render };
}
