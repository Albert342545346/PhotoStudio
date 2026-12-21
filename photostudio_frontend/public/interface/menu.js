// The native select remains the source of truth for forms and Vue's v-model.
let active = null
function openMenu(select) {
  if (active || select.disabled || select.multiple || select.size > 1) return
  const dialog = document.createElement('dialog')
  dialog.className='choice-menu'
  dialog.setAttribute('aria-label',select.dataset.title || 'Выберите вариант')
  const title=document.createElement('strong')
  title.textContent=dialog.getAttribute('aria-label')
  const head=document.createElement('div')
  head.className='choice-head'
  const close=document.createElement('button')
  close.type='button';close.textContent='×';close.setAttribute('aria-label','Закрыть')
  close.onclick=()=>dialog.close()
  head.append(title,close)
  const search=document.createElement('input')
  search.type='search';search.placeholder='Найти в списке';search.setAttribute('aria-label','Найти в списке')
  const list=document.createElement('div')
  list.className='choice-list'
  const options=[...select.options].filter(o=>!o.disabled && !o.parentElement.disabled)
  const searchable=options.length>5
  dialog.append(head)
  if(searchable)dialog.append(search)
  dialog.append(list)
  function render(){
    list.replaceChildren()
    let group=''
    for(const o of options){
      const name=o.dataset.name||o.text.trim(), detail=o.dataset.detail||'', side=o.dataset.side||''
      if(!(name+' '+detail+' '+side).toLocaleLowerCase('ru').includes(search.value.trim().toLocaleLowerCase('ru')))continue
      const groupName=o.parentElement.tagName==='OPTGROUP'?o.parentElement.label:''
      if(groupName && groupName!==group){
        const heading=document.createElement('h3');heading.textContent=groupName;list.append(heading)
      }
      group=groupName
      const row=document.createElement('button')
      row.type='button';row.className='choice-row';row.setAttribute('aria-pressed',String(o.selected))
      const label=document.createElement('span'),nameEl=document.createElement('b')
      nameEl.textContent=name;label.append(nameEl)
      if(detail){const small=document.createElement('small');small.textContent=detail;label.append(small)}
      row.append(label)
      if(side){const price=document.createElement('span');price.className='choice-side';price.textContent=side;row.append(price)}
      const mark=document.createElement('span');mark.className='choice-mark';mark.textContent=o.selected?'✓':'';row.append(mark)
      row.onclick=()=>{
        if(select.isConnected && !select.disabled && o.isConnected){
          select.selectedIndex=o.index
          select.dispatchEvent(new Event('input',{bubbles:true}))
          select.dispatchEvent(new Event('change',{bubbles:true}))
        }
        dialog.close()
      }
      list.append(row)
    }
    if(!list.querySelector('button')){const empty=document.createElement('p');empty.textContent='Нет подходящих вариантов';list.append(empty)}
  }
  render();search.oninput=render
  active=dialog;document.body.append(dialog)
  function position(){
    const r=select.getBoundingClientRect(), mobile=window.innerWidth<=580
    if(mobile)return
    const width=Math.min(Math.max(r.width,340),window.innerWidth-24)
    dialog.style.width=width+'px'
    dialog.style.left=Math.max(12,Math.min(r.left,window.innerWidth-width-12))+'px'
    const top=r.bottom+6, height=dialog.offsetHeight
    dialog.style.top=Math.max(12,Math.min(top+height<=innerHeight?top:r.top-height-6,innerHeight-height-12))+'px'
  }
  dialog.addEventListener('close',()=>{active=null;window.removeEventListener('resize',position);dialog.remove();if(select.isConnected)select.focus({preventScroll:true})},{once:true})
  dialog.addEventListener('click',e=>{const r=dialog.getBoundingClientRect();if(e.target===dialog&&(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom))dialog.close()})
  dialog.addEventListener('keydown',e=>{
    if(!['ArrowDown','ArrowUp','Home','End'].includes(e.key) || (document.activeElement===search && ['Home','End'].includes(e.key)))return
    const rows=[...list.querySelectorAll('button')]
    if(!rows.length)return
    e.preventDefault()
    let i=rows.indexOf(document.activeElement)
    if(e.key==='Home')i=0
    else if(e.key==='End')i=rows.length-1
    else i=(i+(e.key==='ArrowUp'?-1:1)+rows.length)%rows.length
    rows[i].focus()
  })
  dialog.showModal();position();window.addEventListener('resize',position)
  ;(searchable?search:list.querySelector('[aria-pressed=true]')||list.querySelector('button')||close).focus({preventScroll:true})
}
if(typeof HTMLDialogElement!=='undefined'){
  document.addEventListener('pointerdown',e=>{
    const field=e.target.closest?.('select[data-title]')
    if(field && !field.disabled && e.button===0){e.preventDefault();openMenu(field)}
  })
  document.addEventListener('keydown',e=>{
    const field=e.target.closest?.('select[data-title]')
    if(field && ['Enter',' ','ArrowDown','ArrowUp','F4'].includes(e.key)){e.preventDefault();openMenu(field)}
  })
}
