export async function apiRequest(path, { method = 'GET', token, body, headers = {}, responseType = 'json' } = {}) {
  const requestHeaders = new Headers(headers)
  let requestBody = body

  if (token) {
    requestHeaders.set('Authorization', `Bearer ${token}`)
  }

  if (body && !(body instanceof FormData) && typeof body !== 'string') {
    requestHeaders.set('Content-Type', 'application/json')
    requestBody = JSON.stringify(body)
  }

  const response = await fetch(path, {
    method,
    headers: requestHeaders,
    body: requestBody,
  })

  if (!response.ok) {
    const errorText = await response.text()
    throw new Error(errorText || `Request failed (${response.status})`)
  }

  if (response.status === 204) {
    return null
  }

  if (responseType === 'blob') {
    return response.blob()
  }

  const contentLength = response.headers?.get?.('Content-Length')
  if (contentLength === '0') {
    return null
  }

  if (typeof response.text === 'function') {
    const text = await response.text()
    if (!text) {
      return null
    }
    return JSON.parse(text)
  }

  if (typeof response.json === 'function') {
    return response.json()
  }

  return null
}
