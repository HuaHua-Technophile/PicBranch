const directions = {
  gallery: ["满幅画廊","让照片先于文件名进入视野。","打开第一张，连续翻两张，再回到画墙。","封面与不等宽拼贴适合欣赏；裁切缩略图会隐藏画面边缘。"],
  folders: ["目录索引","展平子目录，同时保留每张图的来处。","找到阿波罗 11 号目录中的「地平线.jpg」，与另一张同名图核对。","路径与文件名更易辨认；文字占用部分照片空间。"],
  journal: ["拍摄手记","通过年份和日期找回一段拍摄记录。","跳到 1969 年，打开一张照片并沿当前时间顺序翻页。","时间有助于回忆；真实目录需处理缺失的拍摄日期与时区。"],
  proof: ["接触印样","把大量照片排成一张可核对序号的印样。","切换密度，按序号打开照片，再用胶片带选相邻画面。","一屏容纳更多照片；小图不适合判断对焦和细节。"],
  desk: ["双栏工作台","选图时保留预览，减少网格与大图的往返。","切到平板，连续选三张照片，核对预览与文件信息。","宽屏能同时放下清单与大图；手机采用上下布局。"]
};
const collectionTitle = source => ({all:"轨道影像集",earth:"地球观测",moon:"阿波罗计划"}[source] || "轨道影像集");
const button = (action,label,extra="",cls="") => '<button type="button" class="'+cls+'" data-action="'+action+'" '+extra+'>'+label+'</button>';
const image = p => '<img draggable="false" src="'+p.url+'" alt="'+p.title+'">';
const photoButton = (p,inside,cls="",action="open") => button(action,inside,'data-id="'+p.id+'" aria-label="'+(action==="pick"?"选中":"查看")+' '+p.title+'，'+p.dir+'"',cls);
const twoDigits = i => String(i).padStart(2,"0");
function toolsHeader(s, list, extra="") {
  return '<div class="app-trail">'+button("sources","‹ 来源")+'<span>'+collectionTitle(s.source)+'</span><small>'+list.length+' 张</small></div>'+extra;
}
function galleryGrid(s, list) {
  if(!list.length) return toolsHeader(s,list);
  const [lead,...rest]=list;
  return toolsHeader(s,list)+'<div class="scroll gallery-scroll">'+photoButton(lead,image(lead)+
    '<div class="cover-ink"><small>'+lead.dir+'</small><h3>'+lead.title+'</h3><span>查看照片 ↗</span></div>',"cover-photo")+
    '<div class="strip-heading"><h3>全部影像</h3><span>'+twoDigits(list.length)+' 帧</span></div><div class="mosaic">'+
    rest.map(p=>photoButton(p,image(p)+'<span>'+p.title+'</span>',"mosaic-photo")).join("")+'</div></div>';
}
function folderGrid(s,list) {
  const all=photos.filter(p=>s.source==="all" || (s.source==="earth"?p.mission==="地球观测":p.mission==="阿波罗计划"));
  const dirs=[...new Set(all.map(p=>p.dir))];
  const filters=["",...dirs].map(d=>button("filter",d?d.split("/").pop():"全部目录",'data-dir="'+d+'" aria-pressed="'+(s.filter===d)+'"',"dir-pill")).join("");
  return toolsHeader(s,list)+'<div class="folder-head"><h3>目录索引</h3><span>含所有子目录</span></div><div class="folder-tools">'+filters+'</div>'+
    '<div class="scroll"><div class="file-list">'+list.map(p=>photoButton(p,image(p)+'<span class="file-info"><b>'+p.file+'</b><small>'+p.dir+'</small></span><span class="file-end">›</span>',"file-row")).join("")+'</div></div>';
}
function journalGrid(s,list) {
  const years=[...new Set(list.map(p=>p.date.slice(0,4)))];
  return toolsHeader(s,list)+'<div class="journal-head"><h3>拍摄手记</h3><small>按样片档案日期</small></div><nav class="years" aria-label="跳至年份">'+
    years.map(y=>button("year",y,'data-year="'+y+'"')).join("")+'</nav><div class="scroll diary">'+
    years.map(y=>'<section><h4 data-year-heading="'+y+'">'+y+'<small>年</small></h4><div class="diary-entries">'+
      list.filter(p=>p.date.startsWith(y)).map(p=>photoButton(p,'<strong>'+p.date.slice(5).replace("-"," / ")+'</strong>'+image(p)+'<span>'+p.title+'</span>',"day-entry")).join("")+'</div></section>').join("")+'</div>';
}
function proofGrid(s,list) {
  return toolsHeader(s,list)+'<div class="proof-head"><div><small>CONTACT SHEET</small><h3>接触印样</h3></div>'+
    button("density",s.density==="compact"?"标准密度":"紧凑排列",'aria-label="切换印样密度"',"dir-pill")+'</div>'+
    '<div class="scroll"><div class="proof-grid '+(s.density==="compact"?"compact":"")+'">'+
    list.map((p,i)=>photoButton(p,image(p)+'<span><b>'+twoDigits(i+1)+'</b><small>'+p.file+'</small></span>',"proof-cell")).join("")+'</div></div>';
}
function deskGrid(s,list) {
  const p=list.find(item=>item.id===s.idx)||list[0];
  if(!p) return toolsHeader(s,list);
  return toolsHeader(s,list)+'<div class="desk-layout"><div class="desk-preview">'+photoButton(p,image(p),"desk-image")+
    '<div class="desk-caption"><div><h3>'+p.title+'</h3><small>'+p.dir+' / '+p.file+'</small></div>'+button("expand","放大 ↗")+'</div></div>'+
    '<div class="desk-list scroll"><div class="strip-heading"><h3>选片</h3><small>'+list.length+'</small></div><div class="desk-choices">'+
    list.map(item=>photoButton(item,image(item)+'<small>'+item.title+'</small>',"desk-choice"+(p.id===item.id?" chosen":""),"pick")).join("")+'</div></div></div>';
}
const grids={gallery:galleryGrid,folders:folderGrid,journal:journalGrid,proof:proofGrid,desk:deskGrid};
window.renderPrototype=function(s,list) {
  const copy=directions[s.scheme];
  ["name","intent","task","trade"].forEach((id,i)=>document.getElementById(id).textContent=copy[i]);
  document.querySelector(".stage").innerHTML = s.screen==="sources" ? sourceMarkup(s,list) :
    s.screen==="viewer" ? viewerMarkup(s,list) : grids[s.scheme](s,list);
};
document.getElementById("credits").innerHTML=photos.map(p=>'<a href="https://images.nasa.gov/details/'+encodeURIComponent(p.id)+'">'+p.title+' ↗</a>').join("");
const bench = document.querySelector(".bench");
new ResizeObserver(([entry]) => {
  bench.style.setProperty("--tablet-scale", Math.min(1, entry.contentRect.width / 760));
}).observe(bench);
