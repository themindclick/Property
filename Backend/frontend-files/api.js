// Put this file at: Property/src/lib/api.js
const BASE = import.meta.env.VITE_API_URL ?? 'http://localhost:8080';
const KEY = import.meta.env.VITE_API_KEY; // only if CRM_API_KEY is set on the backend

async function request(path, options = {}) {
  const res = await fetch(`${BASE}${path}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(KEY ? { 'X-API-Key': KEY } : {}),
      ...options.headers,
    },
  });
  if (res.status === 204) return null;
  const data = await res.json().catch(() => null);
  if (!res.ok) {
    const error = new Error(data?.message ?? 'Request failed');
    error.fieldErrors = data?.errors ?? {};
    error.status = res.status;
    throw error;
  }
  return data;
}

export const api = {
  properties: {
    list: () => request('/api/properties'),
    create: (body) => request('/api/properties', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) => request(`/api/properties/${id}`, { method: 'PUT', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/properties/${id}`, { method: 'DELETE' }),
    uploadImage: async (file) => {
      const form = new FormData();
      form.append('file', file);
      const res = await fetch(`${BASE}/api/uploads`, {
        method: 'POST',
        body: form,
        headers: KEY ? { 'X-API-Key': KEY } : {},
      });
      const data = await res.json();
      if (!res.ok) throw new Error(data?.errors?.image ?? data?.message ?? 'Upload failed');
      return data.url;
    },
  },
  conversations: {
    list: (filter = 'all', q = '') => request(`/api/conversations?filter=${filter}&q=${encodeURIComponent(q)}`),
    markRead: (id) => request(`/api/conversations/${id}/read`, { method: 'POST' }),
    setAi: (id, active) => request(`/api/conversations/${id}/ai`, { method: 'PUT', body: JSON.stringify({ active }) }),
    send: (id, text) => request(`/api/conversations/${id}/messages`, { method: 'POST', body: JSON.stringify({ text }) }),
    note: (id, text) => request(`/api/conversations/${id}/notes`, { method: 'POST', body: JSON.stringify({ text }) }),
  },
  visits: {
    list: (from, to) => request(`/api/visits?from=${from}&to=${to}`),
    create: (body) => request('/api/visits', { method: 'POST', body: JSON.stringify(body) }),
    update: (id, body) => request(`/api/visits/${id}`, { method: 'PATCH', body: JSON.stringify(body) }),
    remove: (id) => request(`/api/visits/${id}`, { method: 'DELETE' }),
  },
  automation: {
    get: () => request('/api/automation/workflow'),
    saveDraft: (steps, settings) => request('/api/automation/workflow', { method: 'PUT', body: JSON.stringify({ steps, settings }) }),
    publish: () => request('/api/automation/workflow/publish', { method: 'POST' }),
  },
  dashboard: () => request('/api/dashboard'),
};
