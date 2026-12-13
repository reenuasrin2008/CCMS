import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { initLayout, showAlert } from '../layout.js';
import { escapeHtml, formatDateTime, formatDuration, renderStatusBadge } from '../utils.js';

let volumeChart = null;
let satisfactionChart = null;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) {
    initLayout({ activePage: 'dashboard', pageTitle: 'Dashboard', user: cached });
  }
  const user = await requireAuth();
  if (!user) return;
  if (!cached) {
    initLayout({ activePage: 'dashboard', pageTitle: 'Dashboard', user });
  }

  document.getElementById('refresh-dashboard-btn').addEventListener('click', loadDashboard);
  await loadDashboard();
}

async function loadDashboard() {
  try {
    const [summary, volume, satisfaction, queue, agents, calls] = await Promise.all([
      api.get('/api/dashboard/summary'),
      api.get('/api/dashboard/call-volume?days=7'),
      api.get('/api/dashboard/satisfaction'),
      api.get('/api/queue'),
      api.get('/api/agents?page=0&size=6'),
      api.get('/api/calls?page=0&size=6'),
    ]);

    renderKpis(summary);
    renderFifoPipeline(queue);
    renderVolumeChart(volume);
    renderSatisfactionChart(satisfaction);
    renderQueuePreview(queue);
    renderAgentsPreview(agents.content || []);
    renderRecentCalls(calls.content || []);
  } catch (err) {
    showAlert(err.message, 'error', { retryFn: loadDashboard });
  }
}

function renderKpis(s) {
  document.getElementById('kpi-callers').textContent = s.totalCallers;
  document.getElementById('kpi-agents').textContent = s.totalAgents;
  document.getElementById('kpi-available').textContent = s.availableAgents;
  document.getElementById('kpi-active').textContent = s.activeCalls;
  document.getElementById('kpi-waiting').textContent = s.waitingCalls;
  document.getElementById('kpi-completed').textContent = s.completedCalls;
  document.getElementById('kpi-duration').textContent = formatDuration(s.averageCallDurationSeconds);
  document.getElementById('kpi-csat').textContent = s.totalFeedbackCount > 0 ? `${s.averageSatisfactionRating.toFixed(1)} / 5` : 'No ratings';

  const total = Math.max(1, s.totalAgents);
  document.getElementById('cap-available').style.width = `${(s.availableAgents / total) * 100}%`;
  document.getElementById('cap-busy').style.width = `${(s.busyAgents / total) * 100}%`;
  document.getElementById('cap-offline').style.width = `${(s.offlineAgents / total) * 100}%`;
  document.getElementById('cap-legend').innerHTML = `
    <span class="text-success fw-medium">Available: ${s.availableAgents}</span>
    <span class="text-warning fw-medium">Busy: ${s.busyAgents}</span>
    <span class="text-muted fw-medium">Offline: ${s.offlineAgents}</span>
  `;
}

function renderFifoPipeline(queue) {
  const container = document.getElementById('dashboard-fifo-pipeline');
  if (!container) return;
  if (!queue.items || queue.items.length === 0) {
    container.innerHTML = `<div class="text-muted small py-2">Queue is empty — no calls are currently waiting for an agent.</div>`;
    return;
  }

  container.innerHTML = queue.items.slice(0, 6).map((item, idx) => `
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

function renderVolumeChart(points) {
  const ctx = document.getElementById('callVolumeChart');
  if (!ctx) return;
  if (volumeChart) volumeChart.destroy();

  volumeChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels: points.map((p) => p.label),
      datasets: [
        { label: 'Completed', data: points.map((p) => p.completedCalls), backgroundColor: '#0F766E', borderRadius: 4 },
        { label: 'Cancelled', data: points.map((p) => p.cancelledCalls), backgroundColor: '#CBD5E1', borderRadius: 4 },
      ],
    },
    options: {
      animation: false,
      responsive: true,
      plugins: { legend: { position: 'bottom' } },
      scales: {
        x: { stacked: true, grid: { display: false } },
        y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } },
      },
    },
  });
}

function renderSatisfactionChart(sat) {
  const ctx = document.getElementById('satisfactionChart');
  if (!ctx) return;
  if (satisfactionChart) satisfactionChart.destroy();

  const dist = sat.ratingDistribution || {};
  satisfactionChart = new Chart(ctx, {
    type: 'doughnut',
    data: {
      labels: ['5 Stars', '4 Stars', '3 Stars', '2 Stars', '1 Star'],
      datasets: [{
        data: [dist[5] || 0, dist[4] || 0, dist[3] || 0, dist[2] || 0, dist[1] || 0],
        backgroundColor: ['#047857', '#0F766E', '#D97706', '#EA580C', '#B91C1C'],
      }],
    },
    options: {
      animation: false,
      responsive: true,
      plugins: { legend: { position: 'bottom' } },
    },
  });
}

function renderQueuePreview(queue) {
  const container = document.getElementById('dashboard-queue-body');
  if (!queue.items || queue.items.length === 0) {
    container.innerHTML = `<div class="empty-state py-4"><div class="empty-state-title">No calls are currently waiting.</div><p class="small mb-0">Incoming calls will appear here in FIFO order.</p></div>`;
    return;
  }
  const rows = queue.items.slice(0, 5).map((item) => `
    <tr>
      <td class="tabular-nums fw-semibold">#${item.position}</td>
      <td>${escapeHtml(item.callerName)}</td>
      <td>${escapeHtml(item.subject)}</td>
      <td class="tabular-nums">${formatDuration(item.waitingSeconds)}</td>
    </tr>
  `).join('');
  container.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Pos</th><th>Caller</th><th>Subject</th><th>Wait</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

function renderAgentsPreview(agents) {
  const container = document.getElementById('dashboard-agents-body');
  if (agents.length === 0) {
    container.innerHTML = `<div class="empty-state py-4"><div class="empty-state-title">No agents registered</div></div>`;
    return;
  }
  const rows = agents.map((a) => `
    <tr>
      <td><div class="fw-medium">${escapeHtml(a.fullName)}</div><div class="small text-muted">${escapeHtml(a.agentCode)}</div></td>
      <td>${renderStatusBadge(a.availability)}</td>
      <td class="small">${a.activeCallerName ? escapeHtml(a.activeCallerName) : '<span class="text-muted">Idle</span>'}</td>
    </tr>
  `).join('');
  container.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Agent</th><th>Status</th><th>Current Call</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

function renderRecentCalls(calls) {
  const container = document.getElementById('dashboard-recent-calls');
  if (calls.length === 0) {
    container.innerHTML = `<div class="empty-state py-4"><div class="empty-state-title">No call activity yet</div></div>`;
    return;
  }
  const rows = calls.map((c) => `
    <tr>
      <td class="tabular-nums">#${c.id}</td>
      <td><div class="fw-medium">${escapeHtml(c.callerName)}</div><div class="small text-muted">${escapeHtml(c.callerPhone)}</div></td>
      <td>${escapeHtml(c.subject)}</td>
      <td>${c.agentName ? escapeHtml(c.agentName) : '<span class="text-muted">Unassigned</span>'}</td>
      <td>${renderStatusBadge(c.status)}</td>
      <td class="tabular-nums">${formatDuration(c.durationSeconds)}</td>
      <td class="small text-muted">${formatDateTime(c.createdAt)}</td>
    </tr>
  `).join('');
  container.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>ID</th><th>Caller</th><th>Subject</th><th>Agent</th><th>Status</th><th>Duration</th><th>Created</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

bootstrap();
