import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { confirmAction, initLayout, showAlert } from '../layout.js';
import {
  applyFieldErrors, clearFormErrors, escapeHtml, formatDateTime,
  formatDuration, renderPagination, renderStatusBadge, setButtonLoading
} from '../utils.js';

let currentPage = 0;
let callerModal;
let detailModal;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'callers', pageTitle: 'Callers', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'callers', pageTitle: 'Callers', user });
  callerModal = new bootstrap.Modal(document.getElementById('callerFormModal'));
  detailModal = new bootstrap.Modal(document.getElementById('callerDetailModal'));

  document.getElementById('add-caller-btn').addEventListener('click', () => openFormModal());
  document.getElementById('caller-filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    currentPage = 0;
    loadCallers();
  });
  document.getElementById('caller-sort').addEventListener('change', () => {
    currentPage = 0;
    loadCallers();
  });
  document.getElementById('caller-form').addEventListener('submit', handleSave);

  await loadCallers();
}

async function loadCallers() {
  const wrap = document.getElementById('callers-table-wrap');
  wrap.innerHTML = `<div class="p-4 text-center text-muted">Loading callers...</div>`;

  const search = document.getElementById('caller-search').value.trim();
  const [sortBy, sortDir] = document.getElementById('caller-sort').value.split(',');

  try {
    const params = new URLSearchParams({ page: currentPage, size: 10, sortBy, sortDir });
    if (search) params.set('search', search);

    const data = await api.get(`/api/callers?${params}`);
    renderTable(data.content || []);
    renderPagination(document.getElementById('callers-pagination'), data, (p) => {
      currentPage = p;
      loadCallers();
    });
  } catch (err) {
    wrap.innerHTML = '';
    showAlert(err.message, 'error', { retryFn: loadCallers });
  }
}

function renderTable(callers) {
  const wrap = document.getElementById('callers-table-wrap');
  if (callers.length === 0) {
    wrap.innerHTML = `
      <div class="empty-state">
        <div class="empty-state-icon"><i class="bi bi-people" aria-hidden="true"></i></div>
        <div class="empty-state-title">No callers found</div>
        <p class="small mb-3">Add a caller to register incoming calls and track support history.</p>
        <button type="button" class="btn btn-sm btn-primary" id="empty-add-caller-btn">Add Caller</button>
      </div>
    `;
    document.getElementById('empty-add-caller-btn')?.addEventListener('click', () => openFormModal());
    return;
  }

  const rows = callers.map((c) => `
    <tr>
      <td class="tabular-nums text-muted">#${c.id}</td>
      <td class="fw-medium">${escapeHtml(c.fullName)}</td>
      <td class="tabular-nums">${escapeHtml(c.phoneNumber)}</td>
      <td>${c.email ? escapeHtml(c.email) : '<span class="text-muted">—</span>'}</td>
      <td class="tabular-nums">${c.totalCalls}</td>
      <td class="small text-muted">${formatDateTime(c.createdAt)}</td>
      <td class="text-end text-nowrap">
        <button type="button" class="btn btn-sm btn-outline-secondary me-1" data-action="view" data-id="${c.id}" aria-label="View ${escapeHtml(c.fullName)}">
          <i class="bi bi-clock-history" aria-hidden="true"></i> History
        </button>
        <button type="button" class="btn btn-sm btn-outline-secondary me-1" data-action="edit" data-id="${c.id}" aria-label="Edit ${escapeHtml(c.fullName)}">
          <i class="bi bi-pencil" aria-hidden="true"></i>
        </button>
        <button type="button" class="btn btn-sm btn-outline-danger" data-action="delete" data-id="${c.id}" data-name="${escapeHtml(c.fullName)}" aria-label="Delete ${escapeHtml(c.fullName)}">
          <i class="bi bi-trash" aria-hidden="true"></i>
        </button>
      </td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>ID</th><th>Full Name</th><th>Phone Number</th><th>Email</th><th>Calls</th><th>Created</th><th class="text-end">Actions</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;

  wrap.querySelectorAll('button[data-action]').forEach((btn) => {
    const id = Number(btn.dataset.id);
    const action = btn.dataset.action;
    if (action === 'view') btn.addEventListener('click', () => openDetailModal(id));
    if (action === 'edit') btn.addEventListener('click', () => openEditModal(id));
    if (action === 'delete') btn.addEventListener('click', () => handleDelete(id, btn.dataset.name));
  });
}

function openFormModal(caller = null) {
  const form = document.getElementById('caller-form');
  clearFormErrors(form);
  form.reset();
  document.getElementById('caller-id').value = caller ? caller.id : '';
  document.getElementById('callerModalTitle').textContent = caller ? `Edit Caller #${caller.id}` : 'Add Caller';
  if (caller) {
    form.fullName.value = caller.fullName || '';
    form.phoneNumber.value = caller.phoneNumber || '';
    form.email.value = caller.email || '';
    form.notes.value = caller.notes || '';
  }
  callerModal.show();
}

async function openEditModal(id) {
  try {
    const caller = await api.get(`/api/callers/${id}`);
    openFormModal(caller);
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function handleSave(e) {
  e.preventDefault();
  const form = e.target;
  clearFormErrors(form);
  const saveBtn = document.getElementById('caller-save-btn');

  const id = form.id.value;
  const payload = {
    fullName: form.fullName.value.trim(),
    phoneNumber: form.phoneNumber.value.trim(),
    email: form.email.value.trim() || null,
    notes: form.notes.value.trim() || null,
  };

  const clientErrors = {};
  if (payload.fullName.length < 2) clientErrors.fullName = 'Full name must be at least 2 characters.';
  if (!payload.phoneNumber) clientErrors.phoneNumber = 'Phone number is required.';
  if (Object.keys(clientErrors).length > 0) {
    applyFieldErrors(form, clientErrors);
    return;
  }

  setButtonLoading(saveBtn, true);
  try {
    if (id) {
      await api.put(`/api/callers/${id}`, payload);
      showAlert('Caller updated successfully.', 'success');
    } else {
      await api.post('/api/callers', payload);
      showAlert('Caller added successfully.', 'success');
    }
    callerModal.hide();
    await loadCallers();
  } catch (err) {
    applyFieldErrors(form, err.fieldErrors);
    if (!err.fieldErrors || Object.keys(err.fieldErrors).length === 0) {
      showAlert(err.message, 'error');
    }
  } finally {
    setButtonLoading(saveBtn, false);
  }
}

async function handleDelete(id, name) {
  const confirmed = await confirmAction({
    title: 'Delete Caller',
    message: `Are you sure you want to delete caller "${name}"? Callers with existing call logs cannot be deleted.`,
    confirmLabel: 'Delete Caller',
  });
  if (!confirmed) return;

  try {
    await api.delete(`/api/callers/${id}`);
    showAlert(`Caller "${name}" deleted.`, 'success');
    await loadCallers();
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function openDetailModal(id) {
  const body = document.getElementById('caller-detail-body');
  body.innerHTML = `<div class="p-3 text-center text-muted">Loading caller history...</div>`;
  detailModal.show();

  try {
    const [caller, callsPage] = await Promise.all([
      api.get(`/api/callers/${id}`),
      api.get(`/api/callers/${id}/calls?page=0&size=20`),
    ]);

    const calls = callsPage.content || [];
    const historyHtml = calls.length === 0
      ? `<p class="text-muted small mb-0">No previous calls recorded for this caller.</p>`
      : `<table class="cc-table">
          <thead><tr><th>ID</th><th>Subject</th><th>Agent</th><th>Status</th><th>Duration</th><th>Date</th></tr></thead>
          <tbody>${calls.map((cl) => `
            <tr>
              <td class="tabular-nums">#${cl.id}</td>
              <td>${escapeHtml(cl.subject)}</td>
              <td>${cl.agentName ? escapeHtml(cl.agentName) : '<span class="text-muted">—</span>'}</td>
              <td>${renderStatusBadge(cl.status)}</td>
              <td class="tabular-nums">${formatDuration(cl.durationSeconds)}</td>
              <td class="small text-muted">${formatDateTime(cl.createdAt)}</td>
            </tr>
          `).join('')}</tbody>
        </table>`;

    body.innerHTML = `
      <div class="row g-2 mb-3 small">
        <div class="col-sm-6"><strong>Name:</strong> ${escapeHtml(caller.fullName)}</div>
        <div class="col-sm-6"><strong>Phone:</strong> <span class="tabular-nums">${escapeHtml(caller.phoneNumber)}</span></div>
        <div class="col-sm-6"><strong>Email:</strong> ${escapeHtml(caller.email || '—')}</div>
        <div class="col-sm-6"><strong>Created:</strong> ${formatDateTime(caller.createdAt)}</div>
        ${caller.notes ? `<div class="col-12"><strong>Notes:</strong> ${escapeHtml(caller.notes)}</div>` : ''}
      </div>
      <h4 class="fs-6 fw-semibold mb-2">Previous Calls (${calls.length})</h4>
      <div class="cc-table-wrap border rounded">${historyHtml}</div>
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(err.message)}</div>`;
  }
}

bootstrap();
