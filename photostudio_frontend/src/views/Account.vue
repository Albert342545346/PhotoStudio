<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowUpRight, LogOut } from 'lucide-vue-next'
import { user, signOut, clock, price, fullDate } from '../state'
import { request } from '../api'
const router = useRouter(),
  items = ref([]),
  error = ref(''),
  loading = ref(true)
async function load() {
  error.value = ''
  loading.value = true
  try {
    items.value = await request('/bookings/me')
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
onMounted(load)
function leave() {
  signOut()
  router.replace('/')
}
</script>
<template>
  <div v-if="user" class="wrap page">
    <div class="section-heading">
      <h1>Мои <em>записи</em></h1>
      <button class="text-link" @click="leave">
        Выйти <LogOut :size="16" />
      </button>
    </div>
    <RouterLink class="btn dark" to="/catalog"
      >Выбрать съёмку <ArrowUpRight :size="17"
    /></RouterLink>
    <p v-if="loading">Загрузка…</p>
    <p v-else-if="error" class="alert">
      {{ error }} <button @click="load">Повторить</button>
    </p>
    <div v-else class="receipts">
      <article v-for="b in items" :key="b.id" class="receipt">
        <div>
          <span class="mini">Запись № {{ b.id }}</span>
          <h2>{{ b.service_title }}</h2>
          <p>{{ b.photographer_name }} · {{ b.branch_name }}</p>
          <p>{{ b.address }}</p>
        </div>
        <div>
          <strong>{{ fullDate(b.starts_at) }}</strong>
          <p>{{ clock(b.starts_at) }}–{{ clock(b.ends_at) }} МСК</p>
          <p>{{ price(b.price_rub) }}</p>
        </div>
      </article>
      <p v-if="!items.length" class="empty">
        У вас пока нет записей. После бронирования здесь появятся дата, адрес и
        стоимость съёмки.
      </p>
    </div>
  </div>
</template>
