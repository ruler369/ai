import { apiRequest } from './client'

export function register(payload) {
  return apiRequest('/api/auth/register', { method: 'POST', body: payload })
}

export function login(payload) {
  return apiRequest('/api/auth/login', { method: 'POST', body: payload })
}

export function fetchMe(token) {
  return apiRequest('/api/users/me', { token })
}

export function uploadAvatar(token, file) {
  const form = new FormData()
  form.append('file', file)
  return apiRequest('/api/users/me/avatar', { method: 'POST', token, body: form })
}