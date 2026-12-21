<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { Plus, Pencil, Trash2, Check } from 'lucide-vue-next'
import { request } from '../api'
import { price, clock, fullDate, studioDay } from '../state'
const tabs = [
  ['branches', 'Филиалы'],
  ['services', 'Услуги'],
  ['photographers', 'Фотографы'],
  ['studio', 'Портфолио и расписание'],
]
const tab = ref('branches'),
  branches = ref([]),
  services = ref([]),
  people = ref([]),
  users = ref([])
const key = ref(0),
  form = ref({}),
  pid = ref(0),
  selected = ref([]),
  images = ref([]),
  shifts = ref([])
const photo = ref({ image_url: '', caption: '' }),
  shift = ref({ day: studioDay(1), start: '10:00', end: '18:00' })
const error = ref(''),
  message = ref(''),
  busy = ref(false),
  loading = ref(true),
  loadingDetail = ref(false)
const rows = computed(
  () =>
    ({
      branches: branches.value,
      services: services.value,
      photographers: people.value,
    })[tab.value] || [],
)
const availableUsers = computed(() =>
  users.value.filter(
    (u) => u.role === 'USER' && !people.value.some((p) => p.user_id === u.id),
  ),
)
function clear() {
  key.value = 0
  form.value = {
    name: '',
    address: '',
    title: '',
    price_rub: 5000,
    duration_minutes: 60,
    user_id: '',
    branch_id: branches.value[0]?.id || '',
    bio: '',
  }
}
function edit(item) {
  key.value = item.id
  form.value = { ...item }
  document.querySelector('#editor')?.scrollIntoView({ block: 'center' })
}
let version = 0
async function detail() {
  const seq = ++version,
    person = pid.value
  images.value = []
  shifts.value = []
  selected.value = []
  loadingDetail.value = false
  if (!person) return
  loadingDetail.value = true
  try {
    const [photos, slots, list] = await Promise.all(
      ['portfolio', 'shifts', 'services'].map((path) =>
        request('/photographers/' + person + '/' + path),
      ),
    )
    if (seq === version) {
      images.value = photos
      shifts.value = slots
      selected.value = list.map((s) => s.id)
    }
  } catch (e) {
    if (seq === version) error.value = e.message
  } finally {
    if (seq === version) loadingDetail.value = false
  }
}
async function base() {
  const result = await Promise.all(
    ['/branches', '/services', '/photographers', '/admin/users'].map((path) =>
      request(path),
    ),
  )
  ;[branches.value, services.value, people.value, users.value] = result
  if (!people.value.some((p) => p.id === pid.value))
    pid.value = people.value[0]?.id || 0
}
async function load() {
  loading.value = true
  error.value = ''
  try {
    await base()
    clear()
  } catch (e) {
    error.value = e.message
  } finally {
    loading.value = false
  }
}
onMounted(load)
watch(tab, () => {
  clear()
  message.value = ''
  error.value = ''
  if (tab.value === 'studio') detail()
})
watch(pid, () => {
  if (tab.value === 'studio') detail()
})
async function act(fn, msg) {
  if (busy.value) return
  busy.value = true
  error.value = ''
  message.value = ''
  try {
    await fn()
    await base()
    if (tab.value === 'studio') await detail()
    message.value = msg
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
function save() {
  const fields = {
    branches: ['name', 'address'],
    services: ['title', 'price_rub', 'duration_minutes'],
    photographers: key.value
      ? ['branch_id', 'bio']
      : ['user_id', 'branch_id', 'bio'],
  }[tab.value]
  const body = Object.fromEntries(fields.map((k) => [k, form.value[k]]))
  act(async () => {
    await request('/' + tab.value + (key.value ? '/' + key.value : ''), {
      method: key.value ? 'PUT' : 'POST',
      body,
    })
    clear()
  }, 'Изменения сохранены.')
}
function destroy(path, label) {
  if (window.confirm('Удалить «' + label + '»?'))
    act(async () => {
      await request(path, { method: 'DELETE' })
      clear()
    }, 'Удалено.')
}
const path = (s) => '/photographers/' + pid.value + '/' + s
function savePhoto() {
  act(async () => {
    await request(path('portfolio'), { method: 'POST', body: photo.value })
    photo.value = { image_url: '', caption: '' }
  }, 'Работа добавлена.')
}
</script>
<template>
  <div class="wrap page admin">
    <p class="kicker"><i></i> Администрирование</p>
    <h1>Управление <em>студией</em></h1>
    <div class="filters">
      <button
        v-for="t in tabs"
        :key="t[0]"
        class="chip"
        :disabled="busy"
        :class="{ active: tab === t[0] }"
        @click="tab = t[0]"
      >
        {{ t[1] }}
      </button>
    </div>
    <p class="alert" v-if="error" role="alert">
      {{ error }} <button @click="load">Обновить</button>
    </p>
    <p class="notice" v-if="message" role="status">
      <Check :size="16" /> {{ message }}
    </p>
    <p v-if="loading">Загружаем данные…</p>
    <div class="admin-grid" v-else-if="tab !== 'studio'">
      <section>
        <h2>{{ tabs.find((t) => t[0] === tab)[1] }}</h2>
        <div class="admin-row" v-for="item in rows" :key="item.id">
          <div>
            <strong>{{ item.name || item.title || item.full_name }}</strong
            ><small>{{
              item.address ||
              (item.title
                ? price(item.price_rub) + ' · ' + item.duration_minutes + ' мин'
                : branches.find((b) => b.id === item.branch_id)?.name)
            }}</small>
          </div>
          <div class="controls">
            <button
              class="icon"
              :disabled="busy"
              aria-label="Редактировать"
              @click="edit(item)"
            >
              <Pencil :size="16" /></button
            ><button
              class="icon"
              :disabled="busy"
              aria-label="Удалить"
              @click="
                destroy(
                  '/' + tab + '/' + item.id,
                  item.name || item.title || item.full_name,
                )
              "
            >
              <Trash2 :size="16" />
            </button>
          </div>
        </div>
        <p v-if="!rows.length" class="empty">Записей пока нет.</p>
      </section>
      <section class="form-card" id="editor">
        <h2>
          {{ key ? 'Редактировать' : 'Добавить' }}
          {{
            {
              branches: 'филиал',
              services: 'услугу',
              photographers: 'фотографа',
            }[tab]
          }}
        </h2>
        <form @submit.prevent="save">
          <template v-if="tab === 'branches'"
            ><label
              >Название<input
                v-model.trim="form.name"
                required
                maxlength="120" /></label
            ><label
              >Адрес<input
                v-model.trim="form.address"
                required
                maxlength="255" /></label
          ></template>
          <template v-if="tab === 'services'"
            ><label
              >Название<input
                v-model.trim="form.title"
                required
                maxlength="120" /></label
            ><label
              >Стоимость, ₽<input
                type="number"
                min="0"
                v-model.number="form.price_rub"
                required /></label
            ><label
              >Длительность, минут<input
                type="number"
                min="1"
                max="1440"
                v-model.number="form.duration_minutes"
                required /></label
          ></template>
          <template v-if="tab === 'photographers'"
            ><label v-if="!key"
              >Аккаунт фотографа<select data-title="Аккаунт фотографа" v-model="form.user_id" required>
                <option disabled value="">Выберите аккаунт</option>
                <option v-for="u in availableUsers" :key="u.id" :value="u.id" :data-name="u.full_name" :data-detail="u.email">
                  {{ u.full_name }} · {{ u.email }}
                </option>
              </select></label
            ><small v-if="!key && !availableUsers.length"
              >Сначала фотографу нужно зарегистрироваться на сайте.</small
            ><label
              >Филиал<select data-title="Филиал" v-model="form.branch_id" required>
                <option v-for="b in branches" :key="b.id" :value="b.id" :data-detail="b.address">
                  {{ b.name }}
                </option>
              </select></label
            ><label
              >О фотографе<textarea
                v-model="form.bio"
                rows="4"
                maxlength="1000"
              ></textarea></label
          ></template>
          <button class="btn dark" :disabled="busy">
            {{ key ? 'Сохранить' : 'Добавить' }} <Plus :size="16" /></button
          ><button v-if="key" type="button" class="text-link" @click="clear">
            Отмена
          </button>
        </form>
      </section>
    </div>
    <template v-else
      ><label class="pick-person"
        >Фотограф<select data-title="Фотограф" v-model="pid" :disabled="busy">
          <option v-for="p in people" :key="p.id" :value="p.id" :data-detail="branches.find(b => b.id === p.branch_id)?.name">
            {{ p.full_name }}
          </option>
        </select></label
      >
      <p v-if="loadingDetail">Загружаем расписание…</p>
      <div v-else-if="pid" class="manage-grid">
        <section class="form-card">
          <h2>Услуги фотографа</h2>
          <form
            @submit.prevent="
              act(
                () =>
                  request(path('services'), {
                    method: 'PUT',
                    body: { service_ids: selected },
                  }),
                'Услуги обновлены.',
              )
            "
          >
            <label class="check" v-for="s in services" :key="s.id"
              ><input type="checkbox" :value="s.id" v-model="selected" />{{
                s.title
              }}</label
            ><button class="btn dark" :disabled="busy">Сохранить услуги</button>
          </form>
        </section>
        <section class="form-card">
          <h2>Портфолио</h2>
          <div class="admin-row" v-for="i in images" :key="i.id">
            <img :src="i.image_url" alt="" class="thumb" /><span>{{
              i.caption || 'Работа'
            }}</span
            ><button
              class="icon"
              :disabled="busy"
              aria-label="Удалить фото"
              @click="destroy(path('portfolio/' + i.id), i.caption || 'Фото')"
            >
              <Trash2 :size="16" />
            </button>
          </div>
          <form @submit.prevent="savePhoto">
            <label
              >Ссылка на изображение<input
                v-model="photo.image_url"
                placeholder="https://… или /images/…"
                required
                maxlength="500" /></label
            ><label
              >Подпись<input v-model="photo.caption" maxlength="255" /></label
            ><button class="btn dark" :disabled="busy">Добавить работу</button>
          </form>
        </section>
        <section class="form-card">
          <h2>Расписание</h2>
          <form
            @submit.prevent="
              act(
                () => request(path('shifts'), { method: 'POST', body: shift }),
                'Смена добавлена.',
              )
            "
          >
            <label
              >Дата смены<input
                v-model="shift.day"
                type="date"
                :min="studioDay()"
                required
            /></label>
            <div class="form-pair">
              <label
                >Начало, МСК<input
                  type="time"
                  step="900"
                  v-model="shift.start"
                  required /></label
              ><label
                >Конец, МСК<input
                  type="time"
                  step="900"
                  v-model="shift.end"
                  required
              /></label>
            </div>
            <button class="btn dark" :disabled="busy">Добавить смену</button>
          </form>
          <details>
            <summary>Будущие смены ({{ shifts.length }})</summary>
            <div class="admin-row" v-for="s in shifts" :key="s.id">
              <span
                >{{ fullDate(s.starts_at)
                }}<small
                  >{{ clock(s.starts_at) }}–{{ clock(s.ends_at) }} МСК</small
                ></span
              ><button
                class="icon"
                :disabled="busy"
                aria-label="Удалить смену"
                @click="destroy(path('shifts/' + s.id), 'смену')"
              >
                <Trash2 :size="16" />
              </button>
            </div>
          </details>
        </section>
      </div>
      <p v-else class="empty">Сначала создайте профиль фотографа.</p></template
    >
  </div>
</template>
