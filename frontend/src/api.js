const RAW_API_URL = (import.meta.env.VITE_API_URL || "http://localhost:8080/api/v1").replace(/\/+$/, "");
const API_BASE = RAW_API_URL.endsWith("/api/v1") ? RAW_API_URL : `${RAW_API_URL}/api/v1`;

export function getWsUrl() {
  const baseOrigin = API_BASE.replace(/\/api\/v1\/?$/, "");
  return baseOrigin.replace(/^http/, "ws") + "/ws";
}

function authHeaders() {
  const token = localStorage.getItem("token");
  return {
    "Content-Type": "application/json",
    ...(token ? { Authorization: `Bearer ${token}` } : {}),
  };
}

async function handleResponse(res) {
  if (!res.ok) {
    const err = await res.json().catch(() => ({}));
    throw new Error(err.message || `Request failed (${res.status})`);
  }
  if (res.status === 204) return null;
  const text = await res.text();
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

export async function register(username, password) {
  const res = await fetch(`${API_BASE}/auth/register`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  return handleResponse(res);
}

export async function login(username, password) {
  const res = await fetch(`${API_BASE}/auth/login`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ username, password }),
  });
  return handleResponse(res);
}

export async function getMyProfile() {
  const res = await fetch(`${API_BASE}/users/me`, { headers: authHeaders() });
  return handleResponse(res);
}

export async function updateMyProfile(data) {
  const res = await fetch(`${API_BASE}/users/me`, {
    method: "PUT",
    headers: authHeaders(),
    body: JSON.stringify(data),
  });
  return handleResponse(res);
}

export async function listUsers() {
  const res = await fetch(`${API_BASE}/users`, { headers: authHeaders() });
  return handleResponse(res);
}

export async function getDashboardStats() {
  const res = await fetch(`${API_BASE}/dashboard`, { headers: authHeaders() });
  return handleResponse(res);
}

export async function getProjects() {
  const res = await fetch(`${API_BASE}/projects`, { headers: authHeaders() });
  return handleResponse(res);
}

export async function createProject(project) {
  const res = await fetch(`${API_BASE}/projects`, {
    method: "POST",
    headers: authHeaders(),
    body: JSON.stringify(project),
  });
  return handleResponse(res);
}

export async function addProjectMember(projectId, username) {
  const res = await fetch(
    `${API_BASE}/projects/${projectId}/members?username=${encodeURIComponent(username)}`,
    { method: "POST", headers: authHeaders() }
  );
  return handleResponse(res);
}

export async function deleteProject(projectId) {
  const res = await fetch(`${API_BASE}/projects/${projectId}`, {
    method: "DELETE",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function getProjectBoard(projectId) {
  const res = await fetch(`${API_BASE}/projects/${projectId}/board`, {
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function getTasks({ status, priority, completed } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  else if (priority) params.set("priority", priority);
  else if (completed !== undefined && completed !== "") params.set("completed", completed);
  const qs = params.toString();
  const res = await fetch(`${API_BASE}/tasks${qs ? `?${qs}` : ""}`, {
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function searchTasksPaginated(keyword, page = 0, size = 10) {
  const params = new URLSearchParams({ keyword, page, size, sort: "title,asc" });
  const res = await fetch(`${API_BASE}/tasks/search/paginated?${params.toString()}`, {
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function createTask(task) {
  const res = await fetch(`${API_BASE}/tasks`, {
    method: "POST",
    headers: authHeaders(),
    body: JSON.stringify(task),
  });
  return handleResponse(res);
}

export async function updateTaskStatus(id, status) {
  const res = await fetch(`${API_BASE}/tasks/${id}/status?status=${status}`, {
    method: "PATCH",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function toggleTask(id) {
  const res = await fetch(`${API_BASE}/tasks/${id}/complete`, {
    method: "PATCH",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function deleteTask(id) {
  const res = await fetch(`${API_BASE}/tasks/${id}`, {
    method: "DELETE",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function getComments(taskId) {
  const res = await fetch(`${API_BASE}/tasks/${taskId}/comments`, {
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function addComment(taskId, content) {
  const res = await fetch(`${API_BASE}/tasks/${taskId}/comments`, {
    method: "POST",
    headers: authHeaders(),
    body: JSON.stringify({ content }),
  });
  return handleResponse(res);
}

export async function getNotifications() {
  const res = await fetch(`${API_BASE}/notifications`, { headers: authHeaders() });
  return handleResponse(res);
}

export async function markNotificationRead(id) {
  const res = await fetch(`${API_BASE}/notifications/${id}/read`, {
    method: "PATCH",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function markAllNotificationsRead() {
  const res = await fetch(`${API_BASE}/notifications/read-all`, {
    method: "PATCH",
    headers: authHeaders(),
  });
  return handleResponse(res);
}

export async function exportTasksCsv() {
  const token = localStorage.getItem("token");
  const res = await fetch(`${API_BASE}/tasks/export/csv`, {
    headers: token ? { Authorization: `Bearer ${token}` } : {},
  });
  if (!res.ok) throw new Error(`Export failed (${res.status})`);
  return res.text();
}
