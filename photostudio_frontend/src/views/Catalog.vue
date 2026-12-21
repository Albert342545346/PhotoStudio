<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ArrowUpRight, MapPin, Camera } from 'lucide-vue-next'
import { request } from '../api'
const route = useRoute(),
  people = ref([]),
  branches = ref([]),
  loading = ref(true),
  error = ref('')
const studios = computed(() => route.path === '/studios'),
  branch = computed(() => Number(route.query.branch) || 0)
const visible = computed(() =>
  people.value.filter((p) => !branch.value || p.branch_id === branch.value),
)
async function load() {
  loading.value = true
  error.value = ''
  try {
    ;[people.value, branches.value] = await Promise.all([
      request('/photographers'),
      request('/branches'),
    ])
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>
<template>
  <div class="wrap page">
    
    <h1 v-if="studios">Студии Москвы</h1>
    <h1 v-else>Фотографы</h1>
    <p class="lead">
      {{
        studios
          ? branches.length ? 'Адреса и фотографы студий' : ''
          : 'Портфолио и расписание'
      }}
    </p>
    <p v-if="error" class="alert" role="alert">
      {{ error }} <button @click="load">Повторить</button>
    </p>
    <p v-else-if="loading" role="status">Загружаем каталог…</p>
    <template v-else-if="studios"
      ><div class="studio-grid">
        <article class="studio-card" v-for="(b, i) in branches" :key="b.id">
          <img
            :src="'/images/' + (i % 2 ? 'studio' : 'loft') + '.webp'"
            alt="Интерьер фотостудии"
            loading="lazy"
          />
          <div>
            <h2>{{ b.name }}</h2>
            <p><MapPin :size="16" />{{ b.address }}</p>
            <RouterLink
              class="text-link"
              :to="{ path: '/catalog', query: { branch: b.id } }"
              >Фотографы филиала <ArrowUpRight :size="16"
            /></RouterLink>
          </div>
        </article>
      </div>
      <p v-if="!branches.length" class="empty">
        Филиалы пока не добавлены.
      </p></template
    >
    <template v-else
      ><div class="filters" aria-label="Фильтр по филиалу">
        <RouterLink class="chip" :class="{ active: !branch }" to="/catalog"
          >Все филиалы</RouterLink
        ><RouterLink
          class="chip"
          v-for="b in branches"
          :key="b.id"
          :class="{ active: branch === b.id }"
          :to="{ path: '/catalog', query: { branch: b.id } }"
          >{{ b.name }}</RouterLink
        >
      </div>
      <div class="people-grid">
        <RouterLink
          class="person-card"
          v-for="p in visible"
          :key="p.id"
          :to="'/p/' + p.id"
          ><div class="work-image">
            <img
              v-if="p.cover_url"
              :src="p.cover_url"
              :alt="p.cover_caption || 'Портфолио'"
              loading="lazy"
            /><Camera v-else class="placeholder" /><span class="expand"
              ><ArrowUpRight :size="19"
            /></span>
          </div>
          <p class="mini">
            {{ branches.find((b) => b.id === p.branch_id)?.name }}
          </p>
          <h2>{{ p.full_name }}</h2>
          <p>{{ p.bio }}</p></RouterLink
        >
      </div>
      <p v-if="!visible.length" class="empty">
        В этом филиале пока нет фотографов.
      </p></template
    >
  </div>
</template>
