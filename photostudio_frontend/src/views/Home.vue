<script setup>
import { ref } from 'vue'
import SchedulePreview from '../components/SchedulePreview.vue'
import { ArrowLeft, ArrowRight, ArrowUpRight, Maximize2 } from 'lucide-vue-next'
import Lightbox from '../components/Lightbox.vue'
const slides = [
  {
    key: 'portrait',
    title: 'Портрет в профиль',
    kind: 'Портретная съёмка',
    alt: 'Чёрно-белый студийный портрет в боковом свете',
  },
  {
    key: 'fashion',
    title: 'Красная вуаль',
    kind: 'Fashion-съёмка',
    alt: 'Портрет с полупрозрачной красной вуалью',
  },
  {
    key: 'bloom',
    title: 'Цветы и стекло',
    kind: 'Предметная съёмка',
    alt: 'Цветок в стеклянной вазе и его тень',
  },
]
const works = [
  { key: 'silhouette', caption: 'Линии силуэта', type: 'Мода' },
  { key: 'couple', caption: 'Двое в кадре', type: 'История пары' },
  { key: 'still', caption: 'После полудня', type: 'Предметная съёмка' },
].map((p) => ({ ...p, image_url: '/images/' + p.key + '.webp' }))
const index = ref(1),
  light = ref(-1)
function move(delta) {
  index.value = (index.value + slides.length + delta) % slides.length
}
</script>
<template>
  <section class="contact-stage" aria-label="Серии студии">
    <div class="stage-photo"><Transition name="photo">
      <img :key="slides[index].key" :src="'/images/'+slides[index].key+'.webp'" :alt="slides[index].alt" />
    </Transition></div>
    <div class="stage-inner">
      <div class="stage-copy">
        <p class="series-kind">{{ slides[index].kind }}</p>
        <h1 :key="index" aria-live="polite">{{ slides[index].title }}</h1>
        <RouterLink to="/catalog" class="btn dark">Выбрать фотографа <ArrowUpRight :size="18"/></RouterLink>
      </div>
      <div class="proof-strip" aria-label="Выбор серии">
        <button v-for="(slide,i) in slides" :key="slide.key" :aria-pressed="index===i" @click="index=i">
          <img :src="'/images/'+slide.key+'.webp'" alt="" /><span>{{ slide.title }}</span>
        </button>
      </div>
    </div>
  </section>
  <SchedulePreview/>
  <section class="gallery-section wrap" id="works">
    <div class="section-heading">
      <div>
        
        <h2>Другие серии</h2>
      </div>
      <RouterLink class="text-link" to="/catalog"
        >Все фотографы <ArrowUpRight :size="16"
      /></RouterLink>
    </div>
    <div class="work-grid">
      <button
        class="work"
        v-for="(w, i) in works"
        :key="w.key"
        @click="light = i"
      >
        <div class="work-image">
          <img loading="lazy" :src="w.image_url" :alt="w.caption" /><span
            class="expand"
            ><Maximize2 :size="18"
          /></span>
        </div>
        <div class="work-caption">
          <h3>{{ w.caption }}</h3>
          <span>{{ w.type }}</span>
        </div>
      </button>
    </div>
    <Lightbox
      :items="works"
      :index="light"
      @close="light = -1"
      @change="light = $event"
    />
  </section>
</template>
