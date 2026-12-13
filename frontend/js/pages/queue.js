import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { confirmAction, initLayout, showAlert } from '../layout.js';
import {
  applyFieldErrors, clearFormErrors, escapeHtml, formatDateTime,
  formatDuration, renderStatusBadge, setButtonLoading
} from '../utils.js';

let enqueueModal;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'queue', pageTitle: 'Call Queue', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'queue', pageTitle: 'Call Queue', user });
  enqueueModal = new bootstrap.Modal(document.getElementById('enqueueModal'));

  document.getElementById('enqueue-call-btn').addEventListener('click', openEnqueueModal);
  document.getElementById('assign-next-btn').addEventListener('click', handleAssignNext);
  document.getElementById('refresh-queue-btn').addEventListener('click', loadQueue);
  document.getElementById('enqueue-form').addEventListener('submit', handleEnqueueSubmit);

  await loadQueue();
}

async function loadQueue() {
  const wrap = document.getElementById('queue-table-wrap');
  const noticeBox = document.getElementById('queue-notice-box');

  try {
    const q = await api.get('/api/queue');
    document.getElementById('q-size').textContent = q.size;
    document.getElementById('q-next').textContent = q.nextCallId ? `#${q.nextCallId}` : 'None';
    document.getElementById('q-agents').textContent = q.availableAgentsCount;

    if (!q.empty && q.availableAgentsCount === 0) {
      noticeBox.innerHTML = `
        <div class="alert alert-warning py-2 px-3 small mb-0" role="status">
          <i class="bi bi-exclamation-circle-fill me-1" aria-hidden="true"></i>
          No agents are currently available. Waiting calls will remain in the FIFO queue until an agent becomes available.
        </div>
      `;
    } else {
      noticeBox.innerHTML = '';
    }

    renderQueuePipeline(q.items || []);
    renderQueueTable(q.items || []);
  } catch (err) {
    wrap.innerHTML = '';
    showAlert(err.message, 'error', { retryFn: loadQueue });
  }
}

function renderQueuePipeline(items) {
  const container = document.getElementById('queue-fifo-pipeline');
  if (!container) return;
  if (items.length === 0) {
    container.innerHTML = `<div class="text-muted small py-2">Queue is empty — no calls are currently waiting.</div>`;
    return;
  }
  container.innerHTML = items.map((item, idx) => `
    ${idx > 0 ? `
      <svg class="fifo-arrow-svg" width="28" height="16" viewBox="0 0 28 16" aria-hidden="true">
        <path d="M0 8H22" stroke="#0F766E" stroke-width="2" class="svg-flow-line"/>
        <polygon points="20,4 27,8 20,12" fill="#0F766E"/>
      </svg>` : ''}
    <div class="fifo-node ${idx === 0 ? 'is-head' : ''}">
      <div class="d-flex justify-content-between align-items-center mb-1">
        <span class="badge ${idx === 0 ? 'text-bg-success' : 'text-bg-light border'} tabular-nums">
          ${idx === 0 ? 'HEAD #1' : `#${item.position}`}
        </span>
        <span class="small text-muted tabular-nums">${formatDuration(item.waitingSeconds)}</span>
      </div>
      <div class="fw-semibold small text-truncate">${escapeHtml(item.callerName)}</div>
      <div class="small text-muted text-truncate">${escapeHtml(item.subject)}</div>
    </div>
  `).join('');
}

function renderQueueTable(items) {
  const wrap = document.getElementById('queue-table-wrap');
  if (items.length === 0) {
    wrap.innerHTML = `
      <div class="empty-state">
        <div class="empty-state-icon"><i class="bi bi-check2-circle" aria-hidden="true"></i></div>
        <div class="empty-state-title">No calls are currently waiting.</div>
        <p class="small mb-0">New incoming calls will be queued here in strict FIFO order.</p>
      </div>
    `;
    return;
  }

  const rows = items.map((item) => `
    <tr>
      <td class="tabular-nums fw-semibold">#${item.position}</td>
      <td class="tabular-nums">#${item.callId}</td>
      <td><div class="fw-medium">${escapeHtml(item.callerName)}</div><div class="small text-muted tabular-nums">${escapeHtml(item.callerPhone)}</div></td>
      <td>${escapeHtml(item.subject)}</td>
      <td>${renderStatusBadge(item.status)}</td>
      <td class="small text-muted">${formatDateTime(item.queuedAt)}</td>
      <td class="tabular-nums">${formatDuration(item.waitingSeconds)}</td>
      <td class="text-end">
        <button type="button" class="btn btn-sm btn-outline-danger" data-action="cancel" data-id="${item.callId}">Cancel</button>
      </td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Position</th><th>Call ID</th><th>Caller</th><th>Subject</th><th>Status</th><th>Queued At</th><th>Wait Time</th><th class="text-end">Actions</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;

  wrap.querySelectorAll('button[data-action="cancel"]').forEach((btn) => {
    btn.addEventListener('click', () => handleCancelCall(Number(btn.dataset.id)));
  });
}

async function openEnqueueModal() {
  const form = document.getElementById('enqueue-form');
  clearFormErrors(form);
  form.reset();
  form.autoAssign.checked = true;

  const select = document.getElementById('enqueue-callerId');
  select.innerHTML = `<option value="">Loading callers...</option>`;
  enqueueModal.show();

  try {
    const data = await api.get('/api/callers?page=0&size=100&sortBy=fullName&sortDir=asc');
    const callers = data.content || [];
    if (callers.length === 0) {
      select.innerHTML = `<option value="">No callers available — add a caller first</option>`;
      return;
    }
    select.innerHTML = `<option value="">Select a caller...</option>` +
      callers.map((c) => `<option value="${c.id}">${escapeHtml(c.fullName)} (${escapeHtml(c.phoneNumber)})</option>`).join('');
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function handleEnqueueSubmit(e) {
  e.preventDefault();
  const form = e.target;
  clearFormErrors(form);
  const btn = document.getElementById('enqueue-submit-btn');

  const callerId = Number(form.callerId.value);
  const subject = form.subject.value.trim();
  const notes = form.notes.value.trim() || null;
  const autoAssign = form.autoAssign.checked;

  const errors = {};
  if (!callerId) errors.callerId = 'Please select a caller.';
  if (subject.length < 3) errors.subject = 'Subject must be at least 3 characters.';
  if (Object.keys(errors).length > 0) {
    applyFieldErrors(form, errors);
    return;
  }

  setButtonLoading(btn, true, 'Adding...');
  try {
    const created = await api.post('/api/queue/enqueue', { callerId, subject, notes, autoAssign });
    enqueueModal.hide();
    if (created.status === 'ONGOING') {
      showAlert(`Call #${created.id} registered and immediately assigned to ${created.agentName}.`, 'success');
    } else {
      showAlert(`Call #${created.id} added to the FIFO queue.`, 'success');
    }
    await loadQueue();
  } catch (err) {
    applyFieldErrors(form, err.fieldErrors);
    if (!err.fieldErrors || Object.keys(err.fieldErrors).length === 0) {
      showAlert(err.message, 'error');
    }
  } finally {
    setButtonLoading(btn, false);
  }
}

async function handleAssignNext() {
  const btn = document.getElementById('assign-next-btn');
  setButtonLoading(btn, true, 'Assigning...');
  try {
    const assigned = await api.post('/api/queue/assign-next', {});
    showAlert(`Call #${assigned.id} (${assigned.callerName}) assigned to ${assigned.agentName}.`, 'success');
    await loadQueue();
  } catch (err) {
    showAlert(err.message, err.status === 409 ? 'warning' : 'error');
  } finally {
    setButtonLoading(btn, false);
  }
}

async function handleCancelCall(callId) {
  const ok = await confirmAction({
    title: 'Cancel Waiting Call',
    message: `Cancel queued call #${callId} and remove it from the FIFO queue?`,
    confirmLabel: 'Cancel Call',
  });
  if (!ok) return;

  try {
    await api.patch(`/api/calls/${callId}/cancel`, { notes: 'Cancelled from queue.' });
    showAlert(`Call #${callId} cancelled.`, 'success');
    await loadQueue();
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

bootstrap();
