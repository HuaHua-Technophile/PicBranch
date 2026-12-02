/* Local prototype screens. The surrounding shell supplies the state and delegates data-action clicks. */
(() => {
  const esc = value => String(value ?? '').replace(/[&<>"']/g, char => ({
    '&':'&amp;', '<':'&lt;', '>':'&gt;', '"':'&quot;', "'":'&#39;'
  })[char]);
  const allPhotos = list => typeof photos !== 'undefined' && Array.isArray(photos) ? photos : list;
  const image = (p, alt = '') => p ? `<img src="${esc(p.url)}" alt="${esc(alt)}" draggable="false">` : '';
  const action = (name, label, glyph, extra = '') =>
    `<button type="button" class="ps-icon ${extra}" data-action="${name}" aria-label="${esc(label)}" title="${esc(label)}">${glyph}</button>`;
  const back = () => action('back','返回','<span aria-hidden="true">‹</span>');
  const details = s => `<button type="button" class="ps-detail-button" data-action="details" aria-label="图片信息" aria-pressed="${!!s.detail}">信息</button>`;
  const pos = (i, n) => `${i + 1} / ${n}`;
  const leaf = path => String(path || '').split(/[\\/]/).filter(Boolean).pop() || '根目录';
  const basis = [
    ['all','全部照片','全部位置'],['earth','地球观测','本地文件夹'],['moon','阿波罗计划','SMB 共享']
  ];
  function groups(list) {
    const library = allPhotos(list);
    return basis.map(([key,name,type]) => ({
      key,name,type,items:key === 'all' ? library : library.filter(p => p.mission === name)
    }));
  }
  const sourceButton = (g, className, body) => `<button type="button" class="${className}" data-action="open-source" data-source="${g.key}" aria-label="打开${g.name}，${g.items.length}张照片">${body}</button>`;
  const fullSource = g => sourceButton(g,'ps-source-all',`<strong>${g.name}</strong><span>${g.items.length} 张 <b aria-hidden="true">›</b></span>`);
  const pathCount = g => new Set(g.items.map(p => p.dir || '')).size;
  const sourceHead = title => `<header class="ps-head">${back()}<h2>${title}</h2></header>`;
  const covers = (g, n) => g.items.slice(0,n).map(p => image(p)).join('');
  function dates(g) {
    const values = g.items.map(p => String(p.date || '')).filter(Boolean).sort();
    return values.length && values[0] !== values.at(-1) ? values[0] + ' — ' + values.at(-1) : values[0] || '';
  }
  const sourceScreens = {
    gallery: ([all,...sets]) => `${sourceHead('照片来源')}<div class="ps-collections">
      ${sourceButton(all,'ps-cover-hero',`${image(all.items[0])}<span class="ps-cover-caption"><strong>全部照片</strong><small>${all.items.length} 张</small></span>`)}
      <div class="ps-cover-pair">${sets.map(g => sourceButton(g,'ps-cover-card',
        `<span class="ps-cover-frame">${image(g.items[1] || g.items[0])}</span><strong>${g.name}</strong><small>${g.type} · ${g.items.length} 张</small>`)).join('')}</div></div>`,
    folders: ([all,...sets]) => `${sourceHead('文件位置')}<div class="ps-folder-home">${fullSource(all)}
      <div class="ps-tree">${sets.map(g => sourceButton(g,'ps-folder-row',
        `<i class="ps-folder-icon" aria-hidden="true"></i><span class="ps-folder-copy"><small>${g.type}</small><strong>${g.name}</strong><span>${pathCount(g)} 个目录 · ${g.items.length} 张照片</span></span><span class="ps-tree-cover">${image(g.items[0])}</span><b aria-hidden="true">›</b>`)).join('')}</div></div>`,
    journal: ([all,...sets]) => `${sourceHead('影像手记')}<div class="ps-journal-home">${fullSource(all)}
      <div class="ps-journal-cards">${sets.map(g => sourceButton(g,'ps-journal-card',
        `<span class="ps-journal-photo">${image(g.items[2] || g.items[0])}</span><span class="ps-journal-copy"><small>档案日期 · ${esc(dates(g))}</small><strong>${g.name}</strong><span>${g.type} · ${g.items.length} 张</span></span>`)).join('')}</div></div>`,
    proof: ([all,...sets]) => `${sourceHead('底片来源')}<div class="ps-proofs">${fullSource(all)}
      ${sets.map(g => sourceButton(g,'ps-proof-roll',`<span class="ps-proof-strip">${covers(g,4)}</span><span class="ps-proof-caption"><strong>${g.name}</strong><small>${g.type} · ${g.items.length} 张</small></span>`)).join('')}</div>`,
    desk: ([all,...sets],list) => `${sourceHead('图库工作台')}<div class="ps-desk-home"><div class="ps-desk-nav">
      ${fullSource(all)}${sets.map(g => sourceButton(g,'ps-desk-source',
        `<span class="ps-desk-cover">${image(g.items[0])}</span><span><strong>${g.name}</strong><small>${g.type}</small></span><b>${g.items.length} 张</b>`)).join('')}</div>
      <div class="ps-desk-contact" aria-label="当前图片预览">${list.slice(0,6).map(p => `<button type="button" data-action="open" data-id="${esc(p.id)}" aria-label="查看${esc(p.title)}">${image(p)}<small>${esc(p.title)}</small></button>`).join('')}</div></div>`
  };

  function arrow(name, label, glyph, enabled) {
    return `<button type="button" class="ps-icon" data-action="${name}" aria-label="${label}" title="${label}" ${enabled ? '' : 'disabled'}><span aria-hidden="true">${glyph}</span></button>`;
  }
  function nav(i,list) {
    return `<nav class="ps-nav" aria-label="翻页">${arrow('prev','上一张','‹',i>0)}
      <span class="ps-counter">${pos(i,list.length)}</span>${arrow('next','下一张','›',i+1<list.length)}</nav>`;
  }
  const stage = (p,s) => `<button type="button" class="ps-stage${s.zoom?' ps-zoomed':''}" data-action="zoom" aria-label="${s.zoom?'缩小':'放大'}：${esc(p.title)}" aria-pressed="${!!s.zoom}">${image(p,p.title)}</button>`;
  const caption = p => `<div class="ps-caption"><strong>${esc(p.title)}</strong><small>${esc(p.mission)}</small></div>`;
  function metadata(p) {
    return `<dl class="ps-data">${[['文件名',p.file],['目录',p.dir || '/'],['档案日期',p.date],['任务分类',p.mission]].map(([key,value]) =>
      `<div><dt>${key}</dt><dd>${esc(value || '—')}</dd></div>`).join('')}</dl>`;
  }
  function drawer(p) {
    return `<aside class="ps-drawer" aria-label="图片信息"><div class="ps-drawer-head"><strong>图片信息</strong>${action('details','关闭信息','×')}</div>${metadata(p)}</aside>`;
  }
  const viewerHead = (text,s) => `<header class="ps-head">${back()}<h2>${esc(text)}</h2>${details(s)}</header>`;
  const photoButton = (p,current,cls,body) => `<button type="button" class="${cls}${p.id===current.id?' ps-current':''}" data-action="open" data-id="${esc(p.id)}" aria-label="查看${esc(p.title)}" ${p.id===current.id?'aria-current="true"':''}>${body}</button>`;
  const viewerScreens = {
    gallery: (s,list,p,i) => s.immersive
      ? `${stage(p,s)}<button class="ps-wake" data-action="chrome">显示控件</button>`
      : `${viewerHead(p.mission,s)}${stage(p,s)}<footer class="ps-footer"><button class="ps-detail-button" data-action="chrome">收起控件</button>${nav(i,list)}</footer>`,
    folders: (s,list,p,i) => {
      const siblings = list.filter(item => item.dir === p.dir);
      const path = String(p.dir || '/').replaceAll('\\','/').split('/').filter(Boolean);
      return `${viewerHead(p.file,s)}<div class="ps-crumb">${esc(path.join('  ›  ') || '根目录')}</div>
        <div class="ps-folder-view"><aside class="ps-side-files"><strong>${esc(leaf(p.dir))}</strong>${siblings.map(item =>
          photoButton(item,p,'ps-file-select',`${image(item)}<small>${esc(item.file)}</small>`)).join('')}</aside>${stage(p,s)}</div>
        <footer class="ps-footer">${caption(p)}${nav(i,list)}</footer>`;
    },
    journal: (s,list,p,i) => `${viewerHead(p.mission,s)}<article class="ps-entry"><div class="ps-entry-title"><time datetime="${esc(p.date)}">档案日期 · ${esc(p.date)}</time><h3>${esc(p.title)}</h3></div>
      ${stage(p,s)}<footer class="ps-footer"><small class="ps-filename">${esc(p.file)}</small>${nav(i,list)}</footer></article>`,
    proof: (s,list,p,i) => {
      const start=Math.max(0,Math.min(i-2,list.length-5));
      return `${viewerHead(p.file,s)}${stage(p,s)}<footer class="ps-proof-foot"><div class="ps-proof-status">${caption(p)}${nav(i,list)}</div>
        <nav class="ps-film" aria-label="相邻图片">${list.slice(start,start+5).map((item,n) =>
          photoButton(item,p,'ps-film-item',`${image(item)}<small>${start+n+1}</small>`)).join('')}</nav></footer>`;
    },
    desk: (s,list,p,i) => `${viewerHead('图片检查',s)}<div class="ps-inspect">${stage(p,s)}<aside class="ps-inspector${s.detail?' ps-inspector-open':''}">
      ${caption(p)}${s.detail?metadata(p):`<time datetime="${esc(p.date)}">档案日期 · ${esc(p.date)}</time>`}</aside></div><footer class="ps-footer"><span class="ps-filename">${esc(p.file)}</span>${nav(i,list)}</footer>`
  };
  window.sourceMarkup = (s,list) => {
    const scheme = Object.hasOwn(sourceScreens,s.scheme) ? s.scheme : 'gallery';
    return `<section class="ps-screen ps-sources ps-${scheme}" aria-label="照片来源">${sourceScreens[scheme](groups(list),list)}</section>`;
  };
  window.viewerMarkup = (s,list) => {
    const scheme = Object.hasOwn(viewerScreens,s.scheme) ? s.scheme : 'gallery';
    if (!list.length) return `<section class="ps-screen ps-view">${sourceHead('当前没有照片')}</section>`;
    const i = Math.max(0,list.findIndex(p => String(p.id)===String(s.idx)));
    const p = list[i];
    return `<section class="ps-screen ps-view ps-${scheme}" aria-label="图片查看器">${viewerScreens[scheme](s,list,p,i)}${s.detail&&scheme!=='desk'?drawer(p):''}</section>`;
  };
})();
