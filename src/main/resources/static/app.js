'use strict';
// Kufi client: progressive, role-aware flows. API responses are never inserted as HTML.
// Authentication tokens are kept in sessionStorage, never localStorage or URL fragments.
const state = {
  auth:null, shops:[], shop:null, services:[], staff:[], reviews:[], slots:[],
  serviceId:null, staffId:null, selectedSlot:null, appointments:[], bookingFilter:'upcoming',
  ownerShops:[], ownerShop:null, ownerStaff:[], ownerServices:[], returnTo:null
};
const $ = id => document.getElementById(id);
const el = (tag,text,cls) => { const n=document.createElement(tag); if(text!==undefined)n.textContent=String(text); if(cls)n.className=cls; return n; };
const clear = target => target.replaceChildren();
let toastTimer;
function toast(message, error=false){
  const t=$('notice'); t.hidden=false; t.textContent=message; t.className='toast '+(error?'error':'success');
  window.clearTimeout(toastTimer); toastTimer=window.setTimeout(()=>{t.hidden=true;},6300);
}
async function safe(fn){try{return await fn();}catch(e){toast(e.message||'Bir hata oluştu. Lütfen tekrar dene.',true);return null;}}
async function request(method,path,data,protectedRoute=false){
  const headers={Accept:'application/json'};
  if(data!==undefined)headers['Content-Type']='application/json';
  if(protectedRoute){
    if(!state.auth?.accessToken)throw new Error('İşleme devam etmek için giriş yapmalısın.');
    headers.Authorization='Bearer '+state.auth.accessToken;
  }
  let response;
  try{response=await fetch(path,{method,headers,body:data===undefined?undefined:JSON.stringify(data),cache:'no-store'});}
  catch(e){throw new Error('Sunucuya bağlanılamadı. Spring Boot uygulamasının çalıştığından emin ol.');}
  const raw=await response.text(); let result={};
  try{if(raw)result=JSON.parse(raw);}catch(e){/* response may be text */}
  if(!response.ok){
    if(response.status===401 && protectedRoute){setAuth(null);navigate('login');throw new Error('Oturumun sona erdi. Lütfen yeniden giriş yap.');}
    const message=typeof result.message==='string'?result.message:'İşlem tamamlanamadı (HTTP '+response.status+').';
    throw new Error(message.slice(0,240));
  }
  return result;
}
function setAuth(auth){
  state.auth=auth;
  if(auth)sessionStorage.setItem('kufi_session_auth',JSON.stringify(auth));
  else{sessionStorage.removeItem('kufi_session_auth');state.ownerShop=null;state.shop=null;state.appointments=[];}
  updateHeader();
}
function updateHeader(){
  const logged=Boolean(state.auth?.accessToken);
  $('main-nav').hidden=!logged;
  $('user-chip').hidden=!logged;
  $('user-chip').textContent=logged?`${state.auth.role==='BARBER'?'İşletme':'Müşteri'} · ${state.auth.email}`:'';
  $('header-login').hidden=logged; $('header-signup').hidden=logged; $('logout').hidden=!logged;
  $('owner-nav').hidden=state.auth?.role!=='BARBER';
  document.querySelectorAll('[data-nav]').forEach(a=>a.classList.toggle('active',location.hash.includes(a.dataset.nav)));
}
function route(){return decodeURIComponent(location.hash.replace(/^#\/?/,'')).replace(/^\//,'')||'home';}
function navigate(name){const next='#/'+name;if(location.hash===next)renderRoute();else location.hash=next;}
function openView(name){
  document.querySelectorAll('.view').forEach(view=>{view.hidden=view.dataset.view!==name;});
  window.scrollTo({top:0,behavior:'auto'});
  updateHeader();
}
async function renderRoute(){
  let current=route();
  if(current==='register')current='signup';
  const publicRoutes=['home','login','signup'];
  if(!publicRoutes.includes(current)&&!state.auth){state.returnTo=current;navigate('login');return;}
  if(state.auth&&publicRoutes.includes(current)){navigate(state.auth.role==='BARBER'?'owner':'discover');return;}
  if(current==='home'){openView('home');document.title='Kufi | İyi görünmenin kolay yolu';return;}
  if(current==='login'||current==='signup'){openAuth(current);return;}
  if(current==='owner'){
    if(state.auth.role!=='BARBER'){navigate('discover');return;}
    openView('owner');document.title='İşletme paneli | Kufi';await safe(loadOwnerDashboard);return;
  }
  if(current==='bookings'){
    openView('bookings');document.title='Randevularım | Kufi';await safe(loadAppointments);return;
  }
  if(current==='discover'){
    openView('discover');document.title='Salonları keşfet | Kufi';await safe(searchShops);return;
  }
  if(/^salon\/\d+$/.test(current)){
    openView('salon');document.title='Salon detayı | Kufi';await safe(()=>openSalon(Number(current.split('/')[1])));return;
  }
  navigate(state.auth.role==='BARBER'?'owner':'discover');
}
function openAuth(kind){
  openView('auth');const signup=kind==='signup';
  $('auth-tab-login').classList.toggle('active',!signup);$('auth-tab-signup').classList.toggle('active',signup);
  $('login-form').hidden=signup;$('register-form').hidden=!signup;
  $('auth-eyebrow').textContent=signup?'HOŞ GELDİN · KUFI AİLESİ':'TEKRAR HOŞ GELDİN';
  $('auth-title').textContent=signup?'Hesabını oluşturalım.':'Hesabına giriş yap.';
  $('auth-subtitle').textContent=signup?'Birkaç adımda Kufi dünyasına katıl.':'Kaldığın yerden devam et ve randevularını yönet.';
  document.title=(signup?'Kayıt ol':'Giriş yap')+' | Kufi';
}
function withBusy(form,work){return safe(async()=>{
  const submit=form.querySelector('[type="submit"]');if(submit)submit.disabled=true;
  try{return await work();}finally{if(submit)submit.disabled=false;}
});}
function dateOffset(days){const d=new Date();d.setDate(d.getDate()+days);return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');}
function lastBookingDate(){const d=new Date();d.setMonth(d.getMonth()+3);return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');}
function localDate(iso){return new Date(iso);}
function formatDay(iso){return new Intl.DateTimeFormat('tr-TR',{day:'numeric',month:'long',year:'numeric'}).format(localDate(iso));}
function formatClock(iso){return String(iso||'').slice(11,16);}
function formatPrice(value){return new Intl.NumberFormat('tr-TR',{style:'currency',currency:'TRY',maximumFractionDigits:0}).format(Number(value)||0);}
function dateParts(iso){const d=localDate(iso);return {day:String(d.getDate()).padStart(2,'0'),month:new Intl.DateTimeFormat('tr-TR',{month:'short'}).format(d)};}
function shortTime(time){return String(time||'').slice(0,5);}
function showEmpty(place,title,detail,action,callback){
  clear(place);const card=el('div',undefined,'empty-state');card.append(el('div','✧','empty-icon'),el('h3',title),el('p',detail));
  if(action){const b=el('button',action,'btn btn-outline');b.type='button';b.addEventListener('click',callback);card.append(b);}place.append(card);
}
function loading(place,count=2){clear(place);for(let i=0;i<count;i++)place.append(el('div',undefined,'loading-shimmer'));}

/* Discovery */
async function searchShops(){
  const target=$('shop-list');loading(target,4);
  const params=new URLSearchParams();const name=$('search-name').value.trim();const district=$('search-district').value.trim();
  if(name)params.set('name',name);if(district)params.set('district',district);
  state.shops=await request('GET','/api/v1/shops'+(params.size?'?'+params.toString():''));
  drawShops();
}
function drawShops(){
  const list=$('shop-list');clear(list);
  const items=[...state.shops].sort((a,b)=>String($('shop-sort').value==='district'?a.district:a.name).localeCompare(String($('shop-sort').value==='district'?b.district:b.name),'tr'));
  $('result-count').textContent=`(${items.length})`;
  if(!items.length){showEmpty(list,'Henüz eşleşen salon yok.','Başka bir salon adı veya ilçe ile tekrar ara.','Filtreleri temizle',()=>{resetSearch();});return;}
  for(const shop of items){
    const card=el('article',undefined,'salon-card');
    const cover=el('div',undefined,'salon-cover tone-'+(Number(shop.shopId)%4+1));cover.append(el('span','KUFI PARTNER','salon-cover-label'));
    const body=el('div',undefined,'salon-card-body');body.append(el('h3',shop.name),el('div',`${shop.district} / ${shop.city}`,'salon-location'),el('p',shop.address,'salon-address'));
    const foot=el('div',undefined,'salon-card-foot');foot.append(el('span',`${shortTime(shop.openingTime)} – ${shortTime(shop.closingTime)}`,'salon-hours'));
    const button=el('button','Salonu incele ↗');button.type='button';button.addEventListener('click',()=>navigate('salon/'+shop.shopId));foot.append(button);
    body.append(foot);card.append(cover,body);list.append(card);
  }
}
function resetSearch(){ $('search-name').value='';$('search-district').value='';safe(searchShops);}

/* Salon selection, real availability and booking */
async function openSalon(id){
  // Existing search results are the source of shop metadata; fetch public list only if needed.
  let shop=state.shops.find(s=>Number(s.shopId)===id);
  if(!shop){state.shops=await request('GET','/api/v1/shops');shop=state.shops.find(s=>Number(s.shopId)===id);}
  if(!shop){toast('Bu salon artık listelenmiyor.',true);navigate('discover');return;}
  state.shop=shop; state.selectedSlot=null;
  $('selected-shop-title').textContent=shop.name;$('breadcrumb-salon').textContent=shop.name;
  $('shop-description').textContent=`⌖ ${shop.address}, ${shop.district}, ${shop.city}    ·    ◷ ${shortTime(shop.openingTime)}–${shortTime(shop.closingTime)}`;
  loading($('service-list'),2);loading($('review-list'),1);
  const [services,staff,reviews]=await Promise.all([
    request('GET',`/api/v1/shops/${id}/services`),
    request('GET',`/api/v1/shops/${id}/staff`),
    request('GET',`/api/v1/shops/${id}/reviews`)
  ]);
  state.services=services;state.staff=staff.filter(s=>s.active);state.reviews=reviews;
  state.serviceId=services.some(s=>Number(s.serviceId)===state.serviceId)?state.serviceId:services.length?Number(services[0].serviceId):null;
  state.staffId=state.staff.some(s=>Number(s.staffId)===state.staffId)?state.staffId:state.staff.length?Number(state.staff[0].staffId):null;
  renderSalonInfo();
  await safe(loadSlots);
}
function renderSalonInfo(){
  const serviceList=$('service-list'),serviceSelect=$('slot-service'),staffSelect=$('slot-staff'),reviewList=$('review-list');
  [serviceList,serviceSelect,staffSelect,reviewList].forEach(clear);
  for(const service of state.services){
    const button=el('button',undefined,'service-choice'+(Number(service.serviceId)===state.serviceId?' active':''));button.type='button';
    const left=el('span');left.append(el('strong',service.name,'service-choice-title'),el('span',`${service.durationMinutes} dakika`,'service-choice-sub'));
    const right=el('span',undefined,'service-choice-end');right.append(el('span',formatPrice(service.price),'service-choice-price'),el('span','✓','select-circle'));
    button.append(left,right);button.addEventListener('click',()=>{state.serviceId=Number(service.serviceId);serviceSelect.value=String(service.serviceId);renderSalonInfo();safe(loadSlots);});
    serviceList.append(button);
    const opt=el('option',`${service.name} · ${formatPrice(service.price)}`);opt.value=service.serviceId;serviceSelect.append(opt);
  }
  if(!state.services.length)showEmpty(serviceList,'Henüz hizmet eklenmemiş.','Salon sahibi hizmet eklediğinde burada görünecek.');
  for(const person of state.staff){const opt=el('option',person.name+(person.defaultStaff?' (Genel)':''));opt.value=person.staffId;staffSelect.append(opt);}
  serviceSelect.value=state.serviceId??'';staffSelect.value=state.staffId??'';
  if(!state.staff.length)staffSelect.append(el('option','Aktif uzman bulunmuyor'));
  if(!state.reviews.length)showEmpty(reviewList,'Henüz değerlendirme yok.','İlk tamamlanan ziyaretten sonra yorumlar burada görünür.');
  for(const review of state.reviews){const row=el('article',undefined,'review-card');row.append(el('span','★'.repeat(Math.max(0,Math.min(5,Number(review.stars)||0))),'review-stars'),el('p',review.comment||'Yorum metni bulunmuyor.'));reviewList.append(row);}
  resetBookingSummary();
}
function resetBookingSummary(){state.selectedSlot=null;$('booking-summary').hidden=true;document.querySelectorAll('.slot-button').forEach(b=>b.classList.remove('active'));}
async function loadSlots(){
  if(!state.shop)return;
  const serviceId=Number($('slot-service').value),staffId=Number($('slot-staff').value),date=$('slot-date').value;
  state.serviceId=serviceId||null;state.staffId=staffId||null;
  const target=$('slot-list');clear(target);resetBookingSummary();
  if(!state.serviceId||!state.staffId){target.append(el('p','Randevu için salonun hizmet ve aktif uzman tanımlaması gerekiyor.','slot-message'));$('slot-hint').textContent='Seçenek bekleniyor';return;}
  if(!date){target.append(el('p','Önce tarih seç.','slot-message'));return;}
  $('slot-hint').textContent='Saatler yükleniyor';loading(target,1);
  const path=`/api/v1/shops/${state.shop.shopId}/slots?`+new URLSearchParams({serviceId,staffId,date});
  const slots=await request('GET',path);state.slots=slots;
  clear(target);$('slot-hint').textContent=`${slots.length} uygun saat`;
  if(!slots.length){target.append(el('p','Bu tarihte müsait saat bulunamadı. Başka bir gün veya uzman seç.','slot-message'));return;}
  for(const slot of slots){
    const button=el('button',formatClock(slot.startTime),'slot-button');button.type='button';button.setAttribute('aria-label',formatClock(slot.startTime)+' için randevu saati seç');
    button.addEventListener('click',()=>{
      resetBookingSummary();state.selectedSlot=slot;button.classList.add('active');
      const service=state.services.find(s=>Number(s.serviceId)===serviceId),person=state.staff.find(s=>Number(s.staffId)===staffId);
      $('selected-slot-summary').textContent=`${formatDay(slot.startTime)} · ${formatClock(slot.startTime)} · ${person?.name||'Uzman'} · ${formatPrice(service?.price)}`;
      $('booking-summary').hidden=false;
    });target.append(button);
  }
}
async function confirmBooking(){
  if(!state.selectedSlot||!state.shop)return toast('Lütfen önce uygun bir saat seç.',true);
  if(state.auth?.role!=='CUSTOMER')return toast('Randevu oluşturmak için müşteri hesabınla giriş yapmalısın.',true);
  const button=$('confirm-booking');button.disabled=true;
  try{
    await request('POST','/api/v1/appointments',{
      shopId:state.shop.shopId,serviceId:Number(state.serviceId),staffId:Number(state.staffId),startTime:state.selectedSlot.startTime
    },true);
    toast('Randevun oluşturuldu! Randevularım sayfasına yönlendiriliyorsun.');
    navigate('bookings');
  }catch(e){toast(e.message||'Randevu oluşturulamadı.',true);await safe(loadSlots);}finally{button.disabled=false;}
}

/* Appointments and after-visit reviews */
async function loadAppointments(){
  const list=$('my-list');loading(list,2);
  state.appointments=await request('GET','/api/v1/appointments/my',undefined,true);
  $('stat-total').textContent=state.appointments.length;
  $('stat-upcoming').textContent=state.appointments.filter(a=>a.status==='CONFIRMED'&&localDate(a.startTime)>new Date()).length;
  $('stat-cancelled').textContent=state.appointments.filter(a=>a.status==='CANCELLED').length;
  drawAppointments();
}
function drawAppointments(){
  const panel=$('my-list');clear(panel);
  document.querySelectorAll('[data-booking-filter]').forEach(b=>b.classList.toggle('active',b.dataset.bookingFilter===state.bookingFilter));
  let rows=[...state.appointments].sort((a,b)=>localDate(b.startTime)-localDate(a.startTime));
  if(state.bookingFilter==='upcoming')rows=rows.filter(a=>a.status==='CONFIRMED'&&localDate(a.startTime)>new Date()).reverse();
  else if(state.bookingFilter==='history')rows=rows.filter(a=>a.status==='CANCELLED'||localDate(a.startTime)<=new Date());
  if(!rows.length){
    showEmpty(panel,state.bookingFilter==='upcoming'?'Yaklaşan randevun yok.':'Burada henüz randevu yok.','Dilersen yeni bir salon keşfederek ilk randevunu oluşturabilirsin.','Salonları keşfet',()=>navigate('discover'));return;
  }
  for(const booking of rows){
    const card=el('article',undefined,'appointment-card');const parts=dateParts(booking.startTime);
    const dateBox=el('div',undefined,'appointment-date');dateBox.append(el('span',parts.day,'day'),el('span',parts.month,'month'));
    const body=el('div');body.append(el('h3',booking.shopName),el('p',`${booking.serviceName} · ${booking.staffName||'Genel uzman'}`),el('div',`${formatDay(booking.startTime)} • ${formatClock(booking.startTime)} – ${formatClock(booking.endTime)}`,'appointment-meta'));
    body.append(el('span',booking.status==='CANCELLED'?'İptal edildi':'Onaylandı','status-pill'+(booking.status==='CANCELLED'?' cancelled':'')));
    const actions=el('div',undefined,'appointment-actions');
    const canEdit=booking.status==='CONFIRMED'&&localDate(booking.startTime)>new Date();
    if(canEdit){
      const change=el('button','Saat değiştir','btn btn-outline btn-sm');change.type='button';change.addEventListener('click',()=>showReschedule(card,booking));
      const cancel=el('button','İptal et','btn btn-quiet btn-sm');cancel.type='button';cancel.addEventListener('click',()=>safe(async()=>{
        if(!window.confirm('Bu randevuyu iptal etmek istediğinden emin misin?'))return;
        await request('PATCH',`/api/v1/appointments/${booking.appointmentId}/cancel`,undefined,true);toast('Randevu iptal edildi.');await loadAppointments();
      }));actions.append(change,cancel);
    }else if(booking.status==='CONFIRMED'&&state.auth?.role==='CUSTOMER'&&localDate(booking.endTime)<new Date()){
      const review=el('button','Değerlendir','btn btn-outline btn-sm');review.type='button';review.addEventListener('click',()=>showReview(card,booking));actions.append(review);
    }
    card.append(dateBox,body,actions);panel.append(card);
  }
}
function removeEditors(card){card.querySelectorAll('.inline-editor').forEach(el=>el.remove());}
function showReschedule(card,booking){
  removeEditors(card);const form=el('form',undefined,'inline-editor');
  const label=el('label','Yeni randevu tarihi ve saati');const input=el('input');input.type='datetime-local';input.required=true;input.value=String(booking.startTime).slice(0,16);input.min=dateOffset(0)+'T00:00';label.append(input);
  const submit=el('button','Tarihi güncelle','btn btn-primary btn-sm');submit.type='submit';
  const close=el('button','Vazgeç','btn btn-quiet btn-sm');close.type='button';close.addEventListener('click',()=>form.remove());
  form.append(label,submit,close);card.append(form);
  form.addEventListener('submit',e=>{e.preventDefault();withBusy(form,async()=>{
    if(!input.value)throw new Error('Lütfen yeni tarih ve saati seç.');
    await request('PATCH',`/api/v1/appointments/${booking.appointmentId}/reschedule`,{startTime:input.value+':00'},true);
    toast('Randevu tarihi güncellendi.');await loadAppointments();
  });});
}
function showReview(card,booking){
  removeEditors(card);const form=el('form',undefined,'inline-editor');
  const rating=el('label','Puanın');const select=el('select');select.required=true;
  for(let i=5;i>=1;i--){const option=el('option',i+' yıldız');option.value=i;select.append(option);}rating.append(select);
  const comment=el('label','Yorumun');comment.className='review-comment';const input=el('input');input.maxLength=1000;input.placeholder='Ziyaret deneyimini paylaş';input.required=true;comment.append(input);
  const submit=el('button','Yorumu gönder','btn btn-primary btn-sm');submit.type='submit';
  const close=el('button','Vazgeç','btn btn-quiet btn-sm');close.type='button';close.addEventListener('click',()=>form.remove());
  form.append(rating,comment,submit,close);card.append(form);
  form.addEventListener('submit',e=>{e.preventDefault();withBusy(form,async()=>{
    await request('POST',`/api/v1/appointments/${booking.appointmentId}/review`,{stars:Number(select.value),comment:input.value},true);
    toast('Değerlendirmen kaydedildi.');form.remove();await loadAppointments();
  });});
}

/* Private salon-owner dashboard */
async function loadOwnerDashboard(){
  const area=$('owned-shop-list');loading(area,1);
  state.ownerShops=await request('GET','/api/v1/shops/mine',undefined,true);
  $('owner-shop-count').textContent=state.ownerShops.length;
  if(state.ownerShop&&!state.ownerShops.some(s=>s.shopId===state.ownerShop.shopId))state.ownerShop=null;
  if(!state.ownerShop&&state.ownerShops.length)state.ownerShop=state.ownerShops[0];
  drawOwnedShops();
  await loadSelectedOwnerShop();
}
function drawOwnedShops(){
  const target=$('owned-shop-list');clear(target);
  if(!state.ownerShops.length){
    showEmpty(target,'Henüz salon oluşturmadın.','Sağdaki formu doldurarak ilk salonunu Kufi sistemine ekleyebilirsin.');return;
  }
  for(const shop of state.ownerShops){
    const b=el('button',undefined,'owned-shop-choice'+(state.ownerShop?.shopId===shop.shopId?' active':''));b.type='button';
    const left=el('span');left.append(el('strong',shop.name),el('small',`${shop.district} • ${shortTime(shop.openingTime)}–${shortTime(shop.closingTime)}`));
    b.append(left,el('span','↗','arrow'));b.addEventListener('click',()=>safe(async()=>{state.ownerShop=shop;drawOwnedShops();await loadSelectedOwnerShop();}));target.append(b);
  }
}
async function loadSelectedOwnerShop(){
  const shop=state.ownerShop;
  $('owner-manage').hidden=!shop;
  if(!shop){$('owner-staff-count').textContent='0';$('owner-service-count').textContent='0';return;}
  $('owner-selected-name').textContent=shop.name;
  const [staff,services]=await Promise.all([
    request('GET',`/api/v1/shops/${shop.shopId}/staff`),
    request('GET',`/api/v1/shops/${shop.shopId}/services`)
  ]);
  state.ownerStaff=staff;state.ownerServices=services;
  $('owner-staff-count').textContent=staff.filter(s=>s.active).length;
  $('owner-service-count').textContent=services.length;
  const team=$('owner-staff-list'),offers=$('owner-service-list');clear(team);clear(offers);
  if(!staff.length)team.append(el('p','Henüz uzman yok.','muted'));
  for(const member of staff){
    const row=el('div',undefined,'manage-row');const left=el('span');left.append(el('strong',member.name),el('small',member.active?'Aktif':'Pasif'));
    const toggle=el('button',member.active?'Pasifleştir':'Etkinleştir');toggle.type='button';
    toggle.addEventListener('click',()=>safe(async()=>{
      await request('PATCH',`/api/v1/shops/${shop.shopId}/staff/${member.staffId}`,{name:member.name,active:!member.active},true);
      toast('Uzman durumu güncellendi.');await loadSelectedOwnerShop();
    }));row.append(left,toggle);team.append(row);
  }
  if(!services.length)offers.append(el('p','Henüz hizmet eklenmedi.','muted'));
  for(const service of services){
    const row=el('div',undefined,'manage-row');const left=el('span');left.append(el('strong',service.name),el('small',`${service.durationMinutes} dakika · ${formatPrice(service.price)}`));row.append(left);offers.append(row);
  }
}

/* Forms and navigation */
$('login-form').addEventListener('submit',event=>{
  event.preventDefault();const form=event.currentTarget;
  withBusy(form,async()=>{
    const fd=new FormData(form);
    const auth=await request('POST','/api/v1/auth/login',{email:String(fd.get('email')).trim(),password:fd.get('password')});
    setAuth(auth);form.reset();toast('Tekrar hoş geldin!');
    const destination=state.returnTo|| (auth.role==='BARBER'?'owner':'discover');state.returnTo=null;navigate(destination);
  });
});
$('register-form').addEventListener('submit',event=>{
  event.preventDefault();const form=event.currentTarget;
  withBusy(form,async()=>{
    const fd=new FormData(form);
    if(fd.get('password')!==fd.get('passwordConfirm'))throw new Error('Şifreler birbiriyle eşleşmiyor.');
    await request('POST','/api/v1/auth/register',{
      email:String(fd.get('email')).trim(),password:fd.get('password'),phone:String(fd.get('phone')).trim(),role:fd.get('role')
    });
    const email=String(fd.get('email')).trim();form.reset();
    state.returnTo=null;$('login-form').querySelector('[name="email"]').value=email;
    toast('Hesabın oluşturuldu. Şimdi giriş yapabilirsin.');navigate('login');
  });
});
document.querySelectorAll('[data-password-toggle]').forEach(btn=>btn.addEventListener('click',()=>{
  const input=btn.parentElement.querySelector('input');const visible=input.type==='password';input.type=visible?'text':'password';btn.textContent=visible?'Gizle':'Göster';btn.setAttribute('aria-label',visible?'Şifreyi gizle':'Şifreyi göster');
}));
document.querySelectorAll('.role-choice input').forEach(input=>input.addEventListener('change',()=>{
  document.querySelectorAll('.role-choice').forEach(label=>label.classList.toggle('selected',label.querySelector('input').checked));
}));
$('logout').addEventListener('click',()=>{setAuth(null);state.returnTo=null;toast('Güvenli şekilde çıkış yaptın.');navigate('home');});
$('search-form').addEventListener('submit',event=>{event.preventDefault();safe(searchShops);});
$('reset-search').addEventListener('click',resetSearch);
$('shop-sort').addEventListener('change',drawShops);
$('slot-form').addEventListener('submit',event=>{event.preventDefault();safe(loadSlots);});
$('slot-service').addEventListener('change',()=>{state.serviceId=Number($('slot-service').value);renderSalonInfo();safe(loadSlots);});
$('slot-staff').addEventListener('change',()=>{state.staffId=Number($('slot-staff').value);safe(loadSlots);});
$('slot-date').addEventListener('change',()=>safe(loadSlots));
$('confirm-booking').addEventListener('click',()=>safe(confirmBooking));
$('reload-my').addEventListener('click',()=>safe(loadAppointments));
document.querySelectorAll('[data-booking-filter]').forEach(button=>button.addEventListener('click',()=>{state.bookingFilter=button.dataset.bookingFilter;drawAppointments();}));
$('create-shop-form').addEventListener('submit',event=>{
  event.preventDefault();const form=event.currentTarget;
  withBusy(form,async()=>{
    const fd=new FormData(form),data=Object.fromEntries(fd.entries());
    if(data.openingTime>=data.closingTime)throw new Error('Kapanış saati açılıştan sonra olmalı.');
    const shop=await request('POST','/api/v1/shops',data,true);
    toast('Salon oluşturuldu! Şimdi hizmet ve ekibini ekleyebilirsin.');
    form.reset();state.ownerShop=shop;await loadOwnerDashboard();
  });
});
$('add-staff-form').addEventListener('submit',event=>{
  event.preventDefault();const form=event.currentTarget;
  withBusy(form,async()=>{
    if(!state.ownerShop)throw new Error('Önce bir salon seçmelisin.');
    const name=String(new FormData(form).get('name')).trim();
    await request('POST',`/api/v1/shops/${state.ownerShop.shopId}/staff`,{name},true);
    toast('Uzman ekibine eklendi.');form.reset();await loadSelectedOwnerShop();
  });
});
$('add-service-form').addEventListener('submit',event=>{
  event.preventDefault();const form=event.currentTarget;
  withBusy(form,async()=>{
    if(!state.ownerShop)throw new Error('Önce bir salon seçmelisin.');
    const fd=new FormData(form);
    await request('POST',`/api/v1/shops/${state.ownerShop.shopId}/services`,{
      name:String(fd.get('name')).trim(),durationMinutes:Number(fd.get('durationMinutes')),price:Number(fd.get('price'))
    },true);
    toast('Hizmet salonuna eklendi.');form.reset();await loadSelectedOwnerShop();
  });
});
$('slot-date').min=dateOffset(0);$('slot-date').max=lastBookingDate();$('slot-date').value=dateOffset(1);
try{
  const saved=sessionStorage.getItem('kufi_session_auth');
  if(saved){const auth=JSON.parse(saved);if(auth?.accessToken&&auth?.role&&auth?.email)setAuth(auth);else sessionStorage.removeItem('kufi_session_auth');}
}catch(e){sessionStorage.removeItem('kufi_session_auth');}
window.addEventListener('hashchange',()=>{safe(renderRoute);});
if(!location.hash)location.hash='#/home';else safe(renderRoute);
