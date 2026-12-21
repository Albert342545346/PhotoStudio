<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { Aperture, ArrowUpRight, Menu, X, UserRound } from 'lucide-vue-next'
import { user } from './state'
const menu = ref(false),
  route = useRoute()
watch(
  () => route.fullPath,
  () => {
    menu.value = false
  },
)
</script>
<template>
  <a class="skip" href="#content" @click.prevent="$refs.content.focus()"
    >К содержанию</a
  >
  <header class="mast">
    <div class="mast-inner">
      <RouterLink class="wordmark" to="/" aria-label="Lumière Studio, главная"
        ><Aperture :size="31" :stroke-width="1.45" /><span
          >LUMIÈRE<small>STUDIO</small></span
        ></RouterLink
      >
      <nav aria-label="Разделы сайта" :class="{ open: menu }">
        <RouterLink to="/studios">Студии</RouterLink
        ><RouterLink to="/catalog">Фотографы</RouterLink
        ><RouterLink :to="{ path: '/', hash: '#works' }">Работы</RouterLink>
        <RouterLink v-if="user?.role === 'ADMIN'" to="/admin"
          >Управление</RouterLink
        >
      </nav>
      <div class="head-actions">
        <RouterLink
          class="entry"
          :aria-label="user ? 'Личный кабинет' : 'Войти'"
          :to="user ? '/account' : '/login'"
          ><UserRound :size="16" /><span>{{
            user ? 'Кабинет' : 'Войти'
          }}</span></RouterLink
        >
        <RouterLink to="/catalog" class="btn dark top-book"
          >Записаться <ArrowUpRight :size="16"
        /></RouterLink>
        <button
          class="icon mobile-menu"
          @click="menu = !menu"
          :aria-expanded="menu"
          aria-label="Меню"
        >
          <component :is="menu ? X : Menu" :size="20" />
        </button>
      </div>
    </div>
  </header>
  <main ref="content" tabindex="-1" id="content"><RouterView /></main>
  <footer class="footer">
    <RouterLink class="wordmark" to="/"
      ><Aperture :size="24" /> Lumière Studio</RouterLink
    ><RouterLink to="/studios">Наши студии ↗</RouterLink>
  </footer>
</template>
