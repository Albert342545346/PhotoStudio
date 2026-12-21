const el=id=>document.getElementById(id)
const labels={reserved:'Новая запись', confirmed:'Подтверждена', completed:'Завершена', missed:'Пропущена'}
const dates=new Intl.DateTimeFormat('ru-RU',{day:'numeric',month:'long',year:'numeric',hour:'2-digit',minute:'2-digit',timeZone:'Europe/Moscow'})
let me, rows=[], scope='mine', busy=false
function node(tag,text,cls){
  const n=document.createElement(tag)
  if(text!==undefined)n.textContent=text
  if(cls)n.className=cls
  return n
}
function button(title,action,cls){
  const b=node('button',title,cls)
  b.type='button'; b.onclick=action
  return b
}
function login(){location.replace('/#/login?next=/account')}
async function api(path,method='GET',body){
  const response=await fetch(path,{method,headers:{Authorization:'Bearer '+(sessionStorage.token||''),'Content-Type':'application/json'},body:JSON.stringify(body)})
  if(response.status===401){sessionStorage.removeItem('token');login();throw Error('Войдите снова.')}
  const data=await response.json()
  if(!response.ok)throw Error(typeof data.detail==='string'?data.detail:'Проверьте введённые данные.')
  return data
}
async function update(b,path,method,body,message){
  if(busy)return
  busy=true
  try{
    const item=await api('/desk/bookings/'+b.id+'/'+path,method,body)
    rows=rows.map(r=>r.id===b.id?item:r); render();el('notice').textContent=message
  }catch(e){el('notice').textContent=e.message}
  finally{busy=false}
}
function reviewForm(b){
  const form=node('form'),label=node('label','Оценка съёмки '),select=node('select')
  for(let n=5;n>0;n--)select.add(new Option(n+' / 5',String(n)))
  select.dataset.title='Оценка съёмки'
  for(const option of select.options)option.dataset.detail=['','Плохо','Ниже ожиданий','Удовлетворительно','Хорошо','Отлично'][Number(option.value)]
  label.append(select)
  const note=node('textarea');note.placeholder='Что вам запомнилось?';note.required=true;note.maxLength=800;note.setAttribute('aria-label','Текст отзыва')
  const send=node('button','Опубликовать отзыв','primary');form.append(label,note,send)
  form.onsubmit=e=>{e.preventDefault();update(b,'review','POST',{score:Number(select.value),text:note.value},'Отзыв опубликован в профиле фотографа.')}
  return form
}
function conversation(booking) {
  const panel = node('details')
  panel.className = 'conversation'
  const history = node('ol')
  const notice = node('p', '', 'muted')
  notice.setAttribute('role', 'status')
  const form = node('form')
  const label = node('label', 'Сообщение участникам съёмки')
  const input = node('textarea')
  input.required = true
  input.maxLength = 1000
  label.append(input)
  const send = node('button', 'Отправить', 'primary')
  const endpoint = '/desk/bookings/' + booking.id + '/messages'
  let revision = 0
  async function refresh() {
    const current = ++revision
    try {
      const messages = await api(endpoint)
      if (current !== revision) return
      const roles = {USER:'Клиент', PHOTOGRAPHER:'Фотограф', ADMIN:'Администратор'}
      history.replaceChildren(...messages.map(message => {
        const item = node('li')
        item.append(node('strong', message.author + ' · ' + roles[message.role]),
                    node('small', dates.format(new Date(message.created_at)) + ' МСК'),
                    node('p', message.text))
        return item
      }))
      notice.textContent = messages.length ? '' : 'Здесь можно уточнить детали съёмки.'
    } catch (error) {
      if (current === revision) notice.textContent = error.message
    }
  }
  form.onsubmit = async event => {
    event.preventDefault()
    if (send.disabled) return
    send.disabled = true
    try {
      await api(endpoint, 'POST', {text: input.value})
      input.value = ''
      await refresh()
    } catch (error) { notice.textContent = error.message }
    finally { send.disabled = false }
  }
  form.append(label, send)
  panel.append(node('summary', 'Переписка по записи'), history, notice,
               button('Обновить сообщения', refresh), form)
  panel.ontoggle = () => { if (panel.open) refresh() }
  return panel
}

function card(b){
  const a=node('article'),left=node('div'),right=node('div',undefined,'right')
  left.append(node('span',labels[b.status],'pill '+b.status),node('h2',b.service_title),node('p',b.photographer_name+' · '+b.branch_name),node('p',b.address,'muted'))
  if(scope==='studio')left.append(node('p','Клиент · '+b.customer))
  right.append(node('strong',dates.format(new Date(b.starts_at))+' МСК'),node('p',b.price_rub.toLocaleString('ru-RU')+' ₽'),node('p',b.paid?'Учебная оплата получена':'Ожидает учебной оплаты','muted'))
  a.append(left,right)
  const bar=node('div',undefined,'actions')
  if(scope==='mine'&&!b.paid&&b.status!=='missed')bar.append(button('Учебная оплата',()=>update(b,'payment','POST',undefined,'Учебная оплата отмечена. Деньги не списываются.'),'primary'))
  if(scope==='studio'&&['reserved','confirmed'].includes(b.status)){
    const status=(s,title)=>button(title,()=>update(b,'status','PUT',{status:s},'Статус записи обновлён.'))
    if(b.status==='reserved')bar.append(status('confirmed','Подтвердить'))
    if(Date.parse(b.ends_at)<=Date.now())bar.append(status('completed','Съёмка состоялась'),status('missed','Клиент не пришёл'))
  }
  if(bar.children.length)a.append(bar)
  if(scope==='mine'&&b.status==='completed'&&!b.score)a.append(reviewForm(b))
  if(b.score)a.append(node('p','★ '+b.score+' / 5 · '+b.comment))
  a.append(conversation(b))
  return a
}
function render(){
  const list=rows.filter(b=>!el('filter').value||el('filter').value===b.status)
  el('cards').replaceChildren(...list.map(card))
  if(!list.length)el('cards').append(node('p',rows.length?'Записей с таким статусом нет.':'Здесь появятся забронированные съёмки.','muted'))
  el('summary').textContent='Записей: '+rows.length+' · Завершено: '+rows.filter(b=>b.status==='completed').length
}
let revision=0
async function load(next){
  const rev=++revision;scope=next;rows=[];el('cards').replaceChildren();el('notice').textContent='Загружаем записи…'
  el('title').textContent=scope==='mine'?'Мои съёмки':me.role==='ADMIN'?'Записи студии':'Моё расписание'
  for(const btn of el('tabs').children)btn.setAttribute('aria-pressed',String(btn.dataset.scope===next))
  try{const result=await api('/desk/bookings?scope='+next);if(rev!==revision)return;rows=result;el('notice').textContent='';render()}
  catch(e){if(rev===revision)el('notice').replaceChildren(e.message+' ',button('Повторить',()=>load(next)))}
}
el('exit').onclick=()=>{sessionStorage.removeItem('token');location.replace('/#/')}
el('filter').onchange=render
async function start(){
 me=await api('/auth/me');el('who').textContent=me.full_name;el('admin').hidden=me.role!=='ADMIN'
 if(me.role!=='USER')for(const [s,title] of [['studio',me.role==='ADMIN'?'Все записи':'Записи клиентов'],['mine','Личные записи']]){
   const b=button(title,()=>load(s));b.dataset.scope=s;el('tabs').append(b)
 }
 await load(me.role==='USER'?'mine':'studio')
}
start().catch(e=>{el('notice').replaceChildren(e.message+' ',button('Повторить',()=>location.reload()))})
