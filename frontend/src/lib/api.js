// Put this file at: Property/frontend/src/lib/api.js (or Property/src/lib/api.js)
const RAW_BASE =
  import.meta.env.VITE_API_BASE_URL ??
  import.meta.env.VITE_API_URL ??
  'http://localhost:8080';

const BASE = RAW_BASE.replace(/\/+$/, '');
const KEY = import.meta.env.VITE_API_KEY; // only if CRM_API_KEY is set on the backend

function buildHeaders(extraHeaders = {}, isFormData = false) {
  return {
    ...(isFormData ? {} : { 'Content-Type': 'application/json' }),
    ...(KEY ? { 'X-API-Key': KEY } : {}),
    ...extraHeaders,
  };
}

async function parseJsonSafe(res) {
  const text = await res.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return { message: text };
  }
}

async function request(path, options = {}) {
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  const isFormData = options.body instanceof FormData;

  const res = await fetch(`${BASE}${normalizedPath}`, {
    ...options,
    headers: buildHeaders(options.headers, isFormData),
  });

  if (res.status === 204) return null;

  const data = await parseJsonSafe(res);

  if (!res.ok) {
    const error = new Error(data?.message ?? `Request failed (${res.status})`);
    error.fieldErrors = data?.errors ?? {};
    error.status = res.status;
    throw error;
  }

  return data;
}

function withQuery(path, params = {}) {
  const search = new URLSearchParams();
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      search.set(key, String(value));
    }
  });
  const qs = search.toString();
  return qs ? `${path}?${qs}` : path;
}

export const api = {
  request,

  properties: {
    list: () => request('/api/properties'),
    create: (body) =>
      request('/api/properties', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) =>
      request(`/api/properties/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/properties/${id}`, { method: 'DELETE' }),
    uploadImage: async (file) => {
      const form = new FormData();
      form.append('file', file);
      const data = await request('/api/uploads', {
        method: 'POST',
        body: form,
      });
      return data?.url ?? null;
    },
  },

  conversations: {
    list: (filter = 'all', q = '') =>
      request(withQuery('/api/conversations', { filter, q })),
    markRead: (id) =>
      request(`/api/conversations/${id}/read`, { method: 'POST' }),
    setAi: (id, active) =>
      request(`/api/conversations/${id}/ai`, {
        method: 'PUT',
        body: JSON.stringify({ active }),
      }),
    send: (id, text) =>
      request(`/api/conversations/${id}/messages`, {
        method: 'POST',
        body: JSON.stringify({ text }),
      }),
    note: (id, text) =>
      request(`/api/conversations/${id}/notes`, {
        method: 'POST',
        body: JSON.stringify({ text }),
      }),
  },

  visits: {
    list: (from, to) => request(withQuery('/api/visits', { from, to })),
    create: (body) =>
      request('/api/visits', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) =>
      request(`/api/visits/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/visits/${id}`, { method: 'DELETE' }),
  },

  automation: {
    get: () => request('/api/automation/workflow'),
    saveDraft: (steps, settings) =>
      request('/api/automation/workflow', {
        method: 'PUT',
        body: JSON.stringify({ steps, settings }),
      }),
    publish: () =>
      request('/api/automation/workflow/publish', { method: 'POST' }),
  },

  dashboard: () => request('/api/dashboard'),
};