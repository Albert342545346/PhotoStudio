import { ref } from 'vue'
import { request, getToken, setToken } from './api'
export const user = ref(null)
export const sessionReady = (async () => {
  if (getToken()) {
    try {
      user.value = await request('/auth/me')
    } catch (e) {
      if (e.status === 401) setToken('')
    }
  }
})()
export async function signIn(body) {
  const response = await request('/auth/login', { method: 'POST', body })
  setToken(response.access_token)
  user.value = await request('/auth/me')
}
export function signOut() {
  user.value = null
  setToken('')
}
export const price = (n) => new Intl.NumberFormat('ru-RU').format(n) + ' ₽'
export const clock = (value) =>
  new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Europe/Moscow',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(value))
export const fullDate = (value) =>
  new Intl.DateTimeFormat('ru-RU', {
    timeZone: 'Europe/Moscow',
    day: 'numeric',
    month: 'long',
    year: 'numeric',
  }).format(new Date(value))
export const studioDay = (offset = 0) =>
  new Date(Date.now() + (offset * 24 + 3) * 3600000).toISOString().slice(0, 10)
