<script setup>
import { ref, watch, nextTick } from 'vue'
import { X, ArrowLeft, ArrowRight } from 'lucide-vue-next'
const props = defineProps({ items: Array, index: Number })
const emit = defineEmits(['close', 'change'])
const dialog = ref(null)
watch(
  () => props.index,
  async (i) => {
    await nextTick()
    if (i >= 0 && !dialog.value.open) dialog.value.showModal()
    if (i < 0 && dialog.value.open) dialog.value.close()
  },
  { immediate: true },
)
function move(step) {
  emit('change', (props.index + step + props.items.length) % props.items.length)
}
</script>
<template>
  <dialog
    ref="dialog"
    class="lightbox"
    aria-label="Просмотр фотографии"
    @cancel.prevent="emit('close')"
    @click.self="emit('close')"
    @keydown.left.prevent="move(-1)"
    @keydown.right.prevent="move(1)"
  >
    <div v-if="items[index]" class="light-inner">
      <button
        class="icon close-light"
        @click="emit('close')"
        aria-label="Закрыть"
      >
        <X /></button
      ><img
        :src="items[index].image_url"
        :alt="items[index].caption || 'Работа фотографа'"
      />
      <div class="light-foot">
        <span>{{ items[index].caption }}</span>
        <div class="controls">
          <button class="icon" @click="move(-1)" aria-label="Предыдущее фото">
            <ArrowLeft /></button
          ><button class="icon" @click="move(1)" aria-label="Следующее фото">
            <ArrowRight />
          </button>
        </div>
      </div>
    </div>
  </dialog>
</template>
