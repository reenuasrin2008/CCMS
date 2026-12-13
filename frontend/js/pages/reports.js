import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { initLayout, showAlert } from '../layout.js';
import { escapeHtml, formatDuration, renderStatusBadge } from '../utils.js';

let volChart = null;
let agentChart = null;

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'reports', pageTitle: 'Reports', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'reports', pageTitle: 'Reports', user });

  const today = new Date();
  const twoWeeksAgo = new Date(today);
  twoWeeksAgo.setDate(today.getDate() - 13);
  document.getElementById('report-to').value = today.toISOString().slice(0, 10);
  document.getElementById('report-from').value = twoWeeksAgo.toISOString().slice(0, 10);

  document.getElementById('report-period').addEventListener('change', toggleDateInputs);
  document.getElementById('apply-report-btn').addEventListener('click', loadReports);

  toggleDateInputs();
  await loadReports();
}

function toggleDateInputs() {
  const isDaily = document.getElementById('report-period').value === 'daily';
  document.getElementById('report-from').disabled = !isDaily;
  document.getElementById('report-to').disabled = !isDaily;
}

async function loadReports() {
  const period = document.getElementById('report-period').value;
  const from = document.getElementById('report-from').value;
  const to = document.getElementById('report-to').value;

  let endpoint = '/api/reports/weekly?weeks=8';
  if (period === 'daily') {
    endpoint = `/api/reports/daily?from=${encodeURIComponent(from)}&to=${encodeURIComponent(to)}`;
  } else if (period === 'monthly') {
    endpoint = '/api/reports/monthly?months=6';
  }

  try {
    const [series, agents] = await Promise.all([
      api.get(endpoint),
      api.get('/api/dashboard/agent-performance'),
    ]);
    renderVolumeChart(series, period);
    renderAgentChart(agents);
    renderAgentTable(agents);
  } catch (err) {
    showAlert(err.message, 'error', { retryFn: loadReports });
  }
}

function renderVolumeChart(points, period) {
  document.getElementById('volume-chart-title').textContent = `Call Volume (${period.charAt(0).toUpperCase() + period.slice(1)})`;
  const ctx = document.getElementById('reportVolumeChart');
  if (volChart) volChart.destroy();

  volChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels: points.map((p) => p.label),
      datasets: [
        { label: 'Total Calls', data: points.map((p) => p.totalCalls), backgroundColor: '#111827', borderRadius: 4 },
        { label: 'Completed', data: points.map((p) => p.completedCalls), backgroundColor: '#0F766E', borderRadius: 4 },
        { label: 'Cancelled', data: points.map((p) => p.cancelledCalls), backgroundColor: '#B91C1C', borderRadius: 4 },
      ],
    },
    options: {
      animation: false,
      responsive: true,
      plugins: { legend: { position: 'bottom' } },
      scales: { y: { beginAtZero: true, ticks: { precision: 0 } } },
    },
  });
}

function renderAgentChart(agents) {
  const ctx = document.getElementById('reportAgentChart');
  if (agentChart) agentChart.destroy();

  agentChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels: agents.map((a) => a.fullName),
      datasets: [{
        label: 'Completed Calls',
        data: agents.map((a) => a.completedCalls),
        backgroundColor: '#0F766E',
        borderRadius: 4,
      }],
    },
    options: {
      animation: false,
      indexAxis: 'y',
      responsive: true,
      plugins: { legend: { display: false } },
      scales: { x: { beginAtZero: true, ticks: { precision: 0 } } },
    },
  });
}

function renderAgentTable(agents) {
  const wrap = document.getElementById('report-agent-table');
  if (agents.length === 0) {
    wrap.innerHTML = `<div class="empty-state"><div class="empty-state-title">No agent performance data yet</div></div>`;
    return;
  }

  const rows = agents.map((a) => `
    <tr>
      <td class="tabular-nums fw-medium">${escapeHtml(a.agentCode)}</td>
      <td class="fw-medium">${escapeHtml(a.fullName)}</td>
      <td>${renderStatusBadge(a.availability)}</td>
      <td class="tabular-nums">${a.completedCalls}</td>
      <td class="tabular-nums">${formatDuration(a.averageDurationSeconds)}</td>
      <td class="tabular-nums">${a.averageRating > 0 ? `${a.averageRating.toFixed(2)} / 5` : '—'}</td>
    </tr>
  `).join('');

  wrap.innerHTML = `
    <table class="cc-table">
      <thead><tr><th>Code</th><th>Agent</th><th>Status</th><th>Completed Calls</th><th>Avg Duration</th><th>Avg Rating</th></tr></thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

bootstrap();
