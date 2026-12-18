const rawApiUrl = (import.meta.env.VITE_API_URL || '').trim().replace(/\/+$/, '');
export const API_BASE = rawApiUrl
  ? (rawApiUrl.endsWith('/api') ? rawApiUrl : `${rawApiUrl}/api`)
  : '/api';

export function getStoredAuth() {
  try {
    const raw = localStorage.getItem('mediqueue_auth');
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function setStoredAuth(auth) {
  if (auth) {
    localStorage.setItem('mediqueue_auth', JSON.stringify(auth));
  } else {
    localStorage.removeItem('mediqueue_auth');
  }
}

async function request(path, options = {}) {
  const auth = getStoredAuth();
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
  };
  if (auth?.token) {
    headers.Authorization = `Bearer ${auth.token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, { ...options, headers });
  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const err = await res.json();
      if (err?.message) message = err.message;
    } catch {
      // ignore non-json error body
    }
    throw new Error(message);
  }
  if (res.status === 204) return null;
  return res.json();
}

export const api = {
  getClinicOverview: () => request('/public/clinic'),
  bookOnlineToken: (payload) =>
    request('/public/tokens', { method: 'POST', body: JSON.stringify(payload) }),
  trackToken: (tokenNumber, phone = '') => {
    const params = new URLSearchParams({ tokenNumber });
    if (phone) params.set('phone', phone);
    return request(`/public/tokens/track?${params.toString()}`);
  },
  trackByPhone: (phone) => request(`/public/tokens/phone/${encodeURIComponent(phone)}`),
  cancelPatientToken: (id, phone) =>
    request(`/public/tokens/${id}/cancel?phone=${encodeURIComponent(phone)}`, { method: 'POST' }),

  login: (username, password) =>
    request('/auth/login', { method: 'POST', body: JSON.stringify({ username, password }) }),

  getStaffTokens: ({ doctorId, status } = {}) => {
    const params = new URLSearchParams();
    if (doctorId) params.set('doctorId', doctorId);
    if (status) params.set('status', status);
    const qs = params.toString();
    return request(`/staff/tokens${qs ? `?${qs}` : ''}`);
  },
  registerWalkIn: (payload) =>
    request('/staff/tokens/walkin', { method: 'POST', body: JSON.stringify(payload) }),
  updateTokenStatus: (id, status) =>
    request(`/staff/tokens/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  callNextToken: (doctorId) =>
    request(`/staff/doctors/${doctorId}/call-next`, { method: 'POST' }),
  updateDoctorAvailability: (doctorId, payload) =>
    request(`/staff/doctors/${doctorId}/availability`, {
      method: 'PATCH',
      body: JSON.stringify(payload),
    }),
  getStaffStats: () => request('/staff/stats'),

  getDoctorQueue: (doctorId) => {
    const qs = doctorId ? `?doctorId=${doctorId}` : '';
    return request(`/doctor/queue${qs}`);
  },
  savePrescription: (payload) =>
    request('/doctor/prescriptions', { method: 'POST', body: JSON.stringify(payload) }),
  getPrescriptionByToken: (tokenId) => request(`/doctor/prescriptions/token/${tokenId}`),

  downloadPrescriptionPdf: async (urlPath, filename, useAuth = false) => {
    const auth = getStoredAuth();
    const headers = {};
    if (useAuth && auth?.token) {
      headers.Authorization = `Bearer ${auth.token}`;
    }
    const res = await fetch(`${API_BASE}${urlPath}`, { headers });
    if (!res.ok) {
      throw new Error('Could not download prescription PDF');
    }
    const blob = await res.blob();
    const blobUrl = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = blobUrl;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    URL.revokeObjectURL(blobUrl);
  },
};
