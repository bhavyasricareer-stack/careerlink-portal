const API_BASE = import.meta.env.VITE_API_BASE_URL ?? '';
const STORAGE_KEY = 'careerlink_auth';

export function getStoredAuth() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    return raw ? JSON.parse(raw) : null;
  } catch {
    return null;
  }
}

export function setStoredAuth(auth) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(auth));
}

export function clearStoredAuth() {
  localStorage.removeItem(STORAGE_KEY);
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

  const response = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers,
  });

  if (response.status === 204) {
    return null;
  }

  const text = await response.text();
  let data = null;
  if (text) {
    try {
      data = JSON.parse(text);
    } catch {
      data = { error: text };
    }
  }

  if (!response.ok) {
    const message = data?.error || `Request failed (${response.status})`;
    const err = new Error(message);
    err.status = response.status;
    throw err;
  }

  return data;
}

export const authApi = {
  login: (payload) => request('/api/auth/login', { method: 'POST', body: JSON.stringify(payload) }),
  register: (payload) => request('/api/auth/register', { method: 'POST', body: JSON.stringify(payload) }),
};

export const jobsApi = {
  list: (params = {}) => {
    const query = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v) query.set(k, v);
    });
    const qs = query.toString();
    return request(`/api/jobs${qs ? `?${qs}` : ''}`);
  },
  mine: () => request('/api/jobs/mine'),
  create: (payload) => request('/api/jobs', { method: 'POST', body: JSON.stringify(payload) }),
  update: (id, payload) => request(`/api/jobs/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  updateStatus: (id, status) =>
    request(`/api/jobs/${id}/status`, { method: 'PATCH', body: JSON.stringify({ status }) }),
  remove: (id) => request(`/api/jobs/${id}`, { method: 'DELETE' }),
};

export const profileApi = {
  getMe: () => request('/api/profiles/me'),
  saveMe: (payload) => request('/api/profiles/me', { method: 'PUT', body: JSON.stringify(payload) }),
};

export const applicationsApi = {
  apply: (payload) => request('/api/applications', { method: 'POST', body: JSON.stringify(payload) }),
  mine: () => request('/api/applications/mine'),
  recruiter: () => request('/api/applications/recruiter'),
  updateStatus: (id, payload) =>
    request(`/api/applications/${id}/status`, { method: 'PATCH', body: JSON.stringify(payload) }),
};

export const recommendationsApi = {
  getJobs: (includeFlagged = true) =>
    request(`/api/recommendations/jobs?includeFlagged=${includeFlagged}`),
  analyzeResume: (payload) =>
    request('/api/recommendations/analyze-resume', { method: 'POST', body: JSON.stringify(payload) }),
  explainJob: (jobId, payload = {}) =>
    request(`/api/recommendations/jobs/${jobId}/explain`, { method: 'POST', body: JSON.stringify(payload) }),
};

export const fraudApi = {
  analyzePosting: (payload) =>
    request('/api/fraud/analyze-posting', { method: 'POST', body: JSON.stringify(payload) }),
  getJobReport: (jobId) => request(`/api/fraud/jobs/${jobId}`),
  getAlerts: () => request('/api/fraud/alerts'),
  getRecruiterTrust: (email) => request(`/api/fraud/recruiters/${encodeURIComponent(email)}`),
  reportJob: (jobId, payload) =>
    request(`/api/fraud/jobs/${jobId}/report`, { method: 'POST', body: JSON.stringify(payload) }),
};
