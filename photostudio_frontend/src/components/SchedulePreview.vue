<script setup>
import { computed, ref, watch } from 'vue'
import { request } from '../api'
import { clock, studioDay } from '../state'
const days = [{label:'Сегодня', offset:0},{label:'Завтра',offset:1},{label:'Послезавтра',offset:2}]
const offset=ref(1), rows=ref([]), loading=ref(true), error=ref('')
const date=computed(()=>studioDay(offset.value))
let revision=0
async function load(){
  const id=++revision, day=date.value
  loading.value=true; error.value=''
  try{
    const people=await request('/photographers')
    const results=await Promise.all(people.slice(0,3).map(async p=>{
      const services=await request('/photographers/'+p.id+'/services')
      if(!services.length)return null
      const service=services[0]
      const times=await request('/photographers/'+p.id+'/availability?service_id='+service.id+'&day='+day)
      return {p,service,times:times.slice(0,3)}
    }))
    if(id===revision)rows.value=results.filter(Boolean)
  }catch(e){if(id===revision)error.value=e.message}
  finally{if(id===revision)loading.value=false}
}
watch(date,load,{immediate:true})
</script>
<template>
<section class="session-board wrap">
  <div class="board-head"><div><h2>Свободные окна</h2><small>{{ new Intl.DateTimeFormat('ru-RU',{day:'numeric',month:'long',timeZone:'UTC'}).format(new Date(date)) }} · время московское</small></div>
    <div class="day-tabs" aria-label="День съёмки"><button v-for="d in days" :key="d.offset" :aria-pressed="offset===d.offset" @click="offset=d.offset">{{ d.label }}</button></div>
  </div>
  <p v-if="loading" role="status">Проверяем расписание…</p>
  <p v-else-if="error" role="alert">{{ error }} <button @click="load">Повторить</button></p>
  <div v-else class="availability-list"><article v-for="r in rows" :key="r.p.id">
    <img v-if="r.p.cover_url" :src="r.p.cover_url" alt="" loading="lazy"/>
    <div><RouterLink :to="'/p/'+r.p.id">{{ r.p.full_name }}</RouterLink><small>{{ r.service.title }} · {{ r.service.duration_minutes }} мин</small></div>
    <div class="slot-links"><RouterLink v-for="time in r.times" :key="time" :to="{path:'/p/'+r.p.id,query:{service:r.service.id, day:date,time},hash:'#book'}">{{clock(time)}}</RouterLink><span v-if="!r.times.length">Свободных окон нет</span></div>
  </article><p v-if="!rows.length">Пока нет съёмок для записи.</p></div>
</section></template>
