import { createApp } from 'vue'
import { createRouter, createWebHashHistory } from 'vue-router'
import '@fontsource-variable/inter'
import '@fontsource-variable/cormorant-garamond'
import '@fontsource-variable/cormorant-garamond/wght-italic.css'
import './style.css'
import './atelier.css'
import App from './App.vue'
import Home from './views/Home.vue'
import Catalog from './views/Catalog.vue'
import Person from './views/Person.vue'
import Auth from './views/Auth.vue'
import Account from './views/Account.vue'
import { user, sessionReady, signOut } from './state'

const router = createRouter({
  history: createWebHashHistory(),
  routes: [
    { path: '/', component: Home, meta: { title: 'Фотоателье в Москве' } },
    { path: '/catalog', component: Catalog, meta: { title: 'Фотографы' } },
    { path: '/studios', component: Catalog, meta: { title: 'Студии' } },
    {
      path: '/p/:id(\\d+)',
      component: Person,
      meta: { title: 'Профиль фотографа' },
    },
    { path: '/login', component: Auth, meta: { title: 'Вход' } },
    { path: '/register', component: Auth, meta: { title: 'Регистрация' } },
    {
      path: '/account',
      component: Account,
      meta: { private: true, title: 'Мои записи' },
    },
    {
      path: '/admin',
      component: () => import('./views/Admin.vue'),
      meta: { private: true, admin: true, title: 'Управление студией' },
    },
    { path: '/:pathMatch(.*)*', redirect: '/' },
  ],
  scrollBehavior(to, from, saved) {
    if (saved) return saved
    if (to.hash) return { el: to.hash, top: 18 }
    if (to.path !== from.path) return { top: 0 }
  },
})
router.beforeEach(async (to) => {
  await sessionReady
  if (to.meta.private && !user.value)
    return { path: '/login', query: { next: to.fullPath } }
  if (to.path === '/account') { window.location.replace('/studio/'); return false }
  if (to.meta.admin && user.value?.role !== 'ADMIN') return '/account'
})
router.afterEach((to) => {
  document.title = to.meta.title + ' · Lumière Studio'
})
window.addEventListener('session-expired', () => {
  signOut()
  const current = router.currentRoute.value
  if (current.meta.private)
    router.replace({ path: '/login', query: { next: current.fullPath } })
})
createApp(App).use(router).mount('#app')
