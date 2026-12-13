import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { confirmAction, initLayout, showAlert } from '../layout.js';
import {
  applyFieldErrors, clearFormErrors, escapeHtml, formatDateTime,
  formatDuration, renderPagination, renderStatusBadge, setButtonLoading
} from '../utils.js';

let currentPage = 0;
let isAdmin = false;
let agentModal;
let detailModal;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'agents', pageTitle: 'Agents', user: cached });
  const user = await requireAuth();
  if (!user) return;
  isAdmin = user.role === 'ADMIN';
  if (!cached) initLayout({ activePage: 'agents', pageTitle: 'Agents', user });
  agentModal = new bootstrap.Modal(document.getElementById('agentFormModal'));
  detailModal = new bootstrap.Modal(document.getElementById('agentDetailModal'));

  if (isAdmin) {
    const addBtn = document.getElementById('add-agent-btn');
    addBtn.classList.remove('d-none');
    addBtn.addEventListener('click', () => openFormModal());
  }

  document.getElementById('agent-filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    currentPage = 0;
    loadAgents();
  });
  document.getElementById('agent-availability-filter').addEventListener('change', () => {
    currentPage = 0;
    loadAgents();
  });
  document.getElementById('agent-form').addEventListener('submit', handleSave);

  await loadAgents();
}

async function loadAgents() {
  const wrap = document.getElementById('agents-table-wrap');
  wrap.innerHTML = `<div class="p-4 text-center text-muted">Loading agents...</div>`;

  const search = document.getElementById('agent-search').value.trim();
  const availability = document.getElementById('agent-availability-filter').value;

  try {
    const params = new URLSearchParams({ page: currentPage, size: 10 });
    if (search) params.set('search', search);
    if (availability) params.set('availability', availability);

    const data = await api.get(`/api/agents?${params}`);
    renderTable(data.content || []);
    renderPagination(document.getElementById('agents-pagination'), data, (p) => {
      currentPage = p;
      loadAgents();
    });
  } catch (err) {
    wrap.innerHTML = '';
    showAlert(err.message, 'error', { retryFn: loadAgents });
  }
}

function renderTable(agents) {
  const wrap = document.getElementById('agents-table-wrap');
  if (agents.length === 0) {
    wrap.innerHTML = `
      <div class="empty-state">
        <div class="empty-state-icon"><i class="bi bi-headset" aria-hidden="true"></i></div>
        <div class="empty-state-title">No agents found</div>
        <p class="small mb-0">Try adjusting your search or availability filter.</p>
      </div>
    `;
    return;
  }

  const rows = agents.map((a) => `
    <tr>
      <td class="tabular-nums fw-medium">${escapeHtml(a.agentCode)}</td>
      <td><div class="fw-medium">${escapeHtml(a.fullName)}</div><div class="small text-muted">${escapeHtml(a.email)}</div></td>
      <td>${renderStatusBadge(a.availability)}</td>
      <td>${a.activeCallId ? `<span class="small">Call #${a.activeCallId} (${escapeHtml(a.activeCallerName)})</span>` : '<span class="text-muted small">None</span>'}</td>
      <td class="tabular-nums">${a.completedCalls}</td>
      <td class="tabular-nums">${a.averageDurationSeconds != null ? formatDuration(a.averageDurationSeconds) : '—'}</td>
      <td class="text-end text-nowrap">
        <select class="form-select form-select-sm d-inline-block w-auto me-1" aria-label="Change availability for ${escapeHtml(a.fullName)}"
                data-action="availability" data-id="${a.id}" ${a.availability === 'BUSY' ? 'disabled title="Complete ongoing call first"' : ''}>
          <option value="AVAILABLE" ${a.availability === 'AVAILABLE' ? 'selected' : ''}>Available</option>
          <option value="BUSY" ${a.availability === 'BUSY' ? 'selected' : ''} disabled>Busy</option>
          <option value="OFFLINE" ${a.availability === 'OFFLINE' ? 'selected' : ''}>Offline</option>
        </select>
        <button type="button" class="btn btn-sm btn-outline-secondary me-1" data-action="view" data-id="${a.id}">Details</button>
        ${isAdmin ? `
          <button type="button" class="btn btn-sm btn-outline-secondary me-1" data-action="edit" data-id="${a.id}" aria-label="Edit ${escapeHtml(a.fullName)}">
            <i class="bi bi-pencil" aria-hidden="true"></i>
          </button>
          <button type="button" class="btn btn-sm btn-outline-danger" data-action="delete" data-id="${a.id}" data-name="${escapeHtml(a.fullName)}" aria-label="Delete ${escapeHtml(a.fullName)}">
            <i class="bi bi-trash" aria-hidden="true"></i>
          </button>
        ` : ''}
      </td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Code</th><th>Agent</th><th>Availability</th><th>Assigned Call</th><th>Completed</th><th>Avg Duration</th><th class="text-end">Actions</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;

  wrap.querySelectorAll('select[data-action="availability"]').forEach((sel) => {
    sel.addEventListener('change', () => handleAvailabilityChange(Number(sel.dataset.id), sel.value));
  });
  wrap.querySelectorAll('button[data-action]').forEach((btn) => {
    const id = Number(btn.dataset.id);
    if (btn.dataset.action === 'view') btn.addEventListener('click', () => openDetailModal(id));
    if (btn.dataset.action === 'edit') btn.addEventListener('click', () => openEditModal(id));
    if (btn.dataset.action === 'delete') btn.addEventListener('click', () => handleDelete(id, btn.dataset.name));
  });
}

async function handleAvailabilityChange(id, availability) {
  try {
    await api.patch(`/api/agents/${id}/availability`, { availability });
    showAlert(`Agent availability updated to ${availability}.`, 'success');
    await loadAgents();
  } catch (err) {
    showAlert(err.message, 'error');
    await loadAgents();
  }
}

function openFormModal(agent = null) {
  const form = document.getElementById('agent-form');
  clearFormErrors(form);
  form.reset();
  document.getElementById('agent-id').value = agent ? agent.id : '';
  document.getElementById('agentModalTitle').textContent = agent ? `Edit Agent #${agent.id}` : 'Register Agent';
  document.getElementById('agent-initial-status-group').classList.toggle('d-none', Boolean(agent));
  if (agent) {
    form.agentCode.value = agent.agentCode || '';
    form.fullName.value = agent.fullName || '';
    form.email.value = agent.email || '';
    form.phoneNumber.value = agent.phoneNumber || '';
  }
  agentModal.show();
}

async function openEditModal(id) {
  try {
    const agent = await api.get(`/api/agents/${id}`);
    openFormModal(agent);
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function handleSave(e) {
  e.preventDefault();
  const form = e.target;
  clearFormErrors(form);
  const saveBtn = document.getElementById('agent-save-btn');
  const id = form.id.value;

  const payload = {
    agentCode: form.agentCode.value.trim(),
    fullName: form.fullName.value.trim(),
    email: form.email.value.trim(),
    phoneNumber: form.phoneNumber.value.trim(),
    availability: id ? undefined : form.availability.value,
  };

  setButtonLoading(saveBtn, true);
  try {
    if (id) {
      await api.put(`/api/agents/${id}`, payload);
      showAlert('Agent updated successfully.', 'success');
    } else {
      await api.post('/api/agents', payload);
      showAlert('Agent registered successfully.', 'success');
    }
    agentModal.hide();
    await loadAgents();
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
  const ok = await confirmAction({
    title: 'Remove Agent',
    message: `Remove agent "${name}"? Agents with ongoing or historical calls cannot be removed.`,
    confirmLabel: 'Remove Agent',
  });
  if (!ok) return;

  try {
    await api.delete(`/api/agents/${id}`);
    showAlert(`Agent "${name}" removed.`, 'success');
    await loadAgents();
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function openDetailModal(id) {
  const body = document.getElementById('agent-detail-body');
  body.innerHTML = `<div class="p-3 text-center text-muted">Loading agent details...</div>`;
  detailModal.show();

  try {
    const [agent, callsPage] = await Promise.all([
      api.get(`/api/agents/${id}`),
      api.get(`/api/agents/${id}/calls?page=0&size=20`),
    ]);
    const calls = callsPage.content || [];
    const tableHtml = calls.length === 0
      ? `<p class="text-muted small mb-0">No calls assigned to this agent yet.</p>`
      : `<table class="cc-table">
          <thead><tr><th>ID</th><th>Caller</th><th>Subject</th><th>Status</th><th>Duration</th><th>Date</th></tr></thead>
          <tbody>${calls.map((c) => `
            <tr>
              <td class="tabular-nums">#${c.id}</td>
              <td>${escapeHtml(c.callerName)}</td>
              <td>${escapeHtml(c.subject)}</td>
              <td>${renderStatusBadge(c.status)}</td>
              <td class="tabular-nums">${formatDuration(c.durationSeconds)}</td>
              <td class="small text-muted">${formatDateTime(c.createdAt)}</td>
            </tr>
          `).join('')}</tbody>
        </table>`;

    body.innerHTML = `
      <div class="row g-2 mb-3 small">
        <div class="col-sm-6"><strong>Agent:</strong> ${escapeHtml(agent.fullName)} (${escapeHtml(agent.agentCode)})</div>
        <div class="col-sm-6"><strong>Status:</strong> ${renderStatusBadge(agent.availability)}</div>
        <div class="col-sm-6"><strong>Completed Calls:</strong> ${agent.completedCalls}</div>
        <div class="col-sm-6"><strong>Avg Duration:</strong> ${agent.averageDurationSeconds != null ? formatDuration(agent.averageDurationSeconds) : '—'}</div>
      </div>
      <h4 class="fs-6 fw-semibold mb-2">Assigned Calls</h4>
      <div class="cc-table-wrap border rounded">${tableHtml}</div>
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(err.message)}</div>`;
  }
}

bootstrap();
