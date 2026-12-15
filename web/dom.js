export function el(tag, attrs = {}, ...children) {
  const node = document.createElement(tag);
  for (const [k, v] of Object.entries(attrs || {})) {
    if (v === null || v === undefined || v === false) continue;
    if (k === 'className') {
      node.className = v;
    } else if (k === 'dataset') {
      Object.assign(node.dataset, v);
    } else if (k.startsWith('on') && typeof v === 'function') {
      node.addEventListener(k.slice(2).toLowerCase(), v);
    } else if (k === 'checked' || k === 'disabled' || k === 'selected' || k === 'value') {
      node[k] = v;
    } else if (v === true) {
      node.setAttribute(k, '');
    } else {
      node.setAttribute(k, String(v));
    }
  }
  for (const child of children.flat(Infinity)) {
    if (child === null || child === undefined || child === false) continue;
    node.appendChild(
      child instanceof Node ? child : document.createTextNode(String(child))
    );
  }
  return node;
}

export function clear(node) {
  while (node.firstChild) node.removeChild(node.firstChild);
}

export function showToast(message, tone = 'info') {
  const root = document.getElementById('toast-root');
  if (!root) return;
  const item = el('div', { className: `toast ${tone === 'ok' ? 'ok' : ''}` }, message);
  root.appendChild(item);
  setTimeout(() => {
    item.remove();
  }, 3400);
}

let activeCloseModal = null;

export function closeModal() {
  const root = document.getElementById('modal-root');
  if (root) {
    root.classList.remove('open');
    clear(root);
  }
  activeCloseModal = null;
}

export function openModal({ title, bodyNodes = [], confirmLabel, confirmTone = 'red', cancelLabel = 'CANCELAR', onConfirm }) {
  const root = document.getElementById('modal-root');
  if (!root) return;
  clear(root);

  const actions = el('div', { className: 'modal-actions' });
  if (cancelLabel) {
    actions.appendChild(
      el('button', {
        type: 'button',
        className: 'btn btn-outline btn-sm',
        onClick: () => closeModal(),
      }, cancelLabel)
    );
  }
  if (confirmLabel) {
    const confirmClass =
      confirmTone === 'warn'
        ? 'btn btn-outline warn-border btn-sm'
        : 'btn btn-red btn-sm';
    actions.appendChild(
      el('button', {
        type: 'button',
        className: confirmClass,
        onClick: async () => {
          if (onConfirm) {
            try {
              const shouldClose = await onConfirm();
              if (shouldClose !== false) closeModal();
            } catch (err) {
              showToast(err?.message || 'Erro ao executar operação.');
            }
          } else {
            closeModal();
          }
        },
      }, confirmLabel)
    );
  }

  const panel = el(
    'div',
    { className: 'modal-panel', role: 'dialog', 'aria-modal': 'true' },
    el('h3', { className: 'modal-title' }, title),
    ...bodyNodes,
    actions
  );

  root.appendChild(panel);
  root.classList.add('open');

  const onBackdrop = (ev) => {
    if (ev.target === root) {
      root.removeEventListener('click', onBackdrop);
      closeModal();
    }
  };
  root.addEventListener('click', onBackdrop);
  activeCloseModal = closeModal;
}

window.addEventListener('keydown', (ev) => {
  if (ev.key === 'Escape' && activeCloseModal) {
    activeCloseModal();
  }
});

export function buildTopBar(onBack) {
  return el(
    'header',
    { className: 'topbar' },
    el(
      'div',
      { className: 'brand-inline' },
      el('img', {
        className: 'emblem-thumb',
        src: './app/src/main/res/drawable/ic_taff_emblem.jpg',
        alt: 'Brasão TAFF Operacional',
        onError: (e) => { e.currentTarget.style.display = 'none'; },
      }),
      el('span', { className: 'brand-title-sm' }, 'TAFF OPERACIONAL')
    ),
    el(
      'button',
      {
        type: 'button',
        className: 'btn btn-outline btn-sm',
        onClick: onBack,
      },
      '← VOLTAR'
    )
  );
}

export function buildSectionHeader(sectorCode, title, subtitle) {
  return el(
    'div',
    { className: 'section-header' },
    el('span', { className: 'sector-code' }, sectorCode),
    el('h1', { className: 'section-title' }, title),
    subtitle ? el('p', { className: 'section-subtitle' }, subtitle) : null
  );
}

export function buildAdminActiveBanner(onLock) {
  return el(
    'div',
    { className: 'alert-box green row-between' },
    el(
      'div',
      { className: 'stack-sm', style: 'gap:2px' },
      el('strong', {}, 'MODO ADMINISTRADOR ATIVO'),
      el('span', { style: 'font-size:12px;color:var(--text-muted)' }, 'Edição global desbloqueada nesta sessão.')
    ),
    el(
      'button',
      {
        type: 'button',
        className: 'btn btn-outline btn-sm',
        onClick: onLock,
      },
      'BLOQUEAR ADMIN'
    )
  );
}

export function buildTextField({
  label,
  value = '',
  placeholder = '',
  type = 'text',
  multiline = false,
  rows = 3,
  onInput,
}) {
  const inputEl = multiline
    ? el('textarea', {
        className: 'textarea',
        rows,
        placeholder,
        value,
        onInput: (e) => onInput && onInput(e.target.value),
      })
    : el('input', {
        className: 'input',
        type,
        placeholder,
        value,
        onInput: (e) => onInput && onInput(e.target.value),
      });

  if (multiline) inputEl.value = value;

  return el(
    'label',
    { className: 'field-group' },
    el('span', { className: 'field-label' }, label),
    inputEl
  );
}

export function buildSelectField({ label, value, options, onChange }) {
  const selectEl = el(
    'select',
    {
      className: 'select',
      onChange: (e) => onChange && onChange(e.target.value),
    },
    options.map((opt) => {
      const optVal = typeof opt === 'string' ? opt : opt.value;
      const optLabel = typeof opt === 'string' ? opt : opt.label;
      return el('option', { value: optVal, selected: optVal === value }, optLabel);
    })
  );
  selectEl.value = value;
  return el(
    'label',
    { className: 'field-group' },
    el('span', { className: 'field-label' }, label),
    selectEl
  );
}

export function promptAdminUnlockModal({ subtitle, onUnlock }) {
  let pin = '';
  let errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });
  const field = buildTextField({
    label: 'PIN TÁTICO DO ADMINISTRADOR',
    placeholder: 'Digite o PIN mestre',
    type: 'password',
    onInput: (v) => {
      pin = v;
      errNode.style.display = 'none';
    },
  });

  openModal({
    title: 'DESBLOQUEAR ADMIN',
    bodyNodes: [
      el('p', { className: 'section-subtitle' }, subtitle || 'Digite o PIN tático do administrador para liberar esta operação.'),
      field,
      errNode,
    ],
    confirmLabel: 'DESBLOQUEAR',
    onConfirm: () => {
      if (onUnlock(pin)) {
        return true;
      }
      errNode.textContent = 'PIN mestre inválido.';
      errNode.style.display = 'block';
      return false;
    },
  });
}

export function promptNewDivisionModal(onCreate) {
  let name = '';
  const errNode = el('p', { className: 'mono-label', style: 'color:var(--red-primary);display:none' });
  const field = buildTextField({
    label: 'NOME DA NOVA DIVISÃO',
    placeholder: 'Ex.: GATE, CHOQUE, TÁTICO',
    onInput: (v) => {
      name = v;
      errNode.style.display = 'none';
    },
  });

  openModal({
    title: 'NOVA DIVISÃO OPERACIONAL',
    bodyNodes: [field, errNode],
    confirmLabel: 'CRIAR DIVISÃO',
    onConfirm: async () => {
      const clean = name.trim();
      if (clean.length < 2) {
        errNode.textContent = 'Informe ao menos 2 caracteres.';
        errNode.style.display = 'block';
        return false;
      }
      await onCreate(clean);
      return true;
    },
  });
}

export function promptDeleteDivisionModal(div, onConfirmDelete) {
  openModal({
    title: 'EXCLUIR DIVISÃO',
    bodyNodes: [
      el('p', { className: 'section-subtitle' }, `Tem certeza que deseja excluir a divisão "${div.name}"? Os registros históricos existentes continuam preservados.`),
    ],
    confirmLabel: 'EXCLUIR',
    onConfirm: async () => {
      await onConfirmDelete(div.id);
      return true;
    },
  });
}
