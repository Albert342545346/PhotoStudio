<script setup>
import { computed, ref, watch } from 'vue'
import { ChevronLeft, ChevronRight } from 'lucide-vue-next'
import { studioDay } from '../state'
const props = defineProps({ modelValue: String })
const emit = defineEmits(['update:modelValue'])
const month = ref(props.modelValue.slice(0, 7))
watch(
  () => props.modelValue,
  (v) => {
    month.value = v.slice(0, 7)
  },
)
const first = computed(() => new Date(month.value + '-01T12:00:00Z'))
const label = computed(() =>
  first.value.toLocaleDateString('ru-RU', {
    month: 'long',
    year: 'numeric',
    timeZone: 'UTC',
  }),
)
const dates = computed(() => {
  const d = first.value,
    count = new Date(
      Date.UTC(d.getUTCFullYear(), d.getUTCMonth() + 1, 0),
    ).getUTCDate()
  return [
    ...Array((d.getUTCDay() + 6) % 7).fill(''),
    ...Array.from(
      { length: count },
      (_, i) => month.value + '-' + String(i + 1).padStart(2, '0'),
    ),
  ]
})
function shift(n) {
  const d = new Date(first.value)
  d.setUTCMonth(d.getUTCMonth() + n)
  month.value = d.toISOString().slice(0, 7)
}
</script>
<template>
  <div class="calendar">
    <div class="cal-head">
      <strong>{{ label }}</strong>
      <div>
        <button
          class="icon"
          aria-label="Предыдущий месяц"
          :disabled="month <= studioDay().slice(0, 7)"
          @click="shift(-1)"
        >
          <ChevronLeft :size="17" /></button
        ><button class="icon" aria-label="Следующий месяц" @click="shift(1)">
          <ChevronRight :size="17" />
        </button>
      </div>
    </div>
    <div class="cal-grid">
      <span v-for="d in ['Пн', 'Вт', 'Ср', 'Чт', 'Пт', 'Сб', 'Вс']" :key="d">{{
        d
      }}</span
      ><template v-for="(d, i) in dates" :key="i"
        ><button
          v-if="d"
          :disabled="d < studioDay()"
          :aria-label="d"
          :aria-pressed="d === modelValue"
          :class="{ selected: d === modelValue }"
          @click="emit('update:modelValue', d)"
        >
          {{ Number(d.slice(-2)) }}</button
        ><span v-else></span
      ></template>
    </div>
  </div>
</template>
