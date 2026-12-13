import { logout } from './auth.js';
import { escapeHtml } from './utils.js';

const NAV_ITEMS = [
  { id: 'dashboard', href: '/index.html', icon: 'bi-grid-1x2', label: 'Dashboard' },
  { id: 'callers', href: '/callers.html', icon: 'bi-people', label: 'Callers' },
  { id: 'agents', href: '/agents.html', icon: 'bi-headset', label: 'Agents' },
  { id: 'queue', href: '/queue.html', icon: 'bi-diagram-3', label: 'Call Queue' },
  { id: 'calls', href: '/calls.html', icon: 'bi-telephone', label: 'Call Logs' },
  { id: 'feedback', href: '/feedback.html', icon: 'bi-star', label: 'Feedback' },
  { id: 'reports', href: '/reports.html', icon: 'bi-bar-chart-line', label: 'Reports' },
  { id: 'settings', href: '/settings.html', icon: 'bi-sliders', label: 'Settings' },
];

const BRAND_SVG = `
  <svg width="28" height="28" viewBox="0 0 28 28" fill="none" aria-hidden="true">
    <rect width="28" height="28" rx="6" fill="#0F766E"/>
    <path d="M8.5 10.5C8.5 9.67 9.17 9 10 9H12.2C12.66 9 13.06 9.31 13.17 9.76L13.66 11.72C13.75 12.1 13.6 12.5 13.28 12.73L12.1 13.57C12.72 14.84 13.76 15.88 15.03 16.5L15.87 15.32C16.1 15 16.5 14.85 16.88 14.94L18.84 15.43C19.29 15.54 19.6 15.94 19.6 16.4V18.6C19.6 19.43 18.93 20.1 18.1 20.1C12.8 20.1 8.5 15.8 8.5 10.5Z" fill="#FFFFFF"/>
    <circle cx="19" cy="9" r="2.5" fill="#5EEAD4"/>
  </svg>
`;

export function initLayout({ activePage, pageTitle, user }) {
  const shell = document.getElementById('app-shell');
  if (!shell) return;

  const navHtml = NAV_ITEMS.map((item) => {
    const isActive = item.id === activePage;
    return `
      <li>
        <a href="${item.href}" class="sidebar-link ${isActive ? 'active' : ''}" ${isActive ? 'aria-current="page"' : ''}>
          <i class="bi ${item.icon}" aria-hidden="true"></i>
          <span>${item.label}</span>
        </a>
      </li>
    `;
  }).join('');

  const mainContent = shell.querySelector('#main-content-slot');
  const mainInner = mainContent ? mainContent.innerHTML : '';

  shell.innerHTML = `
    <a class="skip-link" href="#main-content">Skip to main content</a>
    <div class="sidebar-backdrop" id="sidebar-backdrop"></div>
    <aside class="app-sidebar" id="app-sidebar" aria-label="Primary Navigation">
      <div class="sidebar-brand">
        ${BRAND_SVG}
        <span>CCMS Desk</span>
      </div>
      <nav class="sidebar-nav">
        <div class="sidebar-section-label">Operations</div>
        <ul class="sidebar-nav-list">${navHtml}</ul>
      </nav>
      <div class="sidebar-footer">
        <button type="button" class="sidebar-link" id="sidebar-logout-btn">
          <i class="bi bi-box-arrow-left" aria-hidden="true"></i>
          <span>Logout</span>
        </button>
      </div>
    </aside>

    <div class="app-main">
      <header class="app-topbar">
        <div class="topbar-left">
          <button type="button" class="btn btn-sm btn-outline-secondary sidebar-toggle-btn" id="sidebar-toggle-btn"
                  aria-label="Toggle navigation menu" aria-expanded="false" aria-controls="app-sidebar">
            <i class="bi bi-list" aria-hidden="true"></i>
          </button>
          <h1 class="topbar-title">${escapeHtml(pageTitle)}</h1>
          <span class="live-pill d-none d-md-inline-flex"><span class="live-dot" aria-hidden="true"></span>MySQL Live</span>
        </div>
        <div class="topbar-right">
          <form class="topbar-search" id="global-search-form" role="search">
            <label for="global-search-input" class="sr-only">Search calls</label>
            <div class="input-group input-group-sm">
              <span class="input-group-text bg-white"><i class="bi bi-search" aria-hidden="true"></i></span>
              <input type="search" id="global-search-input" class="form-control" placeholder="Search calls...">
            </div>
          </form>
          <a href="/queue.html" class="btn btn-sm btn-outline-secondary" title="View Call Queue" aria-label="View Call Queue">
            <i class="bi bi-bell" aria-hidden="true"></i>
          </a>
          <div class="dropdown">
            <button class="btn btn-sm btn-outline-secondary dropdown-toggle d-flex align-items-center gap-2"
                    type="button" data-bs-toggle="dropdown" aria-expanded="false">
              <i class="bi bi-person-circle" aria-hidden="true"></i>
              <span class="d-none d-sm-inline">${escapeHtml(user?.fullName || user?.username || 'User')}</span>
              <span class="badge text-bg-light border">${escapeHtml(user?.role || '')}</span>
            </button>
            <ul class="dropdown-menu dropdown-menu-end">
              <li><span class="dropdown-item-text small text-muted">${escapeHtml(user?.email || '')}</span></li>
              <li><hr class="dropdown-divider"></li>
              <li><a class="dropdown-item" href="/settings.html"><i class="bi bi-sliders me-2" aria-hidden="true"></i>Settings</a></li>
              <li><button class="dropdown-item text-danger" type="button" id="topbar-logout-btn"><i class="bi bi-box-arrow-left me-2" aria-hidden="true"></i>Logout</button></li>
            </ul>
          </div>
        </div>
      </header>

      <main class="app-content" id="main-content" tabindex="-1">
        <div id="alert-region" class="alert-region" aria-live="polite"></div>
        ${mainInner}
      </main>
    </div>

    <div class="modal fade" id="ccmsConfirmModal" tabindex="-1" aria-labelledby="ccmsConfirmTitle" aria-hidden="true">
      <div class="modal-dialog modal-dialog-centered">
        <div class="modal-content">
          <div class="modal-header">
            <h2 class="modal-title fs-6 fw-semibold" id="ccmsConfirmTitle">Confirm Action</h2>
            <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Close"></button>
          </div>
          <div class="modal-body" id="ccmsConfirmBody"></div>
          <div class="modal-footer">
            <button type="button" class="btn btn-sm btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>
            <button type="button" class="btn btn-sm btn-danger" id="ccmsConfirmBtn">Confirm</button>
          </div>
        </div>
      </div>
    </div>
  `;

  shell.classList.add('is-ready');

  const sidebar = document.getElementById('app-sidebar');
  const backdrop = document.getElementById('sidebar-backdrop');
  const toggleBtn = document.getElementById('sidebar-toggle-btn');

  function toggleSidebar(forceOpen) {
    const open = forceOpen !== undefined ? forceOpen : !sidebar.classList.contains('open');
    sidebar.classList.toggle('open', open);
    backdrop.classList.toggle('open', open);
    toggleBtn?.setAttribute('aria-expanded', String(open));
  }

  toggleBtn?.addEventListener('click', () => toggleSidebar());
  backdrop?.addEventListener('click', () => toggleSidebar(false));
  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape' && sidebar.classList.contains('open')) {
      toggleSidebar(false);
    }
  });

  document.getElementById('sidebar-logout-btn')?.addEventListener('click', logout);
  document.getElementById('topbar-logout-btn')?.addEventListener('click', logout);

  document.getElementById('global-search-form')?.addEventListener('submit', (e) => {
    e.preventDefault();
    const q = document.getElementById('global-search-input').value.trim();
    if (q) {
      window.location.href = `/calls.html?search=${encodeURIComponent(q)}`;
    }
  });
}

export function showAlert(message, type = 'success', { retryFn = null } = {}) {
  const region = document.getElementById('alert-region');
  if (!region) return;

  const map = {
    success: { cls: 'alert-success', icon: 'bi-check-circle-fill' },
    error: { cls: 'alert-danger', icon: 'bi-exclamation-triangle-fill' },
    warning: { cls: 'alert-warning', icon: 'bi-exclamation-circle-fill' },
    info: { cls: 'alert-info', icon: 'bi-info-circle-fill' },
  };
  const cfg = map[type] || map.info;

  const alertEl = document.createElement('div');
  alertEl.className = `alert ${cfg.cls} alert-dismissible d-flex align-items-center justify-content-between gap-2 py-2 px-3 mb-2`;
  alertEl.setAttribute('role', type === 'error' ? 'alert' : 'status');

  const content = document.createElement('div');
  content.className = 'd-flex align-items-center gap-2';
  content.innerHTML = `<i class="bi ${cfg.icon}" aria-hidden="true"></i><span>${escapeHtml(message)}</span>`;

  const actions = document.createElement('div');
  actions.className = 'd-flex align-items-center gap-2';
  if (typeof retryFn === 'function') {
    const retryBtn = document.createElement('button');
    retryBtn.type = 'button';
    retryBtn.className = 'btn btn-sm btn-outline-danger';
    retryBtn.textContent = 'Retry';
    retryBtn.addEventListener('click', () => {
      alertEl.remove();
      retryFn();
    });
    actions.appendChild(retryBtn);
  }

  const closeBtn = document.createElement('button');
  closeBtn.type = 'button';
  closeBtn.className = 'btn-close position-static p-1';
  closeBtn.setAttribute('aria-label', 'Dismiss message');
  closeBtn.addEventListener('click', () => alertEl.remove());
  actions.appendChild(closeBtn);

  alertEl.appendChild(content);
  alertEl.appendChild(actions);

  region.innerHTML = '';
  region.appendChild(alertEl);
}

export function confirmAction({ title = 'Confirm Action', message, confirmLabel = 'Confirm', variant = 'danger' }) {
  return new Promise((resolve) => {
    const modalEl = document.getElementById('ccmsConfirmModal');
    const titleEl = document.getElementById('ccmsConfirmTitle');
    const bodyEl = document.getElementById('ccmsConfirmBody');
    const confirmBtn = document.getElementById('ccmsConfirmBtn');

    titleEl.textContent = title;
    bodyEl.textContent = message;
    confirmBtn.textContent = confirmLabel;
    confirmBtn.className = `btn btn-sm btn-${variant}`;

    const modal = bootstrap.Modal.getOrCreateInstance(modalEl);
    let settled = false;

    const onConfirm = () => {
      settled = true;
      modal.hide();
      cleanup();
      resolve(true);
    };
    const onHidden = () => {
      if (!settled) {
        cleanup();
        resolve(false);
      }
    };
    const cleanup = () => {
      confirmBtn.removeEventListener('click', onConfirm);
      modalEl.removeEventListener('hidden.bs.modal', onHidden);
    };

    confirmBtn.addEventListener('click', onConfirm);
    modalEl.addEventListener('hidden.bs.modal', onHidden);
    modal.show();
  });
}
