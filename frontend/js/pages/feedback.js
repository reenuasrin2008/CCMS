import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { initLayout, showAlert } from '../layout.js';
import {
  applyFieldErrors, clearFormErrors, escapeHtml, formatDateTime,
  renderPagination, renderStars, setButtonLoading
} from '../utils.js';

let currentPage = 0;
let feedbackModal;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'feedback', pageTitle: 'Feedback', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'feedback', pageTitle: 'Feedback', user });
  feedbackModal = new bootstrap.Modal(document.getElementById('feedbackModal'));

  document.getElementById('submit-feedback-btn').addEventListener('click', openFeedbackModal);
  document.getElementById('fb-filter-form').addEventListener('submit', (e) => {
    e.preventDefault();
    currentPage = 0;
    loadAll();
  });
  document.getElementById('fb-rating-filter').addEventListener('change', () => {
    currentPage = 0;
    loadAll();
  });
  document.getElementById('feedback-form').addEventListener('submit', handleSubmit);

  await loadAll();
}

async function loadAll() {
  const search = document.getElementById('fb-search').value.trim();
  const rating = document.getElementById('fb-rating-filter').value;
  const params = new URLSearchParams({ page: currentPage, size: 10 });
  if (search) params.set('search', search);
  if (rating) params.set('rating', rating);

  try {
    const [summary, list] = await Promise.all([
      api.get('/api/feedback/summary'),
      api.get(`/api/feedback?${params}`),
    ]);
    document.getElementById('fb-avg').textContent = summary.totalCount > 0 ? `${summary.averageRating.toFixed(2)} / 5` : '—';
    document.getElementById('fb-total').textContent = summary.totalCount;
    document.getElementById('fb-5star').textContent = summary.ratingDistribution?.[5] ?? 0;

    renderTable(list.content || []);
    renderPagination(document.getElementById('feedback-pagination'), list, (p) => {
      currentPage = p;
      loadAll();
    });
  } catch (err) {
    showAlert(err.message, 'error', { retryFn: loadAll });
  }
}

function renderTable(items) {
  const wrap = document.getElementById('feedback-table-wrap');
  if (items.length === 0) {
    wrap.innerHTML = `<div class="empty-state"><div class="empty-state-title">No feedback entries found</div><p class="small mb-0">Submit feedback for a completed call to see satisfaction metrics here.</p></div>`;
    return;
  }

  const rows = items.map((f) => `
    <tr>
      <td class="tabular-nums">#${f.callId}</td>
      <td><div class="fw-medium">${escapeHtml(f.callerName)}</div><div class="small text-muted">${escapeHtml(f.callSubject)}</div></td>
      <td>${f.agentName ? escapeHtml(f.agentName) : '<span class="text-muted">—</span>'}</td>
      <td>${renderStars(f.rating)}</td>
      <td class="small">${f.comments ? escapeHtml(f.comments) : '<span class="text-muted">No comments</span>'}</td>
      <td class="small text-muted">${formatDateTime(f.createdAt)}</td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Call ID</th><th>Caller & Subject</th><th>Agent</th><th>Rating</th><th>Comments</th><th>Submitted</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

async function openFeedbackModal() {
  const form = document.getElementById('feedback-form');
  clearFormErrors(form);
  form.reset();

  const select = document.getElementById('fb-callId');
  select.innerHTML = `<option value="">Loading eligible calls...</option>`;
  feedbackModal.show();

  try {
    const calls = await api.get('/api/calls/eligible-for-feedback');
    if (!calls || calls.length === 0) {
      select.innerHTML = `<option value="">No completed calls awaiting feedback</option>`;
      return;
    }
    select.innerHTML = `<option value="">Select completed call...</option>` +
      calls.map((c) => `<option value="${c.id}">#${c.id} — ${escapeHtml(c.callerName)}: ${escapeHtml(c.subject)}</option>`).join('');
  } catch (err) {
    showAlert(err.message, 'error');
  }
}

async function handleSubmit(e) {
  e.preventDefault();
  const form = e.target;
  clearFormErrors(form);
  const btn = document.getElementById('fb-save-btn');

  const callId = Number(form.callId.value);
  const rating = Number(form.rating.value);
  const comments = form.comments.value.trim() || null;

  const errs = {};
  if (!callId) errs.callId = 'Please select a completed call.';
  if (!rating || rating < 1 || rating > 5) errs.rating = 'Please select a rating from 1 to 5.';
  if (Object.keys(errs).length > 0) {
    applyFieldErrors(form, errs);
    return;
  }

  setButtonLoading(btn, true, 'Submitting...');
  try {
    await api.post('/api/feedback', { callId, rating, comments });
    feedbackModal.hide();
    showAlert('Feedback submitted successfully.', 'success');
    await loadAll();
  } catch (err) {
    applyFieldErrors(form, err.fieldErrors);
    if (!err.fieldErrors || Object.keys(err.fieldErrors).length === 0) {
      showAlert(err.message, 'error');
    }
  } finally {
    setButtonLoading(btn, false);
  }
}

bootstrap();
