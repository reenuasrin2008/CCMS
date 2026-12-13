import { api } from './api.js';

const USER_CACHE_KEY = 'ccms_ui_user';

export function getCachedUser() {
  try {
    const raw = sessionStorage.getItem(USER_CACHE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export async function requireAuth() {
  try {
    const user = await api.get('/api/auth/me');
    try {
      sessionStorage.setItem(USER_CACHE_KEY, JSON.stringify(user));
    } catch {
      // ignore storage quota errors
    }
    return user;
  } catch (err) {
    if (err.status === 401) {
      sessionStorage.removeItem(USER_CACHE_KEY);
      const next = encodeURIComponent(window.location.pathname + window.location.search);
      window.location.href = `/login.html?next=${next}`;
      return null;
    }
    throw err;
  }
}

export async function logout() {
  try {
    sessionStorage.removeItem(USER_CACHE_KEY);
    await api.post('/api/auth/logout', {});
  } finally {
    window.location.href = '/login.html';
  }
}
