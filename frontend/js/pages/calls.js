import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { confirmAction, initLayout, showAlert } from '../layout.js';
import {
  escapeHtml, formatDateTime, formatDuration, renderPagination,
  renderStars, renderStatusBadge
} from '../utils.js';

let currentPage = 0;
let detailModal;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'calls', pageTitle: 'Call Logs', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'calls', pageTitle: 'Call Logs', user });
  detailModal = new bootstrap.Modal(document.getElementById('callDetailModal'));

  const params = new URLSearchParams(window.location.search);
  const initialSearch = params.get('search');
  if (initialSearch) {
    document.getElementById('calls-search').value = initialSearch;
  }

  document.getElementById('calls-filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    currentPage = 0;
    loadCalls();
  });
  document.getElementById('calls-status').addEventListener('change', () => {
    currentPage = 0;
    loadCalls();
  });

  await loadCalls();
}

async function loadCalls() {
  const wrap = document.getElementById('calls-table-wrap');
  wrap.innerHTML = `<div class="p-4 text-center text-muted">Loading call logs...</div>`;

  const search = document.getElementById('calls-search').value.trim();
  const status = document.getElementById('calls-status').value;

  try {
    const params = new URLSearchParams({ page: currentPage, size: 10 });
    if (search) params.set('search', search);
    if (status) params.set('status', status);

    const data = await api.get(`/api/calls?${params}`);
    renderTable(data.content || []);
    renderPagination(document.getElementById('calls-pagination'), data, (p) => {
      currentPage = p;
      loadCalls();
    });
  } catch (err) {
    wrap.innerHTML = '';
    showAlert(err.message, 'error', { retryFn: loadCalls });
  }
}

function renderTable(calls) {
  const wrap = document.getElementById('calls-table-wrap');
  if (calls.length === 0) {
    wrap.innerHTML = `<div class="empty-state"><div class="empty-state-title">No call logs found</div><p class="small mb-0">Adjust your filters or register a new incoming call.</p></div>`;
    return;
  }

  const rows = calls.map((c) => `
    <tr>
      <td class="tabular-nums text-muted">#${c.id}</td>
      <td><div class="fw-medium">${escapeHtml(c.callerName)}</div><div class="small text-muted tabular-nums">${escapeHtml(c.callerPhone)}</div></td>
      <td>${escapeHtml(c.subject)}</td>
      <td>${c.agentName ? `${escapeHtml(c.agentName)} <span class="small text-muted">(${escapeHtml(c.agentCode)})</span>` : '<span class="text-muted">—</span>'}</td>
      <td>${renderStatusBadge(c.status)}</td>
      <td class="tabular-nums">${formatDuration(c.durationSeconds)}</td>
      <td class="small text-muted">${formatDateTime(c.createdAt)}</td>
      <td class="text-end text-nowrap">
        <button type="button" class="btn btn-sm btn-outline-secondary me-1" data-action="view" data-id="${c.id}">Details</button>
        ${c.status === 'ONGOING' ? `
          <button type="button" class="btn btn-sm btn-success me-1" data-action="complete" data-id="${c.id}">Complete</button>
        ` : ''}
        ${c.status === 'WAITING' || c.status === 'ONGOING' ? `
          <button type="button" class="btn btn-sm btn-outline-danger" data-action="cancel" data-id="${c.id}">Cancel</button>
        ` : ''}
      </td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>ID</th><th>Caller</th><th>Subject</th><th>Agent</th><th>Status</th><th>Duration</th><th>Created</th><th class="text-end">Actions</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;

  wrap.querySelectorAll('button[data-action]').forEach((btn) => {
    const id = Number(btn.dataset.id);
    if (btn.dataset.action === 'view') btn.addEventListener('click', () => openDetail(id));
    if (btn.dataset.action === 'complete') btn.addEventListener('click', () => handleComplete(id));
    if (btn.dataset.action === 'cancel') btn.addEventListener('click', () => handleCancel(id));
  });
}

async function handleComplete(id) {
  const ok = await confirmAction({
    title: 'Complete Call',
    message: `Mark call #${id} as COMPLETED? The assigned agent will become AVAILABLE and pick up the next queued call if any.`,
    confirmLabel: 'Complete Call',
    variant: 'success',
  });
  if (!ok) return;

  try {
    const updated = await api.patch(`/api/calls/${id}/complete`, {});
    showAlert(`Call #${id} completed (duration: ${formatDuration(updated.durationSeconds)}).`, 'success');
    await loadCalls();
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function handleCancel(id) {
  const ok = await confirmAction({
    title: 'Cancel Call',
    message: `Cancel call #${id}?`,
    confirmLabel: 'Cancel Call',
  });
  if (!ok) return;

  try {
    await api.patch(`/api/calls/${id}/cancel`, {});
    showAlert(`Call #${id} cancelled.`, 'success');
    await loadCalls();
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function openDetail(id) {
  const body = document.getElementById('call-detail-body');
  body.innerHTML = `<div class="p-3 text-center text-muted">Loading call details...</div>`;
  detailModal.show();

  try {
    const c = await api.get(`/api/calls/${id}`);
    body.innerHTML = `
      <dl class="row small mb-0">
        <dt class="col-sm-4">Call ID</dt><dd class="col-sm-8 tabular-nums">#${c.id}</dd>
        <dt class="col-sm-4">Status</dt><dd class="col-sm-8">${renderStatusBadge(c.status)}</dd>
        <dt class="col-sm-4">Caller</dt><dd class="col-sm-8">${escapeHtml(c.callerName)} (${escapeHtml(c.callerPhone)})</dd>
        <dt class="col-sm-4">Agent</dt><dd class="col-sm-8">${c.agentName ? `${escapeHtml(c.agentName)} (${escapeHtml(c.agentCode)})` : 'Unassigned'}</dd>
        <dt class="col-sm-4">Subject</dt><dd class="col-sm-8">${escapeHtml(c.subject)}</dd>
        <dt class="col-sm-4">Queued At</dt><dd class="col-sm-8">${formatDateTime(c.queuedAt)}</dd>
        <dt class="col-sm-4">Started At</dt><dd class="col-sm-8">${formatDateTime(c.startedAt)}</dd>
        <dt class="col-sm-4">Ended At</dt><dd class="col-sm-8">${formatDateTime(c.endedAt)}</dd>
        <dt class="col-sm-4">Duration</dt><dd class="col-sm-8 tabular-nums">${formatDuration(c.durationSeconds)}</dd>
        <dt class="col-sm-4">Notes</dt><dd class="col-sm-8">${c.notes ? escapeHtml(c.notes) : '—'}</dd>
        <dt class="col-sm-4">Feedback</dt><dd class="col-sm-8">${c.hasFeedback ? renderStars(c.feedbackRating) : '<span class="text-muted">Not submitted</span>'}</dd>
      </dl>
    `;
  } catch (err) {
    body.innerHTML = `<div class="alert alert-danger mb-0">${escapeHtml(err.message)}</div>`;
  }
}

bootstrap();
