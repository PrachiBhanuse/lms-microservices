const API_BASE = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080';

export function getStoredToken() {
  return localStorage.getItem('lms_jwt');
}

export function setStoredSession(token, user) {
  localStorage.setItem('lms_jwt', token);
  localStorage.setItem('lms_user', JSON.stringify(user));
}

export function clearStoredSession() {
  localStorage.removeItem('lms_jwt');
  localStorage.removeItem('lms_user');
}

export function getStoredUser() {
  const raw = localStorage.getItem('lms_user');
  if (!raw) return null;
  try {
    return JSON.parse(raw);
  } catch {
    return null;
  }
}

async function request(path, options = {}) {
  const token = getStoredToken();
  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {})
  };
  if (token) {
    headers['Authorization'] = `Bearer ${token}`;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    ...options,
    headers
  });

  if (res.status === 204) return null;

  const text = await res.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = { message: text };
  }

  if (!res.ok) {
    const msg = data?.message || data?.error || `Request failed (${res.status})`;
    throw new Error(msg);
  }
  return data;
}

export const api = {
  // Auth (Login Portal)
  login: (email, password) =>
    request('/api/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password })
    }),
  me: () => request('/api/auth/me'),

  // Users (Admin Provisioning)
  searchUsers: ({ query = '', role = '', status = '' } = {}) => {
    const params = new URLSearchParams();
    if (query) params.set('query', query);
    if (role) params.set('role', role);
    if (status) params.set('status', status);
    params.set('size', '100');
    return request(`/api/users?${params.toString()}`);
  },
  getUser: (id) => request(`/api/users/${id}`),
  createUser: (payload) =>
    request('/api/users', { method: 'POST', body: JSON.stringify(payload) }),
  updateUser: (id, payload) =>
    request(`/api/users/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  deleteUser: (id) =>
    request(`/api/users/${id}`, { method: 'DELETE' }),
  suspendUser: (id, reason) =>
    request(`/api/users/${id}/suspend`, {
      method: 'PATCH',
      body: JSON.stringify({ reason })
    }),
  activateUser: (id) =>
    request(`/api/users/${id}/activate`, { method: 'PATCH' }),
  assignRole: (id, role) =>
    request(`/api/users/${id}/role`, {
      method: 'PUT',
      body: JSON.stringify({ role })
    }),

  // Roles
  getRoles: () => request('/api/roles'),

  // API Tokens (Admin Portal Only)
  listTokens: () => request('/api/tokens'),
  createToken: (payload) =>
    request('/api/tokens', { method: 'POST', body: JSON.stringify(payload) }),
  revokeToken: (id) =>
    request(`/api/tokens/${id}/revoke`, { method: 'PATCH' }),
  deleteToken: (id) =>
    request(`/api/tokens/${id}`, { method: 'DELETE' }),

  // Courses (Role-Based LMS Content)
  listCourses: (query = '') =>
    request(`/api/courses${query ? `?query=${encodeURIComponent(query)}` : ''}`),
  createCourse: (payload) =>
    request('/api/courses', { method: 'POST', body: JSON.stringify(payload) }),
  updateCourse: (id, payload) =>
    request(`/api/courses/${id}`, { method: 'PUT', body: JSON.stringify(payload) }),
  publishCourse: (id) =>
    request(`/api/courses/${id}/publish`, { method: 'PATCH' }),
  archiveCourse: (id) =>
    request(`/api/courses/${id}/archive`, { method: 'PATCH' }),
  deleteCourse: (id) =>
    request(`/api/courses/${id}`, { method: 'DELETE' }),
  enrollCourse: (id) =>
    request(`/api/courses/${id}/enroll`, { method: 'POST' }),
  getEnrollments: () => request('/api/courses/enrollments'),
  gradeEnrollment: (enrollmentId, payload) =>
    request(`/api/courses/enrollments/${enrollmentId}/grade`, {
      method: 'PATCH',
      body: JSON.stringify(payload)
    })
};
