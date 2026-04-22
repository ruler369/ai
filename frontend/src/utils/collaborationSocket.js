export function buildCollaborationSocketUrl({ token, projectId, paperId, baseUrl }) {
  const base = resolveBaseUrl(baseUrl)
  const params = new URLSearchParams({
    token,
    projectId: String(projectId),
    paperId: String(paperId),
  })
  return `${base}/ws/collaboration?${params.toString()}`
}

export function parseCollaborationMessage(event) {
  return JSON.parse(event.data)
}

function resolveBaseUrl(baseUrl) {
  if (baseUrl) {
    return baseUrl
  }
  if (typeof window === 'undefined') {
    return 'ws://localhost:5173'
  }
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  return `${protocol}//${window.location.host}`
}
