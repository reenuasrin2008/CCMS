import { api } from './api.js';

export async function requireAuth() {
  try {
    return await api.get('/api/auth/me');
  } catch (err) {
    if (err.status === 401) {
      const next = encodeURIComponent(window.location.pathname + window.location.search);
      window.location.href = `/login.html?next=${next}`;
      return null;
    }
    throw err;
  }
}

export async function logout() {
  try {
    await api.post('/api/auth/logout', {});
  } finally {
    window.location.href = '/login.html';
  }
}
