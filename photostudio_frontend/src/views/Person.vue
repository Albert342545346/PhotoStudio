<script setup>
import { ref, watch, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ArrowUpRight, MapPin, Check, Expand } from 'lucide-vue-next'
import { request } from '../api'
import { user, price, clock, fullDate, studioDay } from '../state'
import Calendar from '../components/Calendar.vue'
import Lightbox from '../components/Lightbox.vue'
const route = useRoute(),
  router = useRouter()
const person = ref(null),
  branch = ref(null),
  photos = ref([]),
  services = ref([]),
  serviceId = ref(0),
  day = ref(studioDay(1))
const times = ref([]),
  chosen = ref(''),
  error = ref(''),
  scheduleError = ref(''),
  notice = ref(''),
  loading = ref(true),
  loadingTimes = ref(false),
  saving = ref(false),
  receipt = ref(null),
  light = ref(-1)
const booking = ref(null)
function jumpToBooking() {
  booking.value?.scrollIntoView({ block: 'start' })
  booking.value?.focus({ preventScroll: true })
}
function chooseTime(time) {
  chosen.value = time
  notice.value = ''
}
const service = computed(() =>
  services.value.find((s) => s.id === serviceId.value),
)
let serial = 0,
  availabilitySerial = 0,
  restoreTime = ''
async function load() {
  const id = Number(route.params.id),
    seq = ++serial
  if (!id) return
  ++availabilitySerial
  loading.value = true
  error.value = ''
  receipt.value = null
  person.value = null
  serviceId.value = 0
  notice.value = ''
  try {
    const [p, images, items] = await Promise.all([
      request('/photographers/' + id),
      request('/photographers/' + id + '/portfolio'),
      request('/photographers/' + id + '/services'),
    ])
    const b = await request('/branches/' + p.branch_id)
    if (seq !== serial) return
    day.value =
      /^\d{4}-\d{2}-\d{2}$/.test(route.query.day || '') &&
      route.query.day >= studioDay()
        ? route.query.day
        : studioDay(1)
    restoreTime = String(route.query.time || '')
    branch.value = b
    photos.value = images
    services.value = items
    person.value = p
    serviceId.value =
      (items.find((s) => s.id === Number(route.query.service)) || items[0])
        ?.id || 0
  } catch (e) {
    if (seq === serial) error.value = e.message
  } finally {
    if (seq === serial) loading.value = false
  }
}
async function loadTimes() {
  const seq = ++availabilitySerial
  chosen.value = ''
  times.value = []
  scheduleError.value = ''
  loadingTimes.value = false
  if (!person.value || !serviceId.value) return
  loadingTimes.value = true
  try {
    const data = await request(
      '/photographers/' +
        person.value.id +
        '/availability?' +
        new URLSearchParams({ service_id: serviceId.value, day: day.value }),
    )
    if (seq !== availabilitySerial) return
    times.value = data
    if (data.includes(restoreTime)) chosen.value = restoreTime
    restoreTime = ''
  } catch (e) {
    if (seq === availabilitySerial) scheduleError.value = e.message
  } finally {
    if (seq === availabilitySerial) loadingTimes.value = false
  }
}
watch(() => route.params.id, load, { immediate: true })
watch([day, serviceId], loadTimes)
async function submit() {
  if (saving.value || !chosen.value) return
  notice.value = ''
  if (!user.value) {
    const target = router.resolve({
      path: route.path,
      query: { service: serviceId.value, day: day.value, time: chosen.value },
      hash: '#book',
    }).fullPath
    return router.push({ path: '/login', query: { next: target } })
  }
  saving.value = true
  try {
    receipt.value = await request('/bookings', {
      method: 'POST',
      body: {
        photographer_id: person.value.id,
        service_id: serviceId.value,
        starts_at: chosen.value,
        expected_price_rub: service.value.price_rub,
        expected_duration_minutes: service.value.duration_minutes,
      },
    })
  } catch (e) {
    notice.value = e.message
    if (e.status === 409 || e.status === 422) {
      try {
        services.value = await request(
          '/photographers/' + person.value.id + '/services',
        )
        if (!services.value.some((s) => s.id === serviceId.value))
          serviceId.value = services.value[0]?.id || 0
        await loadTimes()
      } catch (refreshError) {
        scheduleError.value = refreshError.message
      }
    }
  } finally {
    saving.value = false
  }
}
</script>
<template>
  <div class="wrap page">
    <RouterLink class="back" to="/catalog"
      ><ArrowLeft :size="15" /> К фотографам</RouterLink
    >
    <p v-if="loading">Загружаем профиль…</p>
    <p v-else-if="error" class="alert">
      {{ error }} <button @click="load">Повторить</button>
    </p>
    <template v-else-if="person"
      ><div class="profile-heading">
        <p class="kicker"><i></i> Фотограф</p>
        <h1>
          {{ person.full_name.split(' ')[0] }}
          <em>{{ person.full_name.split(' ').slice(1).join(' ') }}</em>
        </h1>
        <component :is="'studio-rating'" :artist="person.id" />
        <p class="lead">{{ person.bio }}</p>
        <p class="location">
          <MapPin :size="16" /> {{ branch.name }} · {{ branch.address }}
        </p>
        <a
          class="btn dark jump-book"
          href="#book"
          @click.prevent="jumpToBooking"
          >Выбрать время <ArrowUpRight :size="16"
        /></a>
      </div>
      <div class="profile-grid">
        <section>
          <h2>Портфолио</h2>
          <div class="portfolio-list">
            <button
              v-for="(photo, i) in photos"
              :key="photo.id"
              class="work"
              @click="light = i"
            >
              <div class="work-image">
                <img
                  :src="photo.image_url"
                  :alt="photo.caption || 'Работа фотографа'"
                /><span class="expand"><Expand :size="17" /></span>
              </div>
              <p class="work-title">{{ photo.caption }}</p>
            </button>
          </div>
          <p v-if="!photos.length" class="empty">
            Фотограф пока не добавил работы.
          </p>
          <Lightbox
            :items="photos"
            :index="light"
            @change="light = $event"
            @close="light = -1"
          />
        </section>
        <section class="booking-panel" id="book" ref="booking" tabindex="-1">
          <template v-if="receipt"
            ><span class="successmark"><Check /></span>
            <p class="kicker">Запись № {{ receipt.id }}</p>
            <h2>Съёмка <em>забронирована</em></h2>
            <p>{{ receipt.service_title }} · {{ price(receipt.price_rub) }}</p>
            <p>
              {{ fullDate(receipt.starts_at) }},
              {{ clock(receipt.starts_at) }}–{{ clock(receipt.ends_at) }} МСК
            </p>
            <p>
              {{ receipt.photographer_name }}<br />{{ receipt.branch_name }},
              {{ receipt.address }}
            </p>
            <RouterLink class="btn dark" to="/account"
              >Мои записи <ArrowUpRight :size="17" /></RouterLink
          ></template>
          <template v-else
            ><p class="kicker"><i></i> Онлайн-запись</p>
            <h2>Время <em>съёмки</em></h2>
            <p v-if="!services.length" class="empty">
              Для этого фотографа пока нет услуг.
            </p>
            <template v-else
              ><label
                >Услуга<select data-title="Услуга" v-model="serviceId" :disabled="saving">
                  <option v-for="s in services" :key="s.id" :value="s.id" :data-name="s.title" :data-detail="s.duration_minutes + ' мин'" :data-side="price(s.price_rub)">
                    {{ s.title }} · {{ price(s.price_rub) }}
                  </option>
                </select></label
              >
              <fieldset :disabled="saving">
                <legend>Дата съёмки</legend>
                <Calendar v-model="day" />
              </fieldset>
              <fieldset :disabled="saving">
                <legend>Свободное время <small>МСК · UTC+3</small></legend>
                <p v-if="loadingTimes">Проверяем время…</p>
                <p v-else-if="scheduleError" class="alert">
                  {{ scheduleError }}
                  <button @click="loadTimes">Повторить</button>
                </p>
                <div v-else-if="times.length" class="time-grid">
                  <button
                    class="time"
                    v-for="t in times"
                    :key="t"
                    :class="{ selected: t === chosen }"
                    :aria-pressed="t === chosen"
                    @click="chooseTime(t)"
                  >
                    {{ clock(t) }}
                  </button>
                </div>
                <p v-else class="empty">
                  На эту дату свободного времени нет. Выберите другой день.
                </p>
              </fieldset>
              <div v-if="service" class="total">
                <span>{{ service.duration_minutes }} минут</span
                ><strong>{{ price(service.price_rub) }}</strong>
              </div>
              <p class="chosen-time" v-if="chosen">
                {{ fullDate(chosen) }} · {{ clock(chosen) }} МСК
              </p>
              <p v-if="notice" role="alert" class="alert">{{ notice }}</p>
              <button
                class="btn dark full"
                :disabled="saving || !chosen"
                @click="submit"
              >
                {{
                  saving
                    ? 'Бронируем…'
                    : user
                      ? 'Подтвердить запись'
                      : 'Войти и записаться'
                }}
                <ArrowUpRight :size="17" /></button></template
          ></template>
        </section></div
    ></template>
  </div>
</template>
