/**
 * Centralized Fetch API Client for Call Center Management System
 */
const API_BASE = window.CCMS_API_BASE || '';

export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}, isNetworkError = false) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
    this.fieldErrors = fieldErrors;
    this.isNetworkError = isNetworkError;
  }
}

export async function apiRequest(endpoint, options = {}) {
  const {
    method = 'GET',
    body = undefined,
    headers = {},
    redirectOn401 = true,
  } = options;

  const config = {
    method,
    credentials: 'include',
    headers: {
      Accept: 'application/json',
      ...headers,
    },
  };

  if (body !== undefined) {
    config.headers['Content-Type'] = 'application/json';
    config.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(`${API_BASE}${endpoint}`, config);
  } catch (err) {
    throw new ApiError(
      0,
      'Unable to connect to the server. Please verify that the backend service is running.',
      {},
      true
    );
  }

  if (response.status === 204) {
    return null;
  }

  let payload = null;
  const contentType = response.headers.get('content-type') || '';
  if (contentType.includes('application/json')) {
    try {
      payload = await response.json();
    } catch {
      payload = null;
    }
  }

  if (!response.ok) {
    if (response.status === 401 && redirectOn401 && !window.location.pathname.endsWith('/login.html')) {
      const next = encodeURIComponent(window.location.pathname + window.location.search);
      window.location.href = `/login.html?next=${next}`;
    }

    const message = payload?.message || defaultStatusMessage(response.status);
    const fieldErrors = payload?.fieldErrors || {};
    throw new ApiError(response.status, message, fieldErrors, false);
  }

  return payload;
}

function defaultStatusMessage(status) {
  switch (status) {
    case 400: return 'Please check the entered data and try again.';
    case 401: return 'Your session has expired. Please sign in again.';
    case 403: return 'You do not have permission to perform this action.';
    case 404: return 'The requested record was not found.';
    case 409: return 'This action conflicts with existing data.';
    default: return 'An unexpected server error occurred. Please try again.';
  }
}

export const api = {
  get: (url, opts) => apiRequest(url, { ...opts, method: 'GET' }),
  post: (url, body, opts) => apiRequest(url, { ...opts, method: 'POST', body }),
  put: (url, body, opts) => apiRequest(url, { ...opts, method: 'PUT', body }),
  patch: (url, body, opts) => apiRequest(url, { ...opts, method: 'PATCH', body }),
  delete: (url, opts) => apiRequest(url, { ...opts, method: 'DELETE' }),
};
