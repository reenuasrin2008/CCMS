import { api } from '../api.js';
import { getCachedUser, requireAuth } from '../auth.js';
import { initLayout, showAlert } from '../layout.js';
import { applyFieldErrors, clearFormErrors, escapeHtml, setButtonLoading } from '../utils.js';

async function bootstrap() {
  const cached = getCachedUser();
  if (cached) initLayout({ activePage: 'settings', pageTitle: 'Settings', user: cached });
  const user = await requireAuth();
  if (!user) return;
  if (!cached) initLayout({ activePage: 'settings', pageTitle: 'Settings', user });

  document.getElementById('settings-profile-dl').innerHTML = `
    <dt class="col-sm-4">Full Name</dt><dd class="col-sm-8">${escapeHtml(user.fullName)}</dd>
    <dt class="col-sm-4">Username</dt><dd class="col-sm-8">${escapeHtml(user.username)}</dd>
    <dt class="col-sm-4">Email</dt><dd class="col-sm-8">${escapeHtml(user.email)}</dd>
    <dt class="col-sm-4">Role</dt><dd class="col-sm-8"><span class="badge text-bg-light border">${escapeHtml(user.role)}</span></dd>
  `;

  document.getElementById('password-form').addEventListener('submit', handlePasswordChange);
}

async function handlePasswordChange(e) {
  e.preventDefault();
  const form = e.target;
  clearFormErrors(form);
  const btn = document.getElementById('password-save-btn');

  const currentPassword = form.currentPassword.value;
  const newPassword = form.newPassword.value;

  const errs = {};
  if (!currentPassword) errs.currentPassword = 'Current password is required.';
  if (newPassword.length < 8) errs.newPassword = 'New password must be at least 8 characters.';
  if (Object.keys(errs).length > 0) {
    applyFieldErrors(form, errs);
    return;
  }

  setButtonLoading(btn, true, 'Updating...');
  try {
    await api.post('/api/auth/change-password', { currentPassword, newPassword });
    form.reset();
    showAlert('Password updated successfully.', 'success');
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
