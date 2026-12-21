<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowUpRight, Eye, EyeOff } from 'lucide-vue-next'
import { request } from '../api'
import { signIn } from '../state'
const route = useRoute(),
  router = useRouter(),
  registration = computed(() => route.path === '/register')
const email = ref(''),
  password = ref(''),
  name = ref(''),
  show = ref(false),
  error = ref(''),
  busy = ref(false)
watch(
  () => route.path,
  () => {
    error.value = ''
    password.value = ''
    show.value = false
  },
)
async function submit() {
  if (busy.value) return
  busy.value = true
  error.value = ''
  try {
    if (registration.value)
      await request('/auth/register', {
        method: 'POST',
        body: {
          email: email.value,
          password: password.value,
          full_name: name.value,
        },
      })
    await signIn({ email: email.value, password: password.value })
    const next = route.query.next
    await router.replace(
      typeof next === 'string' &&
        /^\/(?:p\/\d+(?:[?#]|$)|account$|admin$)/.test(next)
        ? next
        : '/account',
    )
  } catch (e) {
    error.value = e.message
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <div class="wrap auth-layout">
    <div class="auth-image">
      <img src="/images/loft.webp" alt="Светлый зал фотостудии" />
    </div>
    <section class="auth-form">
      <h1>
        {{ registration ? 'Создать' : 'Вход в студию'
        }}<em>{{ registration ? ' аккаунт' : '' }}</em>
      </h1>
      <p class="lead">
        {{
          route.query.next?.startsWith('/p/')
            ? 'Мы сохранили ваш выбор. После входа останется подтвердить съёмку.'
            : registration
              ? 'Зарегистрируйтесь, чтобы записываться на съёмки.'
              : 'Записи, оплата и отзывы о съёмках.'
        }}
      </p>
      <form @submit.prevent="submit">
        <label v-if="registration"
          >Имя и фамилия<input
            v-model.trim="name"
            autocomplete="name"
            required
            minlength="2"
            maxlength="150" /></label
        ><label
          >Электронная почта<input
            v-model.trim="email"
            type="email"
            autocomplete="email"
            required /></label
        ><label
          >Пароль<span class="password-field"
            ><input
              v-model="password"
              :type="show ? 'text' : 'password'"
              :autocomplete="registration ? 'new-password' : 'current-password'"
              :minlength="registration ? 8 : 1"
              maxlength="256"
              required /><button
              type="button"
              :aria-label="show ? 'Скрыть пароль' : 'Показать пароль'"
              @click="show = !show"
            >
              <component
                :is="show ? EyeOff : Eye"
                :size="18"
              /></button></span></label
        ><small v-if="registration">Минимум 8 символов</small>
        <p v-if="error" class="alert" role="alert">{{ error }}</p>
        <button class="btn dark full" :disabled="busy">
          {{ busy ? 'Подождите…' : registration ? 'Создать аккаунт' : 'Войти' }}
          <ArrowUpRight :size="18" />
        </button>
      </form>
      <RouterLink
        class="text-link"
        :to="{
          path: registration ? '/login' : '/register',
          query: route.query,
        }"
        >{{
          registration ? 'Уже есть аккаунт? Войти' : 'Создать аккаунт'
        }}</RouterLink
      >
    </section>
  </div>
</template>
