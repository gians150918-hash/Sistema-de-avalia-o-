import { el, clear, showToast } from './dom.js';
import { AppDefaults } from './models.js';
import * as fb from './firebase.js';
import { createEvaluationController } from './screens/eval.js';
import { createQuestionsController } from './screens/questions.js';
import { createHistoryController } from './screens/history.js';
import { createSettingsController } from './screens/settings.js';
import { createRosterController } from './screens/roster.js';

const appRoot = document.getElementById('app');

const appState = {
  authLoading: true,
  user: null,
  authError: '',
  route: 'home',
  divisions: [],
  instructors: [],
  questions: [],
  evaluations: [],
  personnel: [],
  settings: {
    adminPin: AppDefaults.DEFAULT_ADMIN_PIN,
    timerMode: 'REGRESSIVO',
    timerDurationMinutes: AppDefaults.DEFAULT_TIMER_MINUTES,
    departmentName: AppDefaults.DEFAULT_DEPARTMENT_NAME,
  },
  activeInstructorId: null,
  get activeInstructor() {
    return this.instructors.find((i) => i.id === this.activeInstructorId) || null;
  },
  adminUnlocked: false,
};

let unsubscribeAll = null;

const evalCtrl = createEvaluationController();
const questionsCtrl = createQuestionsController();
const historyCtrl = createHistoryController();
const settingsCtrl = createSettingsController();
const rosterCtrl = createRosterController();

const actions = {
  unlockAdmin(inputPin) {
    const expected = appState.settings?.adminPin || AppDefaults.DEFAULT_ADMIN_PIN;
    const clean = String(inputPin || '').trim();
    if (clean === expected || clean === AppDefaults.DEFAULT_ADMIN_PIN) {
      appState.adminUnlocked = true;
      showToast('Modo Administrador desbloqueado.', 'ok');
      renderCurrentRoute();
      return true;
    }
    showToast('PIN mestre inválido.');
    return false;
  },
  lockAdmin() {
    appState.adminUnlocked = false;
    showToast('Modo Administrador bloqueado.');
    renderCurrentRoute();
  },
  editEvaluation(ev) {
    evalCtrl.loadForEdit(ev, appState);
    evalCtrl._editing = true;
    navigate('eval');
  },
  async googleSignOut() {
    evalCtrl.stopTimer();
    appState.adminUnlocked = false;
    await fb.signOutGoogle();
    showToast('Conta Google desconectada.');
  },
};

const VALID_ROUTES = new Set(['home', 'eval', 'questions', 'history', 'settings', 'roster']);

function navigate(nextRoute, fromHash = false) {
  const target = VALID_ROUTES.has(nextRoute) ? nextRoute : 'home';
  if (appState.route === 'eval' && target !== 'eval') {
    evalCtrl.stopTimer();
  }
  if (target === 'eval' && appState.route !== 'eval' && !evalCtrl._editing) {
    evalCtrl.resetForNew(appState);
  }
  evalCtrl._editing = false;
  appState.route = target;
  if (!fromHash) {
    const desiredHash = `#${target}`;
    if (window.location.hash !== desiredHash) {
      window.location.hash = desiredHash;
    }
  }
  window.scrollTo({ top: 0, behavior: 'smooth' });
  renderCurrentRoute();
}

window.addEventListener('hashchange', () => {
  const hashRoute = window.location.hash.replace(/^#/, '');
  if (VALID_ROUTES.has(hashRoute) && hashRoute !== appState.route && appState.user) {
    navigate(hashRoute, true);
  }
});

function renderAuthScreen() {
  clear(appRoot);
  const wrap = el('div', { className: 'stack-lg', style: 'padding-top:28px' });

  const hero = el(
    'section',
    { className: 'hero-box' },
    el('img', {
      className: 'hero-bg-img',
      src: './app/src/main/res/drawable/img_taff_hero.jpg',
      alt: '',
      onError: (e) => { e.currentTarget.style.display = 'none'; },
    }),
    el(
      'div',
      { className: 'hero-overlay stack-md' },
      el(
        'div',
        { className: 'row-gap' },
        el('img', {
          className: 'hero-emblem',
          src: './app/src/main/res/drawable/ic_taff_emblem.jpg',
          alt: 'Brasão TAFF Operacional',
          onError: (e) => { e.currentTarget.style.display = 'none'; },
        }),
        el(
          'div',
          {},
          el('span', { className: 'sector-code' }, 'ACESSO CENTRAL • BANCO GLOBAL'),
          el('h1', { className: 'hero-title' }, 'TAFF\nOPERACIONAL')
        )
      ),
      el('p', { className: 'section-subtitle' }, 'Sistema interno de recrutamento e avaliação operacional sincronizado em tempo real entre Android e Web.')
    )
  );
  wrap.appendChild(hero);

  const authCard = el('section', { className: 'tactical-card red-top stack-md' });
  authCard.appendChild(el('span', { className: 'sector-code' }, 'AUTENTICAÇÃO GOOGLE'));
  authCard.appendChild(el('p', { className: 'section-subtitle' }, 'Entre com sua conta Google para acessar o banco de questões, avaliações, histórico e efetivos sincronizados com toda a equipe.'));

  if (appState.authError) {
    authCard.appendChild(el('div', { className: 'alert-box red' }, appState.authError));
  }

  const signBtn = el('button', {
    type: 'button',
    className: 'btn btn-red btn-full',
    onClick: async () => {
      appState.authError = '';
      signBtn.disabled = true;
      signBtn.textContent = 'CONECTANDO COM GOOGLE...';
      try {
        await fb.signInWithGoogle();
      } catch (err) {
        appState.authError = fb.mapAuthErrorMessage(err);
        signBtn.disabled = false;
        signBtn.textContent = 'ENTRAR COM CONTA GOOGLE';
        renderAuthScreen();
      }
    },
  }, 'ENTRAR COM CONTA GOOGLE');

  authCard.appendChild(signBtn);
  wrap.appendChild(authCard);
  appRoot.appendChild(wrap);
}

function renderHomeScreen() {
  clear(appRoot);
  const root = el('div', { className: 'stack-md' });

  const inst = appState.activeInstructor;
  const hero = el(
    'section',
    { className: 'hero-box' },
    el('img', {
      className: 'hero-bg-img',
      src: './app/src/main/res/drawable/img_taff_hero.jpg',
      alt: '',
      onError: (e) => { e.currentTarget.style.display = 'none'; },
    }),
    el(
      'div',
      { className: 'hero-overlay stack-md' },
      el(
        'div',
        { className: 'row-gap' },
        el('img', {
          className: 'hero-emblem',
          src: './app/src/main/res/drawable/ic_taff_emblem.jpg',
          alt: 'Brasão TAFF Operacional',
          onError: (e) => { e.currentTarget.style.display = 'none'; },
        }),
        el(
          'div',
          {},
          el('span', { className: 'sector-code' }, 'COMANDO INTERNO • UNIDADE OPERACIONAL'),
          el('h1', { className: 'hero-title' }, 'TAFF\nOPERACIONAL')
        )
      ),
      el('span', { className: 'mono-label' }, 'SISTEMA INTERNO DE RECRUTAMENTO E AVALIAÇÃO OPERACIONAL'),
      inst
        ? el(
            'div',
            { className: 'tactical-card row-between', style: 'background:rgba(16,16,20,0.88);padding:10px 12px' },
            el('span', { className: 'mono-label', style: 'color:var(--text-main)' }, `${inst.fullName} • ${inst.qra}`),
            el('span', { className: 'sector-code' }, inst.division)
          )
        : null
    )
  );
  root.appendChild(hero);

  const activeEvalCount = appState.evaluations.filter((e) => !e.trashed).length;

  const menuItems = [
    {
      code: 'OP-01',
      title: 'INICIAR AVALIAÇÃO',
      desc: 'Aplicar prova operacional a um candidato',
      icon: '▶',
      featured: true,
      route: 'eval',
    },
    {
      code: 'OP-02',
      title: 'BANCO DE QUESTÕES',
      desc: `Estruturar e organizar perguntas da prova (${appState.questions.length} ativas)`,
      icon: '▤',
      route: 'questions',
    },
    {
      code: 'OP-03',
      title: 'HISTÓRICO DE CANDIDATOS',
      desc: `Consultar avaliações e resultados registrados (${activeEvalCount})`,
      icon: '⊞',
      route: 'history',
    },
    {
      code: 'OP-04',
      title: 'CONFIGURAÇÕES',
      desc: 'Definir parâmetros do sistema e da unidade',
      icon: '⚙',
      route: 'settings',
    },
    {
      code: 'OP-05',
      title: 'LISTA DE EFETIVOS',
      desc: `Consultar efetivos por nome, patente e divisão (${appState.personnel.length})`,
      icon: '★',
      route: 'roster',
    },
  ];

  menuItems.forEach((item) => {
    root.appendChild(
      el(
        'button',
        {
          type: 'button',
          className: `menu-card ${item.featured ? 'featured' : ''}`,
          onClick: () => navigate(item.route),
        },
        el(
          'div',
          { className: 'flex-1' },
          el('span', { className: 'sector-code' }, item.code),
          el('div', { className: 'menu-card-title' }, item.title),
          el('p', { className: 'menu-card-desc' }, item.desc)
        ),
        el('div', { className: 'menu-card-icon' }, item.icon)
      )
    );
  });

  root.appendChild(
    el(
      'footer',
      { className: 'row-between', style: 'padding:8px 4px' },
      el('span', { className: 'mono-label' }, 'USO RESTRITO • AVALIADORES'),
      el(
        'div',
        { style: 'text-align:right' },
        el('div', { className: 'sector-code' }, 'STATUS //'),
        el('div', { className: 'mono-label', style: 'color:var(--green-ok);font-weight:700' }, 'OPERACIONAL')
      )
    )
  );

  appRoot.appendChild(root);
}

function renderCurrentRoute() {
  if (appState.authLoading) {
    clear(appRoot);
    appRoot.appendChild(
      el(
        'div',
        { className: 'boot-loader' },
        el('div', { className: 'boot-spinner' }),
        el('p', { className: 'mono-label' }, 'CONECTANDO AO BANCO GLOBAL...')
      )
    );
    return;
  }

  if (!appState.user) {
    renderAuthScreen();
    return;
  }

  switch (appState.route) {
    case 'eval':
      evalCtrl.render(appRoot, appState, navigate);
      break;
    case 'questions':
      questionsCtrl.render(appRoot, appState, navigate, actions);
      break;
    case 'history':
      historyCtrl.render(appRoot, appState, navigate, actions);
      break;
    case 'settings':
      settingsCtrl.render(appRoot, appState, navigate, actions);
      break;
    case 'roster':
      rosterCtrl.render(appRoot, appState, navigate, actions);
      break;
    case 'home':
    default:
      renderHomeScreen();
      break;
  }
}

let scheduledRender = false;
function scheduleSafeRender() {
  // Preserve active input typing in eval/settings/search without wiping live input focus unnecessarily
  if (appState.route === 'eval') return;
  const activeTag = document.activeElement?.tagName;
  if (activeTag === 'INPUT' || activeTag === 'TEXTAREA' || activeTag === 'SELECT') return;
  if (scheduledRender) return;
  scheduledRender = true;
  requestAnimationFrame(() => {
    scheduledRender = false;
    renderCurrentRoute();
  });
}

fb.completeRedirectSignIn().catch((err) => {
  appState.authError = fb.mapAuthErrorMessage(err);
});

fb.observeAuth(async (user) => {
  appState.authLoading = false;
  appState.user = user;
  if (unsubscribeAll) {
    unsubscribeAll();
    unsubscribeAll = null;
  }

  if (user) {
    renderCurrentRoute();
    fb.ensureSeededDefaults().catch((err) => {
      console.error('Seed error:', err);
    });
    unsubscribeAll = fb.subscribeGlobalData(user.uid, {
      onDivisions: (list) => {
        appState.divisions = list;
        scheduleSafeRender();
      },
      onInstructors: (list) => {
        appState.instructors = list;
        scheduleSafeRender();
      },
      onQuestions: (list) => {
        appState.questions = list;
        scheduleSafeRender();
      },
      onEvaluations: (list) => {
        appState.evaluations = list;
        scheduleSafeRender();
      },
      onSettings: (s) => {
        appState.settings = s;
        scheduleSafeRender();
      },
      onActiveInstructorId: (id) => {
        appState.activeInstructorId = id;
        scheduleSafeRender();
      },
      onPersonnel: (list) => {
        appState.personnel = list;
        scheduleSafeRender();
      },
      onError: (source, err) => {
        console.error(`Firestore [${source}] error:`, err);
        showToast(`Erro de sincronização (${source}): ${err?.message || 'verifique permissões'}`);
      },
    });
  } else {
    appState.route = 'home';
    renderCurrentRoute();
  }
});
