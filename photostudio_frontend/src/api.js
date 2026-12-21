const API = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '')
let token = sessionStorage.getItem('token') || ''
export function setToken(value) {
  token = value
  if (value) sessionStorage.setItem('token', value)
  else sessionStorage.removeItem('token')
}
export function getToken() {
  return token
}
export async function request(path, { method = 'GET', body } = {}) {
  const headers = {}
  if (token) headers.Authorization = 'Bearer ' + token
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  let response
  try {
    response = await fetch(API + path, {
      method,
      headers,
      body: JSON.stringify(body),
    })
  } catch {
    throw Error(
      'Не удалось подключиться к серверу. Проверьте соединение и повторите попытку.',
    )
  }
  if (response.status === 204) return null
  const data = await response.json().catch(() => ({}))
  if (!response.ok) {
    if (response.status === 401 && token && path !== '/auth/login') {
      setToken('')
      window.dispatchEvent(new Event('session-expired'))
    }
    const detail = data.detail
    const text = Array.isArray(detail)
      ? 'Проверьте поле «' + detail[0].loc.at(-1) + '».'
      : detail
    throw Object.assign(Error(text || 'Ошибка запроса ' + response.status), {
      status: response.status,
    })
  }
  return data
}
