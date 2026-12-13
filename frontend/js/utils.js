/**
 * Shared formatting, escaping, validation, and accessibility helpers
 */
export function escapeHtml(str) {
  if (str === null || str === undefined) return '';
  return String(str)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

export function formatDateTime(iso) {
  if (!iso) return '—';
  const d = new Date(iso);
  if (Number.isNaN(d.getTime())) return '—';
  return d.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatDuration(seconds) {
  if (seconds === null || seconds === undefined) return '—';
  const total = Math.max(0, Math.round(Number(seconds)));
  const mins = Math.floor(total / 60);
  const secs = total % 60;
  if (mins === 0) return `${secs}s`;
  return `${mins}m ${String(secs).padStart(2, '0')}s`;
}

export function renderStatusBadge(status) {
  const map = {
    AVAILABLE: { cls: 'status-available', icon: 'bi-check-circle-fill', label: 'Available' },
    BUSY: { cls: 'status-busy', icon: 'bi-telephone-fill', label: 'Busy' },
    OFFLINE: { cls: 'status-offline', icon: 'bi-slash-circle', label: 'Offline' },
    WAITING: { cls: 'status-waiting', icon: 'bi-hourglass-split', label: 'Waiting' },
    ONGOING: { cls: 'status-ongoing', icon: 'bi-headset', label: 'Ongoing' },
    COMPLETED: { cls: 'status-completed', icon: 'bi-check2-circle', label: 'Completed' },
    CANCELLED: { cls: 'status-cancelled', icon: 'bi-x-circle', label: 'Cancelled' },
  };
  const cfg = map[status] || { cls: 'status-offline', icon: 'bi-circle', label: escapeHtml(status) };
  return `<span class="status-badge ${cfg.cls}"><i class="bi ${cfg.icon}" aria-hidden="true"></i><span>${cfg.label}</span></span>`;
}

export function renderStars(rating) {
  const val = Number(rating) || 0;
  let html = `<span class="text-warning" aria-label="${val} out of 5 stars">`;
  for (let i = 1; i <= 5; i++) {
    html += `<i class="bi ${i <= val ? 'bi-star-fill' : 'bi-star'}" aria-hidden="true"></i>`;
  }
  html += `</span> <span class="tabular-nums small text-muted">(${val}/5)</span>`;
  return html;
}

export function clearFormErrors(form) {
  form.querySelectorAll('.is-invalid').forEach((el) => el.classList.remove('is-invalid'));
  form.querySelectorAll('.invalid-feedback[data-dynamic="true"]').forEach((el) => el.remove());
}

export function applyFieldErrors(form, fieldErrors) {
  if (!fieldErrors) return;
  for (const [field, msg] of Object.entries(fieldErrors)) {
    const input = form.querySelector(`[name="${field}"]`);
    if (input) {
      input.classList.add('is-invalid');
      const fb = document.createElement('div');
      fb.className = 'invalid-feedback';
      fb.dataset.dynamic = 'true';
      fb.textContent = msg;
      input.insertAdjacentElement('afterend', fb);
    }
  }
}

export function setButtonLoading(btn, loading, loadingText = 'Saving...') {
  if (!btn) return;
  if (loading) {
    btn.dataset.originalHtml = btn.innerHTML;
    btn.disabled = true;
    btn.innerHTML = `<span class="spinner-border spinner-border-sm me-1" role="status" aria-hidden="true"></span>${escapeHtml(loadingText)}`;
  } else {
    btn.disabled = false;
    if (btn.dataset.originalHtml) {
      btn.innerHTML = btn.dataset.originalHtml;
    }
  }
}

export function renderPagination(container, pageData, onPageChange) {
  if (!container || !pageData) return;
  const { page, totalPages, totalElements, size } = pageData;
  if (totalElements === 0) {
    container.innerHTML = '';
    return;
  }
  const start = page * size + 1;
  const end = Math.min((page + 1) * size, totalElements);

  container.innerHTML = `
    <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 pt-3 border-top">
      <div class="small text-muted tabular-nums">
        Showing <strong>${start}</strong>–<strong>${end}</strong> of <strong>${totalElements}</strong>
      </div>
      <nav aria-label="Table pagination">
        <ul class="pagination pagination-sm mb-0">
          <li class="page-item ${page === 0 ? 'disabled' : ''}">
            <button class="page-link" type="button" data-page="${page - 1}" ${page === 0 ? 'disabled' : ''}>Previous</button>
          </li>
          <li class="page-item disabled">
            <span class="page-link tabular-nums">Page ${page + 1} of ${Math.max(1, totalPages)}</span>
          </li>
          <li class="page-item ${page + 1 >= totalPages ? 'disabled' : ''}">
            <button class="page-link" type="button" data-page="${page + 1}" ${page + 1 >= totalPages ? 'disabled' : ''}>Next</button>
          </li>
        </ul>
      </nav>
    </div>
  `;

  container.querySelectorAll('button[data-page]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const target = Number(btn.dataset.page);
      if (!Number.isNaN(target) && target >= 0) {
        onPageChange(target);
      }
    });
  });
}
