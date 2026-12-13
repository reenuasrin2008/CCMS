import { api } from '../api.js';
import { applyFieldErrors, clearFormErrors, escapeHtml, setButtonLoading } from '../utils.js';

const form = document.getElementById('login-form');
const alertBox = document.getElementById('login-alert');
const submitBtn = document.getElementById('login-submit-btn');

// If already authenticated, redirect to dashboard
(async () => {
  try {
    await api.get('/api/auth/me', { redirectOn401: false });
    window.location.href = '/index.html';
  } catch {
    // Stay on login page
  }
})();

form.addEventListener('submit', async (e) => {
  e.preventDefault();
  clearFormErrors(form);
  alertBox.innerHTML = '';

  const username = form.username.value.trim();
  const password = form.password.value;

  const clientErrors = {};
  if (!username) clientErrors.username = 'Username is required.';
  if (!password) clientErrors.password = 'Password is required.';
  if (Object.keys(clientErrors).length > 0) {
    applyFieldErrors(form, clientErrors);
    return;
  }

  setButtonLoading(submitBtn, true, 'Signing in...');
  try {
    await api.post('/api/auth/login', { username, password }, { redirectOn401: false });
    const params = new URLSearchParams(window.location.search);
    const next = params.get('next');
    window.location.href = next && next.startsWith('/') ? next : '/index.html';
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      applyFieldErrors(form, err.fieldErrors);
    }
    alertBox.innerHTML = `
      <div class="alert alert-danger py-2 px-3 small" role="alert">
        <i class="bi bi-exclamation-triangle-fill me-1" aria-hidden="true"></i>
        ${escapeHtml(err.message)}
      </div>
    `;
  } finally {
    setButtonLoading(submitBtn, false);
  }
});
