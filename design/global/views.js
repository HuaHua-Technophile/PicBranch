'use strict';
const GlobalDesign = (() => {
  const schemes = {
    roam: ['漫游', '底部导航', '在画册与全部图片之间切换，打开一张照片，再返回原来的位置。'],
    archive: ['档案馆', '主抽屉', '从抽屉进入阿波罗档案，按目录辨认两张同名的地平线照片。'],
    studio: ['校片台', '双工作区', '连续选三张照片，切到平板观察选片与检查区如何同步。'],
    shelf: ['画册架', '来源中心', '先选择一个来源，检查其目录索引，再连续浏览其中的照片。'],
    tasks: ['看片进度', '任务面板', '打开逐张检查，确认两张照片后返回首页继续任务。']
  };
  const options = {
    homeStyle: {cover:'画册封面', index:'目录索引'},
    layout: {grid:'缩略图网格', list:'文件列表'},
    viewer: {immersive:'沉浸', proof:'印样', progress:'进度条'},
    single: {zones:'两侧翻页，中央显隐', chrome:'显隐工具栏', next:'下一张', prev:'上一张', zoom:'切换放大', none:'无操作'},
    double: {zoom:'切换放大', zones:'两侧翻页，中央显隐', chrome:'显隐工具栏', next:'下一张', prev:'上一张', none:'无操作'},
    fit: {contain:'适应窗口', width:'适应宽度', height:'适应高度', cover:'裁切填满', stretch:'拉伸铺满', actual:'原始尺寸'},
    orientation: {auto:'跟随设备',portrait:'固定竖屏',landscape:'固定横屏'},
    memory: {photo:'按图记忆', all:'全局沿用', off:'离开后复位'},
    theme: {system:'跟随系统', light:'亮色', dark:'纯黑'}
  };
  const labels = {all:'全部影像', earth:'地球观测', moon:'阿波罗计划'};
  const catalogs = photos.map(p => ({...p, url:p.url.startsWith('data:') ? p.url : '../' + p.url}));
  const duplicateFiles = new Set(catalogs.filter(p => catalogs.some(other => p.id !== other.id && p.file === other.file)).map(p => p.file));
  const esc = text => String(text ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const listFor = (source, dir = '', task = '') => catalogs.filter(p =>
    (source === 'all' || p.mission === labels[source]) && (!dir || p.dir === dir || p.dir.startsWith(dir + '/')) &&
    (task !== 'dupes' || duplicateFiles.has(p.file)));
  const img = (p, cls = '') => `<img class="${cls}" src="${esc(p.url)}" alt="${esc(p.title)}" draggable="false" data-photo="${p.id}">`;
  function button(action, content, css = '', data = '', label = '') {
    return `<button type="button" class="${css}" data-action="${action}" ${data} ${label ? 'aria-label="' + esc(label) + '"' : ''}>${content}</button>`;
  }
  const attr = (key, value) => `data-${key}="${esc(value)}"`;
  const meta = value => `<small>${esc(value)}</small>`;
  const number = value => String(value).padStart(2, '0');
  const shortDir = path => path.split('/').at(-1);
  const sourceFor = p => p.mission === labels.earth ? 'earth' : 'moon';
  function segment(action, field, choices, value, name) {
    return `<div class="seg" role="group" aria-label="${esc(name)}">${Object.entries(choices).map(([id,text]) =>
      button(action, esc(text), '', attr(field,id) + ` aria-pressed="${id === value}"`)).join('')}</div>`;
  }
  function heading(title, right = '') { return `<div class="section-head"><h3>${title}</h3>${right}</div>`; }
  const dirsOf = list => [...new Set(list.map(p => p.dir))];
  function dirRows(list) {
    return `<div class="dir-rows">${dirsOf(list).map(dir => {
      const group = list.filter(p => p.dir === dir);
      return button('directory', `<span class="folder-symbol" aria-hidden="true"></span><span><b>${esc(shortDir(dir))}</b>${meta(group[0].mission)}</span><em>${group.length}</em><i>›</i>`, 'dir-row', attr('dir',dir));
    }).join('')}</div>`;
  }
  function cover(key, kind) {
    const series = listFor(key);
    return button('collection', `${img(series[0])}<span><small>${key === 'earth' ? '本地画册' : 'SMB 画册'}</small><strong>${labels[key]}</strong><em>${series.length} 张照片 ↗</em></span>`,
      'album-cover ' + kind, attr('source',key));
  }
  function sourceShelf(s, compact = false) {
    if (s.p.homeStyle === 'index') return dirRows(catalogs);
    return `<div class="cover-pair ${compact?'narrow':''}">${cover('earth','earth')}${cover('moon','moon')}</div>`;
  }
  const allLink = () => button('all','查看全部  ↗','text-link');
  const settingsLink = () => button('settings','设置','text-link');
  function homeTab(s) {
    return `<section class="home-pane"><header class="home-intro"><span class="eyebrow">图枝</span><h2>我的画册</h2></header>
      ${sourceShelf(s)}${heading(s.recent.length?'最近浏览':'推荐样片',allLink())}<div class="recent-strip">${(s.recent.length ? s.recent.map(id => catalogs.find(p=>p.id===id)).filter(Boolean) : catalogs.slice(0,3)).slice(0,3).map(p=>button('recent-photo',img(p)+meta(p.title),'recent-photo',attr('id',p.id))).join('')}</div></section>`;
  }
  function archiveHome(s) {
    return `<section class="home-pane archive-pane"><header class="home-intro"><span class="eyebrow">文件浏览</span><h2>位置索引</h2></header>
      <div class="archive-summary">${button('all',`<b>全部文件</b>${meta('12 张图片 · 2 个来源')}<i>↗</i>`,'archive-all')}</div>
      ${heading(s.p.homeStyle === 'index' ? '目录' : '画册',button('menu','切换位置 ☰','text-link'))}${sourceShelf(s)}</section>`;
  }
  function shelfHome(s) {
    return `<section class="home-pane shelf-pane"><header class="home-intro"><span class="eyebrow">图枝收藏室</span><h2>画册架</h2></header>
      ${heading(s.p.homeStyle === 'cover' ? '选择影像来源' : '来源目录')}${sourceShelf(s)}${button('all','浏览两个来源的全部影像  →','wide-link')}</section>`;
  }
  function taskHome(s) {
    const last = catalogs.find(p=>p.id===s.last) || catalogs[0];
    return `<section class="home-pane task-pane"><header class="home-intro"><span class="eyebrow">图枝 · 工作记录</span><h2>看片进度</h2></header>
      ${button('resume',`${img(last)}<span>${meta(s.recent.length?'上次查看':'从第一张开始')}<strong>${esc(last.title)}</strong><em>打开照片  →</em></span>`,'resume-card')}
      ${heading('任务队列',button('settings','流程设置','text-link'))}<div class="queue-list">
      ${button('task',`<i class="q-icon">✓</i><span><b>${s.seen.length===catalogs.length?'重新检查':'逐张检查'}</b>${meta(s.seen.length+' / '+catalogs.length+' 张已确认')}</span><progress value="${s.seen.length}" max="${catalogs.length}"></progress><i>›</i>`,'queue-row',attr('task','review'))}
      ${button('task',`<i class="q-icon">≡</i><span><b>核对同名文件</b>${meta(listFor('all','','dupes').length+' 张需要辨认目录')}</span><i>›</i>`,'queue-row',attr('task','dupes'))}</div>
      ${heading('照片来源',allLink())}${sourceShelf(s,true)}</section>`;
  }
  function panelTabs(s) {
    return segment('panel','panel',{pick:'选片区',inspect:'检查区'},s.panel,'工作区');
  }
  function workspace(s,list,p) {
    return `<section class="workspace-pane"><div class="work-head"><div><span class="eyebrow">图枝 · 工作台</span><h2>校片台</h2></div>${settingsLink()}</div>
      <div class="work-sources">${s.p.homeStyle==='cover'?['earth','moon'].map(key=>button('collection',img(listFor(key)[0])+'<b>'+labels[key]+'</b>','source-pill',attr('source',key))).join(''):dirsOf(catalogs).map(dir=>button('directory',esc(shortDir(dir)),'source-pill directory-pill',attr('dir',dir))).join('')}</div>
      <div class="work-tools">${panelTabs(s)}${button('sources',s.p.homeStyle==='index'?'目录索引 ↗':'画册来源 ↗','text-link')}</div>
      <div class="work-split" data-panel="${s.panel}"><div class="pick-pane">
      ${heading('候选影像',meta(list.length+' 张'))}<div class="work-choices ${s.p.layout}">${list.map((item,i)=>button('pick',img(item)+`<span>${number(i+1)} · ${esc(item.title)}</span>`,
        item.id===p.id?'selected':'',attr('id',item.id)+` aria-pressed="${item.id===p.id}"`)).join('')}</div></div>
      <div class="inspect-pane">${button('open',img(p),'inspect-image',attr('id',p.id),'放大'+p.title)}<div class="inspect-data"><h3>${esc(p.title)}</h3>${meta(p.dir+' / '+p.file)}${button('open','进入查看器  ↗','primary',attr('id',p.id))}</div></div></div></section>`;
  }
  function sourcePage(s) {
    const one = s.source !== 'all';
    const list = listFor(s.source);
    return `<section class="home-pane album-pane"><header class="home-intro"><span class="eyebrow">${one ? (s.source==='moon'?'SMB 共享':'本地文件夹') : '所有位置'}</span><h2>${one?labels[s.source]:'来源'}</h2></header>
      ${one ? `<div class="source-banner">${img(list[0])}</div>${button('browse','浏览此画册 · '+list.length+' 张  →','wide-link')}${heading('画册目录')}${dirRows(list)}` : sourceShelf(s)}</section>`;
  }
  function gallery(s,list) {
    const title = s.task === 'dupes' ? '同名文件' : s.dir ? shortDir(s.dir) : labels[s.source];
    return `<section class="gallery-pane"><header class="gallery-tools"><div><span class="eyebrow">${esc(s.dir || (s.task==='dupes'?'文件核对':labels[s.source]))}</span><h2>${esc(title)}</h2></div>
      ${segment('layout','value',{grid:'网格',list:'列表'},s.p.layout,'图库布局')}</header><div class="grid-count">${list.length} 张图片</div>
      <div class="photo-group ${s.p.layout}">${list.map((p,i)=>button('open',img(p)+`<span><b>${esc(s.p.layout==='list'?p.file:p.title)}</b>${meta(p.dir)}</span><em>${number(i+1)}</em>`,
        'photo-card',attr('id',p.id),'查看 '+p.title+'，'+p.dir)).join('')}</div></section>`;
  }
  function setting(key,label,s) {
    return `<label class="setting-row"><span>${label}</span><select data-pref="${key}" aria-label="${label}">${Object.entries(options[key]).map(([id,text])=>`<option value="${id}" ${s.p[key]===id?'selected':''}>${text}</option>`).join('')}</select></label>`;
  }
  const sections={browse:'画册与图库',view:'查看与手势',color:'显示与旋转'};
  function colors(s) {
    const slider=(key,label,lo,hi,unit)=>`<label class="setting-row"><span>${label} <output data-readout="${key}">${s.p[key]}${unit}</output></span><input type="range" data-color-range="${key}" min="${lo}" max="${hi}" value="${s.p[key]}" aria-label="${label}"></label>`;
    return `<div class="tone-switches">${button('toggle-color','负片','chip',attr('color','negative')+` aria-pressed="${s.p.negative}"`)}
      ${button('toggle-color','灰度','chip',attr('color','gray')+` aria-pressed="${s.p.gray}"`)}
      ${button('reset-color','恢复原色','text-link')}</div>${slider('hue','色调',-180,180,'°')}${slider('brightness','亮度',-100,100,'%')}`;
  }
  function paneFields(group,s) {
    if(group==='browse')return setting('homeStyle','首页来源呈现',s)+setting('layout','图库布局',s)+setting('theme','外观',s);
    if(group==='view')return setting('viewer','浏览方式',s)+setting('fit','画面尺寸',s)+setting('orientation','屏幕方向',s)+setting('single','单击图片',s)+setting('double','双击图片',s);
    return colors(s)+setting('memory','旋转记忆',s);
  }
  function settingsHub(s) {
    return `<section class="home-pane settings-hub"><header class="home-intro"><span class="eyebrow">画册架</span><h2>来源与显示</h2></header>
      <div class="hub-sources">${['earth','moon'].map(key=>button('collection',img(listFor(key)[0])+ '<span>'+labels[key]+'</span>','hub-source',attr('source',key))).join('')}</div>${heading('画册偏好')}
      ${Object.entries(sections).map(([id,label])=>button('settings-section',`<b>${label}</b><i>›</i>`,'pref-link',attr('section',id))).join('')}</section>`;
  }
  function settings(s) {
    const group = s.settingSection;
    if(s.scheme==='archive' && !group){
      return `<section class="settings-pane archive-settings"><header class="home-intro"><span class="eyebrow">主抽屉 / 偏好</span><h2>设置索引</h2></header>
        ${Object.entries(sections).map(([id,label])=>button('settings-section',`<b>${label}</b><i>›</i>`,'pref-link',attr('section',id))).join('')}</section>`;
    }
    const ordered=group?[group]:s.scheme==='studio'?['color','view','browse']:s.scheme==='tasks'?['view','browse','color']:['browse','view','color'];
    const title=group?sections[group]:s.scheme==='studio'?'校片偏好':s.scheme==='tasks'?'看片流程':'浏览设置';
    const context=s.scheme==='tasks'?`<div class="task-meter"><span>逐张检查</span><progress value="${s.seen.length}" max="${catalogs.length}"></progress>${meta(s.seen.length+' / '+catalogs.length)}</div>`:
      s.scheme==='studio'?`<div class="settings-preview">${img(catalogs.find(p=>p.id===s.id)||catalogs[0],'color-sample')}<span>检查区预览</span></div>`:'';
    return `<section class="settings-pane"><header class="home-intro"><span class="eyebrow">${schemes[s.scheme][0]}${group?' / 偏好':''}</span><h2>${title}</h2></header>${context}
      ${ordered.map(section=>(group?'':heading(sections[section]))+paneFields(section,s)).join('')}</section>`;
  }
  function bottom(s) {
    if (s.scheme !== 'roam' || s.screen === 'viewer') return '';
    return `<nav class="bottom-nav" aria-label="主要目的地">${[['home','画册','▤'],['all','图片','▦'],['settings','设置','☷']].map(([a,label,icon])=>
      button(a,`<i>${icon}</i>${label}`,'',`aria-pressed="${(a==='home' && s.screen==='home') || (a==='all' && s.screen==='grid') || a===s.screen}"`)).join('')}</nav>`;
  }
  function toolbar(s) {
    if (s.screen === 'viewer') return '';
    return `<header class="app-bar">${s.scheme==='archive'?(s.screen==='home'?'':button('back','‹','icon','','返回上一层'))+button('menu','☰','icon','','打开主抽屉'):s.screen==='home'?'<span class="branch">↗</span>':button('back','‹','icon','','返回上一层')}
      <b>${schemes[s.scheme][0]}</b><span></span>${s.screen==='settings'||s.screen==='prefsHub'?button('back','完成','text-link'):s.scheme==='studio'?button('all','图库 ↗','text-link'):s.scheme==='shelf'?button('prefs-hub','来源偏好','text-link'):s.scheme==='tasks'&&s.screen!=='home'?button('settings','流程设置','text-link'):''}</header>`;
  }
  function drawer(s) {
    return `<div class="overlay"><button class="scrim" data-action="close" aria-label="关闭抽屉"></button><aside class="nav-drawer"><header>${meta('图枝')}<h2>档案馆</h2></header>
      ${button('home','位置索引','drawer-item')}${button('all','全部图片','drawer-item')}${heading('已保存来源')}
      ${['earth','moon'].map(key=>button('collection',labels[key],'drawer-item',attr('source',key))).join('')}
      ${heading('偏好')}${button('settings','浏览设置','drawer-item')}</aside></div>`;
  }
  function viewSheet(s,p) {
    return `<div class="overlay"><button class="scrim" data-action="close" aria-label="关闭显示设置"></button><aside class="sheet" role="dialog" aria-label="显示设置"><div class="section-head"><h3>显示设置</h3>${button('close','完成','text-link')}</div>
      ${setting('viewer','浏览方式',s)}${setting('fit','画面尺寸',s)}${colors(s)}
      <div class="setting-row"><span>图像旋转 · ${s.angle}°</span><div>${button('rotate','↶ 90°','chip',attr('turn','-1'),'逆时针旋转')} ${button('rotate','↷ 90°','chip',attr('turn','1'),'顺时针旋转')}</div></div>
      ${setting('memory','旋转记忆',s)}${meta(p.dir+' / '+p.file)}</aside></div>`;
  }
  function viewer(s,list,p) {
    const i=list.findIndex(it=>it.id===p.id);
    const nav = `<div class="viewer-nav">${button('prev','‹','icon',i===0?'disabled':'','上一张')}<output>${number(i+1)} / ${number(list.length)}</output>${button('next','›','icon',i===list.length-1?'disabled':'','下一张')}</div>`;
    const control = `<div class="picture-tools">${button('rotate','旋转 ↷','chip',attr('turn','1'))}${button('display','显示设置','chip')}${button('magnify',s.zoom?'缩小':'放大','chip')}</div>`;
    const film = `<div class="film">${list.map((item,n)=>button('frame',img(item)+meta(number(n+1)),'',attr('id',item.id)+` aria-pressed="${item.id===p.id}"`)).join('')}</div>`;
    const scrub = `<label class="scrubber"><span>1</span><input type="range" min="0" max="${list.length-1}" value="${i}" data-position="true" aria-label="跳到图片"><span>${list.length}</span></label>`;
    return `<section class="viewer" data-mode="${s.p.viewer}" data-chrome="${s.chrome}">
      <header>${button('back','‹','icon','','返回图库')}<div><b>${esc(p.title)}</b>${meta(p.dir)}</div>${button('chrome',s.chrome?'收起':'工具','chip','','切换查看工具')}</header>
      <div class="surface" tabindex="0" role="button" aria-label="${esc(p.title)}，单击${options.single[s.p.single]}，双击${options.double[s.p.double]}">${img(p,'view-image')}</div>
      ${s.chrome?`<footer><div class="view-caption"><div>${meta(s.p.viewer==='proof'?'接触印样':s.p.viewer==='progress'?'浏览进度':'沉浸查看')}<strong>${esc(p.file)}</strong></div>${nav}</div>
      ${s.p.viewer==='proof'?film:s.p.viewer==='progress'?scrub:''}${control}
      ${s.task==='review'?button('confirm',s.seen.includes(p.id)?'此图已确认 · 下一张':'确认并继续','confirm'):''}</footer>`:''}
      ${s.overlay==='display'?viewSheet(s,p):''}</section>`;
  }
  function render(s,list,p) {
    if (s.screen === 'viewer') return viewer(s,list,p);
    let body;
    if (s.screen === 'settings') body=settings(s);
    else if (s.screen === 'prefsHub') body=settingsHub(s);
    else if (s.screen === 'grid') body=gallery(s,list);
    else if (s.screen === 'sources' || s.screen === 'album') body=sourcePage(s);
    else if (s.scheme==='studio') body=workspace(s,list,p);
    else body=({roam:homeTab,archive:archiveHome,shelf:shelfHome,tasks:taskHome})[s.scheme](s);
    return toolbar(s)+`<div class="body-scroll">${body}</div>`+bottom(s)+(s.overlay==='menu'?drawer(s):'');
  }
  return {schemes,options,labels,catalogs,esc,listFor,sourceFor,render,number};
})();
