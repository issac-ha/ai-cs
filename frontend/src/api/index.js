import { request } from './client'

export const authApi = {
  login: (body) => request('/api/auth/login', { method: 'POST', body }),
  register: (body) => request('/api/auth/register', { method: 'POST', body }),
  logout: () => request('/api/auth/logout', { method: 'POST' })
}

export const knowledgeApi = {
  list: () => request('/api/knowledge-bases', { auth: true }),
  create: (body) => request('/api/knowledge-bases', { method: 'POST', body, auth: true }),
  update: (id, body) => request(`/api/knowledge-bases/${id}`, { method: 'PUT', body, auth: true }),
  remove: (id) => request(`/api/knowledge-bases/${id}`, { method: 'DELETE', auth: true }),
  documents: (id) => request(`/api/knowledge-bases/${id}/documents`, { auth: true }),
  upload: (id, file) => {
    const form = new FormData()
    form.append('file', file)
    return request(`/api/knowledge-bases/${id}/documents`, { method: 'POST', form, auth: true })
  },
  search: (id, query, limit = 5) =>
    request(`/api/knowledge-bases/${id}/search?query=${encodeURIComponent(query)}&limit=${limit}`, {
      auth: true
    })
}

export const chatApi = {
  createSession: (body) => request('/api/public/chat/sessions', { method: 'POST', body }),
  send: (key, content) =>
    request(`/api/public/chat/sessions/${key}/messages`, { method: 'POST', body: { content } }),
  history: (key) => request(`/api/public/chat/sessions/${key}/messages`),
  online: (key) => request(`/api/public/chat/sessions/${key}/online`)
}

export const agentApi = {
  sessions: (status) => request(`/api/agent/sessions?status=${status}`, { auth: true }),
  claim: (id) => request(`/api/agent/sessions/${id}/claim`, { method: 'POST', auth: true }),
  messages: (id) => request(`/api/agent/sessions/${id}/messages`, { auth: true }),
  reply: (id, content) =>
    request(`/api/agent/sessions/${id}/messages`, { method: 'POST', body: { content }, auth: true })
}

export const ticketApi = {
  list: (status) =>
    request(`/api/agent/tickets${status ? `?status=${status}` : ''}`, { auth: true }),
  create: (body) => request('/api/agent/tickets', { method: 'POST', body, auth: true }),
  changeStatus: (id, status) =>
    request(`/api/agent/tickets/${id}/status`, { method: 'POST', body: { status }, auth: true }),
  bySession: (key) => request(`/api/public/tickets/session/${key}`),
  evaluate: (ticketNo, body) =>
    request(`/api/public/tickets/${ticketNo}/evaluation`, { method: 'POST', body })
}

export const adminApi = {
  overview: () => request('/api/admin/stats/overview', { auth: true }),
  agents: () => request('/api/admin/agents', { auth: true }),
  createAgent: (body) => request('/api/admin/agents', { method: 'POST', body, auth: true }),
  setAgentStatus: (id, status) =>
    request(`/api/admin/agents/${id}/status`, { method: 'POST', body: { status }, auth: true })
}
