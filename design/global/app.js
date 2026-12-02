'use strict';
(() => {
  const {schemes,options,labels,catalogs,esc,listFor,sourceFor,render} = GlobalDesign;
  const app = document.getElementById('app');
  const key = 'picbranch.global-designs.v1';
  const query = new URLSearchParams(location.search);
  const saved = (() => { try { return JSON.parse(localStorage.getItem(key)) || {}; } catch { return {}; } })();
  const scheme = Object.hasOwn(schemes,query.get('scheme')) ? query.get('scheme') : 'roam';
  const base = {homeStyle:'cover',layout:'grid',viewer:'immersive',single:'zones',double:'zoom',fit:'contain',
    negative:false,gray:false,hue:0,brightness:0,memory:'photo',theme:'system',orientation:'auto'};
  const defaults = {roam:{},archive:{homeStyle:'index',layout:'list'},studio:{viewer:'proof'},
    shelf:{},tasks:{viewer:'progress',layout:'list'}};
  function profile(name) {
    const original = {...base,...defaults[name]};
    const raw = saved[name] || {};
    for (const field of Object.keys(options)) {
      if (Object.hasOwn(options[field],raw[field])) original[field]=raw[field];
    }
    for(const k of ['negative','gray'])original[k]=raw[k]===true;
    for(const [k,max] of [['hue',180],['brightness',100]])if(Number.isFinite(raw[k]))original[k]=Math.max(-max,Math.min(max,raw[k]));
    return original;
  }
  const known = id => catalogs.some(p => p.id===id);
  const s = {
    scheme, device:query.get('device')==='tablet'?'tablet':'phone', screen:'home', source:'all',
    dir:'', task:'', id:known(saved.last)?saved.last:catalogs[0].id, last:known(saved.last)?saved.last:catalogs[0].id,
    p:profile(scheme), angle:0, zoom:false, chrome:true, panel:'pick', overlay:'', settingSection:'',
    seen:(Array.isArray(saved.seen)?saved.seen:[]).filter(known),
    recent:(Array.isArray(saved.recent)?saved.recent:[]).filter(known),
    angles:saved.angles && typeof saved.angles==='object'?saved.angles:{}, sharedAngle:Number(saved.sharedAngle)||0
  };
  let stack=[], list=[], active, tapTimer, lastTap, pointer=null, swallowClickUntil=0;
  const offsets = new Map();
  const routes = {home:'首页',grid:'图库',settings:'设置',prefsHub:'来源与显示',sources:'来源',album:'画册',viewer:'查看器'};
  function store() {
    Object.assign(saved,{[s.scheme]:s.p,last:s.last,seen:s.seen,recent:s.recent,angles:s.angles,sharedAngle:s.sharedAngle});
    try { localStorage.setItem(key,JSON.stringify(saved)); } catch { /* Storage can be disabled for local files. */ }
  }
  function route() { return {screen:s.screen,source:s.source,dir:s.dir,task:s.task,id:s.id,panel:s.panel,settingSection:s.settingSection}; }
  function cacheKey() { return [s.scheme,s.screen,s.source,s.dir,s.task,s.p.layout,s.panel,s.settingSection].join('|'); }
  function rememberScroll() {
    const scroll=app.querySelector('.body-scroll');
    if(scroll) offsets.set(cacheKey(),scroll.scrollTop);
  }
  function cancelTap() { clearTimeout(tapTimer); lastTap=null; }
  function rememberPhoto() {
    if (!known(s.id)) return;
    s.last=s.id;
    s.recent=[s.id,...s.recent.filter(id=>id!==s.id)].slice(0,8);
    store();
  }
  function rotation(id) {
    return s.p.memory==='photo' ? Number(s.angles[id])||0 : s.p.memory==='all'?s.sharedAngle:0;
  }
  function resetView() { cancelTap(); s.zoom=false; s.chrome=s.p.viewer!=='immersive'; s.overlay=''; s.angle=rotation(s.id); }
  function push(changes) {
    rememberScroll();
    stack.push(route());
    Object.assign(s,changes);
    resetView();
    if(s.screen==='viewer') rememberPhoto();
    paint();
    historyWrite('pushState');
  }
  function routeRoot(changes={}) {
    rememberScroll();
    stack=[];
    Object.assign(s,{screen:'home',source:'all',dir:'',task:'',panel:'pick',settingSection:''},changes);
    resetView(); paint(); historyWrite('replaceState');
  }
  function back(native=false) {
    if(s.overlay){s.overlay=''; paint(); return;}
    if(!stack.length){if(s.screen!=='home')routeRoot(); return;}
    if(!native && history.state?.pbGlobal===s.scheme && history.state.depth===stack.length){history.back();return;}
    const selection=s.id;
    const prev=stack.pop();
    Object.assign(s,prev);
    if(s.screen==='grid'||(s.scheme==='studio'&&s.screen==='home'))s.id=selection;
    resetView(); paint(true); historyWrite('replaceState');
  }
  function historyWrite(method) {
    try { history[method]({pbGlobal:s.scheme,depth:stack.length,stack:stack.slice(),route:route()},''); } catch { }
  }
  window.addEventListener('popstate',e=>{
    if(e.state?.pbGlobal!==s.scheme || !Array.isArray(e.state.stack))return;
    const current=s.id, returning=s.screen==='viewer';
    rememberScroll(); stack=e.state.stack.slice(); Object.assign(s,e.state.route);
    if(returning && (s.screen==='grid'||(s.scheme==='studio'&&s.screen==='home')))s.id=current;
    resetView();paint(returning);
  });
  function jump(id) {
    if(!list.some(p=>p.id===id))return;
    const toolsVisible=s.chrome;
    s.id=id; resetView(); s.chrome=toolsVisible;
    if(s.screen==='viewer')rememberPhoto(); paint(); historyWrite('replaceState');
  }
  function step(delta) {
    const at=list.findIndex(p=>p.id===s.id);
    if(at>=0 && list[at+delta])jump(list[at+delta].id);
  }
  function openPhoto(id, extras={}) {
    if(known(id)) push({screen:'viewer',id,...extras});
  }
  function changePref(field,value) {
    if (!options[field] || !Object.hasOwn(options[field],value)) return;
    rememberScroll(); s.p[field]=value;
    if(field==='memory'){
      if(value==='photo')s.angles[s.id]=s.angle;
      if(value==='all')s.sharedAngle=s.angle;
    }
    store(); paint();
  }
  function sources() { push({screen:'sources',source:'all',dir:'',task:''}); }
  function task(which) {
    if(which==='dupes'){push({screen:'grid',source:'all',dir:'',task:'dupes'});return;}
    if(s.seen.length===catalogs.length){s.seen=[];store();}
    const next=catalogs.find(p=>!s.seen.includes(p.id))||catalogs[0];
    openPhoto(next.id,{task:'review',source:'all',dir:''});
  }
  function currentList() {
    return (s.screen==='settings' || s.screen==='sources') ? catalogs : listFor(s.source,s.dir,s.task);
  }
  function applyColors() {
    const filters=[];
    if(s.p.hue)filters.push('hue-rotate('+s.p.hue+'deg)');
    if(s.p.gray)filters.push('grayscale(1)');
    if(s.p.negative)filters.push('invert(1)');
    if(s.p.brightness)filters.push('brightness('+(1+s.p.brightness/100)+')');
    for(const image of app.querySelectorAll('.view-image,.color-sample')) image.style.filter=filters.join(' ')||'none';
  }
  function putImage() {
    const surface=app.querySelector('.surface'), image=surface?.querySelector('.view-image');
    if(!image||!image.naturalWidth||!surface.clientWidth||!surface.clientHeight) return;
    const w=image.naturalWidth,h=image.naturalHeight,vw=surface.clientWidth,vh=surface.clientHeight;
    const quarter=s.angle%180!==0, rw=quarter?h:w, rh=quarter?w:h;
    const sx=vw/rw,sy=vh/rh;
    const scale=({contain:Math.min(sx,sy),width:sx,height:sy,cover:Math.max(sx,sy),actual:1})[s.p.fit] || 1;
    const factor=s.zoom?2:1;
    image.style.width=(s.p.fit==='stretch'?(quarter?vh:vw):w*scale)*factor+'px';
    image.style.height=(s.p.fit==='stretch'?(quarter?vw:vh):h*scale)*factor+'px';
    image.style.transform=`translate(-50%,-50%) rotate(${s.angle}deg)`;
    applyColors();
  }
  const obs = typeof ResizeObserver==='function'?new ResizeObserver(putImage):null;
  function paint(reveal=false) {
    const focused=app.contains(document.activeElement)?document.activeElement:null;
    list=currentList();
    active=list.find(p=>p.id===s.id)||list[0]||catalogs[0]; s.id=active.id;
    document.body.dataset.scheme=s.scheme; document.body.dataset.device=s.device;
    app.dataset.device=s.device;app.dataset.theme=s.p.theme;app.dataset.orientation=s.p.orientation;app.dataset.scheme=s.scheme;app.dataset.screen=s.screen;
    for(const el of document.querySelectorAll('[data-scheme-choice]')) el.setAttribute('aria-pressed',String(el.dataset.schemeChoice===s.scheme));
    for(const el of document.querySelectorAll('[data-device]')) if(el.tagName==='BUTTON')el.setAttribute('aria-pressed',String(el.dataset.device===s.device));
    document.getElementById('kind').textContent=schemes[s.scheme][1];
    document.getElementById('current-name').textContent=schemes[s.scheme][0];
    document.getElementById('brief').textContent=schemes[s.scheme][2];
    document.getElementById('route').textContent=[...stack.map(r=>routes[r.screen]),routes[s.screen]].join('  ›  ');
    obs?.disconnect();app.innerHTML=render(s,list,active);applyColors();
    const body=app.querySelector('.body-scroll');
    if(body){
      body.scrollTop=offsets.get(cacheKey())||0;
      if(reveal){
        const card=[...body.querySelectorAll('[data-id]')].find(el=>el.dataset.id===s.id);
        if(card){const a=card.getBoundingClientRect(),b=body.getBoundingClientRect();
          if(a.top<b.top)body.scrollTop+=a.top-b.top;else if(a.bottom>b.bottom)body.scrollTop+=a.bottom-b.bottom;}
      }
    }
    const film=app.querySelector('.film'),chosen=film?.querySelector('[aria-pressed="true"]');
    if(chosen)film.scrollLeft=chosen.offsetLeft-film.clientWidth/2+chosen.offsetWidth/2;
    const image=app.querySelector('.view-image');
    if(image){image.addEventListener('load',putImage,{once:true});obs?.observe(image.parentElement);putImage();}
    if(focused){
      const current=[...app.querySelectorAll('button:not(:disabled),select,input')].find(el=>
        el.tagName===focused.tagName && ['action','pref','id','turn','position','hue'].every(k=>el.dataset[k]===focused.dataset[k]));
      current?.focus({preventScroll:true});
    }
  }
  function rotate(delta) {
    s.angle=(s.angle+(delta<0?-90:90)+360)%360;
    if(s.p.memory==='photo')s.angles[s.id]=s.angle;
    if(s.p.memory==='all')s.sharedAngle=s.angle;
    store();paint();
  }
  function imageAction(action,x=.5) {
    if(s.screen!=='viewer'||s.overlay)return;
    if(action==='zones')action=x<.3?'prev':x>.7?'next':'chrome';
    switch(action){
      case 'next':step(1);break;
      case 'prev':step(-1);break;
      case 'zoom':s.zoom=!s.zoom;paint();break;
      case 'chrome':s.chrome=!s.chrome;paint();break;
    }
  }
  function imageTap(event) {
    if(performance.now()<swallowClickUntil)return;
    const box=event.target.closest('.surface').getBoundingClientRect();
    const x=event.detail?(event.clientX-box.left)/box.width:.5;
    if(lastTap?.id===s.id && performance.now()-lastTap.time<340){
      cancelTap();imageAction(s.p.double,x);
    } else {
      cancelTap();lastTap={id:s.id,time:performance.now()};
      tapTimer=setTimeout(()=>{lastTap=null;imageAction(s.p.single,x);},340);
    }
  }
  document.addEventListener('click',event=>{
    const target=event.target.closest('button, .surface');
    if(!target||target.disabled)return;
    if(target.classList.contains('surface')){imageTap(event);return;}
    const d=target.dataset,a=d.action;
    if(d.schemeChoice){
      if(s.scheme===d.schemeChoice)return;
      s.scheme=d.schemeChoice;s.p=profile(s.scheme);routeRoot({id:s.last});return;
    }
    if(d.device){rememberScroll();s.device=d.device;paint();return;}
    if(!a)return;
    cancelTap();
    if(s.scheme==='roam'&&target.closest('.bottom-nav')){
      const destination={home:'home',all:'grid',settings:'settings'}[a];
      if(destination && destination!==s.screen)routeRoot({screen:destination});
      return;
    }
    switch(a){
      case 'restart':case 'home':routeRoot();break;
      case 'back':back();break;
      case 'settings':if(s.screen!=='settings')push({screen:'settings',settingSection:''});break;
      case 'prefs-hub':push({screen:'prefsHub',settingSection:''});break;
      case 'settings-section':push({screen:'settings',settingSection:d.section});break;
      case 'sources':sources();break;
      case 'menu':s.overlay='menu';paint();break;
      case 'display':s.overlay='display';paint();break;
      case 'close':s.overlay='';paint();break;
      case 'all':push({screen:'grid',source:'all',task:'',dir:''});break;
      case 'collection':push({screen:s.scheme==='shelf'?'album':'grid',source:d.source,task:'',dir:''});break;
      case 'directory':{
        const p=catalogs.find(it=>it.dir===d.dir);
        if(p)push({screen:'grid',source:sourceFor(p),dir:p.dir,task:''});
        break;
      }
      case 'browse':push({screen:'grid',dir:'',task:''});break;
      case 'open':openPhoto(d.id);break;
      case 'recent-photo':openPhoto(d.id,{source:'all',dir:'',task:''});break;
      case 'pick':rememberScroll();s.id=d.id;s.panel='inspect';paint();historyWrite('replaceState');break;
      case 'panel':rememberScroll();s.panel=d.panel;paint();break;
      case 'resume':openPhoto(s.last,{source:'all',dir:'',task:''});break;
      case 'task':task(d.task);break;
      case 'confirm':{
        if(!s.seen.includes(s.id))s.seen.push(s.id);
        store();const next=list.find(p=>!s.seen.includes(p.id));
        if(next)jump(next.id);else routeRoot();break;
      }
      case 'next':step(1);break;
      case 'prev':step(-1);break;
      case 'frame':jump(d.id);break;
      case 'chrome':imageAction('chrome');break;
      case 'magnify':imageAction('zoom');break;
      case 'layout':changePref('layout',d.value);break;
      case 'rotate':rotate(Number(d.turn));break;
      case 'toggle-color':s.p[d.color]=!s.p[d.color];store();paint();break;
      case 'reset-color':Object.assign(s.p,{negative:false,gray:false,hue:0,brightness:0});store();paint();break;
    }
  });
  app.addEventListener('change',e=>{
    if(e.target.dataset.pref)changePref(e.target.dataset.pref,e.target.value);
    if(e.target.dataset.position){const p=list[Number(e.target.value)];if(p)jump(p.id);}
    if(e.target.dataset.colorRange)store();
  });
  app.addEventListener('input',e=>{
    if(e.target.dataset.colorRange){
      const field=e.target.dataset.colorRange;
      s.p[field]=Number(e.target.value);applyColors();
      const readout=app.querySelector('[data-readout="'+field+'"]');
      if(readout)readout.textContent=s.p[field]+(field==='hue'?'°':'%');
    }
    if(e.target.dataset.position){
      const out=app.querySelector('.viewer-nav output');if(out)out.textContent=GlobalDesign.number(Number(e.target.value)+1)+' / '+GlobalDesign.number(list.length);
    }
  });
  app.addEventListener('pointerdown',e=>{
    if(e.target.closest('.surface'))pointer={id:e.pointerId,x:e.clientX,y:e.clientY};
  });
  app.addEventListener('pointerup',e=>{
    const from=pointer;pointer=null;
    if(!from||from.id!==e.pointerId||s.screen!=='viewer'||s.overlay)return;
    const dx=e.clientX-from.x,dy=e.clientY-from.y;
    if(Math.abs(dx)>44 && Math.abs(dx)>Math.abs(dy)*1.5){
      cancelTap();swallowClickUntil=performance.now()+450;step(dx<0?1:-1);
    }
  });
  app.addEventListener('pointercancel',()=>{pointer=null;});
  document.addEventListener('keydown',e=>{
    if(e.altKey||e.ctrlKey||e.metaKey||e.target.closest?.('input,textarea,select'))return;
    if(e.key==='Escape'){e.preventDefault();back();return;}
    if(s.screen==='viewer'&&!s.overlay){
      if(e.key==='ArrowRight'||e.key==='ArrowLeft'){e.preventDefault();step(e.key==='ArrowRight'?1:-1);}
      if((e.key==='Enter'||e.key===' ')&&e.target.closest?.('.surface')){e.preventDefault();imageAction(s.p.single);}
    }
  });
  window.addEventListener('resize',putImage);
  document.getElementById('plans').innerHTML=Object.entries(schemes).map(([id,scheme])=>
    `<button data-scheme-choice="${id}"><i class="diagram d-${id}" aria-hidden="true"><b></b><b></b><b></b></i><span><strong>${scheme[0]}</strong><small>${scheme[1]}</small></span></button>`).join('');
  document.getElementById('image-credits').innerHTML=catalogs.map(p=>
    `<a rel="noreferrer" href="https://images.nasa.gov/details/${encodeURIComponent(p.id)}">${esc(p.title)} ↗</a>`).join('');
  if(query.get('capture')==='1')document.body.classList.add('capture');
  const directScreen=['viewer','settings','grid'].includes(query.get('screen'));
  if(directScreen){
    historyWrite('replaceState');
    stack=[route()];s.screen=query.get('screen'); if(known(query.get('id')))s.id=query.get('id');
    if(Object.hasOwn(options.viewer,query.get('mode')))s.p.viewer=query.get('mode');
    resetView();
  }
  paint(); historyWrite(directScreen?'pushState':'replaceState');
})();
