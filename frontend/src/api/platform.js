import { apiRequest } from './client'

export function fetchDashboard(token) {
  return apiRequest('/api/dashboard/overview', { token })
}

export function searchLibrary(token, query) {
  return apiRequest('/api/search/library', {
    method: 'POST',
    token,
    body: { query },
  })
}

export function fetchProjects(token) {
  return apiRequest('/api/projects', { token })
}

export function createProject(token, payload) {
  return apiRequest('/api/projects', { method: 'POST', token, body: payload })
}

export function inviteMember(token, projectId, payload) {
  return apiRequest(`/api/projects/${projectId}/members`, { method: 'POST', token, body: payload })
}

export function updateProject(token, projectId, payload) {
  return apiRequest(`/api/projects/${projectId}`, { method: 'PUT', token, body: payload })
}

export function deleteProject(token, projectId) {
  return apiRequest(`/api/projects/${projectId}`, { method: 'DELETE', token })
}

export function fetchPapers(token, projectId, keyword = '') {
  const query = keyword ? `?keyword=${encodeURIComponent(keyword)}` : ''
  return apiRequest(`/api/projects/${projectId}/papers${query}`, { token })
}

export function fetchPaper(token, projectId, paperId) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}`, { token })
}

export function uploadPaper(token, projectId, payload) {
  const form = new FormData()
  form.append('file', payload.file)
  if (payload.title) form.append('title', payload.title)
  if (payload.category) form.append('category', payload.category)
  if (payload.authorsText) form.append('authorsText', payload.authorsText)
  return apiRequest(`/api/projects/${projectId}/papers`, { method: 'POST', token, body: form })
}

export function updatePaper(token, projectId, paperId, payload) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}`, { method: 'PATCH', token, body: payload })
}

export function deletePaper(token, projectId, paperId) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}`, { method: 'DELETE', token })
}

export function downloadPaper(token, projectId, paperId) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}/file`, { token, responseType: 'blob' })
}

export function fetchPaperComments(token, projectId, paperId) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}/comments`, { token })
}

export function createPaperComment(token, projectId, paperId, payload) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}/comments`, { method: 'POST', token, body: payload })
}

export function runPaperAssistantTool(token, projectId, paperId, tool, payload = {}) {
  return apiRequest(`/api/projects/${projectId}/papers/${paperId}/assistant/${tool}`, { method: 'POST', token, body: payload })
}
