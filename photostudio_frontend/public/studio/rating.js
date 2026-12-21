class StudioRating extends HTMLElement {
  static get observedAttributes(){return ['artist']}
  connectedCallback(){this.load()}
  attributeChangedCallback(){if(this.isConnected)this.load()}
  async load(){
    const id=this.getAttribute('artist')
    if(!id)return
    this.replaceChildren()
    try{
      const res=await fetch('/photographers/'+encodeURIComponent(id)+'/reviews')
      if(!res.ok)throw Error()
      const data=await res.json()
      if(this.getAttribute('artist')!==id)return
      const details=document.createElement('details'), title=document.createElement('summary')
      title.textContent=data.count?'★ '+data.average+' / 5 · Отзывы ('+data.count+')':'Отзывы о фотографе · пока нет оценок'
      details.append(title)
      for(const row of data.reviews){const p=document.createElement('p');p.textContent=row.author+' · '+row.score+'/5 — '+row.text;details.append(p)}
      this.append(details)
    }catch{this.textContent='Не удалось загрузить отзывы.'}
  }
}
customElements.define('studio-rating',StudioRating)
