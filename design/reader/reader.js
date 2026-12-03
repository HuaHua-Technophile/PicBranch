(() => {
"use strict";
const root=document.getElementById("app"),sheet=document.getElementById("sheet"),body=document.getElementById("sheetBody");
photos.forEach(p=>{if(p.url.startsWith("photos/"))p.url="../"+p.url});
const plans=[
  '${folder} ${sep} ${file} [${page}/${total}]','[${page}/${total}] ${folder} ${sep} ${file}',
  '${file} [${page}/${total}]','[${page}/${total}] ${file}','${pathname} [${page}/${total}]',
  '${file}(${width}x${height}, ${filesize}) [${page}/${total}]',
  '${folder}${sep}${file}(${width}x${height},${filesize})[${page}/${total}]'
];
const groups=[
  {id:"earth",group:"imported",type:"本地",name:"地球观测",path:"Pictures/地球观测",items:photos.filter(p=>p.mission==="地球观测"),
   dirs:{"iss043e284951":"大陆/沙漠","iss008e13304":"大陆/山脉","iss074e0208848":"大陆/峡谷","STS066-117-014":"大陆","iss029e012564":"夜景"}},
  {id:"apollo",group:"system",type:"",name:"月面任务",path:"DCIM/月面任务",items:photos.filter(p=>p.dir.includes("11 号")),
   dirs:{}},
  {id:"orbit",group:"imported",type:"SMB",name:"轨道档案",path:"smb://nas.example/影像档案",items:photos.filter(p=>p.mission==="阿波罗计划"&&!p.dir.includes("11 号")),
   dirs:{"as17-148-22727":"阿波罗 17 号"}}
];
const alpha=document.createElement("canvas");alpha.width=168;alpha.height=104;const brush=alpha.getContext("2d");brush.scale(.4,.4);
[[140,138,"#e78c5dcc"],[209,92,"#88adcbd6"],[275,148,"#59856dbb"]].forEach(([x,y,c])=>{brush.fillStyle=c;brush.beginPath();brush.arc(x,y,75,0,Math.PI*2);brush.fill()});
groups.push({id:"alpha",group:"system",type:"",name:"透明样片",path:"Pictures/素材",dirs:{},items:[{id:"alpha",title:"三色透明叠印",file:"叠印.png",dir:"素材/透明",url:alpha.toDataURL(),date:"",width:alpha.width,height:alpha.height}]});
const defaults={home:"albums",grid:"grid",film:true,seek:false,info:false,template:plans[6],sep:">",edge:"ask",mode:"page",fit:"contain",bg:"custom",color:"#17221e",transparent:"checker",exif:true,seconds:4,loop:false,timebar:true,random:false,randomBack:"draw",slideRandom:false,transition:"slide",preset:"none",interpolation:"bilinear",negative:false,gamma:1,brightness:100,contrast:100,saturation:100,mirrorX:false,mirrorY:false,gray:false,sepia:false,red:true,green:true,blue:true,hue:0,zoom:100,anchor:"50% 50%",tap:"thirds",font:"system",workers:2,awake:false,hdr:false,fixedZoom:false,fixedAnchor:false,remember:true};
Object.assign(defaults,{showLast:true,showName:true,showPath:true,showCount:true,cropCover:true,overlayText:false});
const storageKey="picbranch-one-reader-v2.1";
let cache={};try{cache=JSON.parse(localStorage.getItem(storageKey)||localStorage.getItem("picbranch-one-reader-v2")||"{}")||{}}catch{}
const opt=Object.assign({},defaults,cache.opt||{}), history=cache.marks||{}, badges=cache.badges||{}, rotations=cache.rotations||{}, deleted=new Set(cache.deleted||[]), orders=cache.orders||{};
if(!["contain","width","height","cover","stretch"].includes(opt.fit))opt.fit="contain";
const persist=()=>{try{localStorage.setItem(storageKey,JSON.stringify({opt,marks:history,badges,rotations,orders,deleted:[...deleted]}))}catch{}};
if(cache.opt && Object.hasOwn(cache.opt,"fit") && cache.opt.fit!==opt.fit)persist();
const esc=x=>String(x??"").replace(/[&<>"']/g,c=>({"&":"&amp;","<":"&lt;",">":"&gt;",'"':"&quot;","'":"&#39;"}[c]));
const btn=(a,label,extra="",cl="quiet")=>'<button type="button" data-act="'+a+'" class="'+cl+'" '+extra+'>'+label+'</button>';
const img=(p)=>'<img src="'+esc(p.url)+'" alt="'+esc(p.title)+'" draggable="false">';
const album=()=>groups.find(g=>g.id===s.album)||groups[0], items=()=>scopePhotos(album(),s.folder,s.flat), photo=()=>items()[s.pos];
const s={page:"home",album:"earth",pos:0,chrome:false,from:"home",viewerReturn:"grid",play:false,zoom:1,rand:[],randAt:-1,randDeck:[],folder:"",flat:false,localAngle:0};
const explorerScroll=new Map();
const explorerKey=()=>JSON.stringify([s.album,s.folder,s.flat,opt.grid]);
function rememberExplorer(){if(s.page==="grid")explorerScroll.set(explorerKey(),scrollY)}
function restoreExplorer(){const key=explorerKey();requestAnimationFrame(()=>{if(s.page==="grid"&&explorerKey()===key)window.scrollTo(0,explorerScroll.get(key)||0)})}
const data=new Map(), colors=new Map(), sizes=window.sampleInfo||{}, sessions={};
let timeout=0,observer=null,single=0,liveRange=false,fontFace=null;
const tag=(o)=>{const m=history[o.id],n=m?.total??groupCount(o);return m&&badges[o.id]!==false&&n?'上次 '+Math.min(m.pos+1,n)+' / '+n:''};
const template=(fmt,d)=>fmt.replace(/\$\{(folder|file|page|total|sep|pathname|width|height|filesize)\}/g,(_,k)=>d[k]??"—");
const relativeDir=(g,p)=>g.dirs[p.id]||"";
const parentDir=dir=>dir.split("/").slice(0,-1).join("/");
function fields(p){
  const measured=data.get(p.id)||{},info=sizes[p.id]||{};
  const g=album(),dir=relativeDir(g,p);
  return {folder:dir.split("/").pop()||g.name,file:p.file,page:s.pos+1,total:items().length,sep:opt.sep,pathname:[g.path,dir,p.file].filter(Boolean).join("/"),width:measured.w||info.width||p.width,height:measured.h||info.height||p.height,filesize:info.bytes||(p.id==="alpha"?atob(p.url.split(",")[1]).length:undefined)};
}
const orderFields=[["original","原始顺序"],["name","名称"],["date","拍摄时间"],["size","大小"]];
const albumOrder=g=>orders[g.id]||{field:"original",descending:false};
function scopePhotos(g,folder,recursive){
 const images=g.items.filter(p=>{
   if(deleted.has(p.id))return false;
   const path=relativeDir(g,p);
   return recursive?(!folder||path===folder||path.startsWith(folder+"/")):path===folder;
 });
 const {field,descending}=albumOrder(g);
 const value=p=>field==="name"?p.file:field==="date"?p.date||"":sizes[p.id]?.bytes||0;
 if(field==="original")return descending?images.reverse():images;
 return images.sort((a,b)=>{
   const x=value(a),y=value(b),compared=typeof x==="number"?x-y:x.localeCompare(y,"zh-CN",{numeric:true});
   return (descending?-compared:compared)||a.file.localeCompare(b.file,"zh-CN",{numeric:true});
 });
}
function mark(){const p=photo();if(!p)return;history[s.album]={id:p.id,pos:s.pos,total:items().length,folder:s.folder,recursive:s.flat};persist()}
function showDialog(title,inside){body.innerHTML='<div class="sheet-title"><h2>'+esc(title)+'</h2>'+btn("close","×",'aria-label="关闭"',"")+'</div>'+inside;if(!sheet.open)sheet.showModal()}
function groupCount(g){return g.items.filter(p=>!deleted.has(p.id)).length}
const brand='<div class="word"><span aria-hidden="true"><svg viewBox="0 0 48 48"><path fill="none" stroke="#efd495" stroke-width="3" stroke-linecap="round" d="M13 34L31 16M21 26V16M25 22H35"/></svg></span>图枝</div>';
function mast(){return '<div class="mast">'+brand+btn("settings","设置",'aria-label="打开设置"',"gear")+'</div>'}
function switcher(key,opts){return '<div class="switch">'+opts.map(([v,n])=>btn("set",n,'data-key="'+key+'" data-val="'+v+'" aria-pressed="'+(opt[key]===v)+'"',"")).join("")+'</div>'}
function homeFields(g){
 const fields=[];
 if(opt.showName)fields.push('<strong data-field="name">'+esc(g.name)+'</strong>');
 if(opt.showPath)fields.push('<small data-field="path">'+esc([g.type,g.path].filter(Boolean).join(" · "))+'</small>');
 if(opt.showCount)fields.push('<small data-field="count">'+groupCount(g)+' 张</small>');
 const last=tag(g);
 if(opt.showLast&&last)fields.push('<small data-field="last" class="read-mark">'+esc(last.replace("上次 ","上次阅读 "))+'</small>');
 return fields.length?'<span class="album-fields">'+fields.join("")+'</span>':"";
}
function albumCard(g,tiled){
 const p=g.items.find(x=>!deleted.has(x.id)),fields=homeFields(g);
 const overlay=tiled&&opt.overlayText;
 const cover=tiled?'<span class="cover-frame">'+(p?img(p):"")+(overlay?fields:"")+'</span>':'<span class="index-mark" aria-hidden="true"></span>';
 const accessible=[g.name,opt.showPath?[g.type,g.path].filter(Boolean).join(" "):"",opt.showCount?groupCount(g)+" 张":"",opt.showLast?tag(g):""].filter(Boolean).join("，");
 return '<article data-entry="'+g.id+'" class="'+(tiled?"album":"indexitem")+(overlay?" square-overlay":"")+
   '" data-crop="'+!!opt.cropCover+'">'+btn("album",cover+(overlay?"":fields),
      'data-album="'+g.id+'" aria-label="打开'+esc(accessible)+'"',"album-main")+
      btn("album-menu","⋯",'data-album="'+g.id+'" aria-label="'+esc(g.name)+'画册选项"',"more")+'</article>';
}
function homeDisplay(){
 return section("首页字段",check("showLast","上次阅读")+check("showName","名字")+check("showPath","位置")+check("showCount","张数"),true)+
   section("封面",check("cropCover","裁剪封面")+check("overlayText","文字叠加在正方形封面"),true);
}
function renderHome(){
 const tiled=opt.home==="albums";
 const sections=[["system","系统相册"],["imported","自己导入的相册"]].map(([kind,label])=>{
   const albums=groups.filter(g=>g.group===kind);
   return '<section class="library-section" data-source-group="'+kind+'"><h2>'+label+'</h2><div class="'+
     (tiled?'albums':'indexlist')+'">'+albums.map(g=>albumCard(g,tiled)).join("")+'</div></section>';
 }).join("");
 root.innerHTML='<div class="screen home-screen">'+mast()+'<div class="heading"><div><h1>我的画册</h1><p>'+
   groups.length+' 本画册 · '+groups.reduce((a,g)=>a+groupCount(g),0)+' 张图片</p></div><div class="home-controls">'+
   switcher("home",[["albums","缩略图画册"],["locations","位置索引"]])+btn("home-display","首页显示")+'</div></div>'+
   '<div class="source-groups">'+sections+'</div><footer class="page-end">离线交互原型 · 影像样片来自 <a href="https://images.nasa.gov/">NASA 影像档案</a></footer></div>';
}
function children(g,dir){
 const files=[],folders=new Map(),prefix=dir?dir+"/":"";
 for(const p of g.items){
   if(deleted.has(p.id))continue;
   const path=relativeDir(g,p);
   if(path===dir){files.push(p);continue}
   if(!path.startsWith(prefix))continue;
   const part=path.slice(prefix.length).split("/")[0],id=prefix+part;
   if(!folders.has(id))folders.set(id,{id,name:part,cover:p,count:0});
   folders.get(id).count++;
 }
 return {files,folders:[...folders.values()].sort((a,b)=>a.name.localeCompare(b.name,"zh-CN"))};
}
function renderGrid(){
 const g=album(),asList=opt.grid==="list",files=items(),folders=s.flat?[]:children(g,s.folder).folders;
 const hierarchy=s.folder?s.folder.split("/"):[];
 const crumbs=[g.name,...hierarchy].map((part,i)=>{
   const dir=hierarchy.slice(0,i).join("/"),current=i===hierarchy.length;
   return btn("crumb",esc(part),'data-dir="'+esc(dir)+'"'+(current?' aria-current="location"':""));
 }).join('<span aria-hidden="true">/</span>');
 const fileMeta=p=>[p.date, sizes[p.id]?.bytes?Math.round(sizes[p.id].bytes/1024)+" KB":""].filter(Boolean).join(" · ");
 const relativeFolder=p=>relativeDir(g,p).slice(s.folder?s.folder.length+1:0)||"当前文件夹";
 const {field,descending}=albumOrder(g);
 const orderText=orderFields.find(([key])=>key===field)?.[1]||orderFields[0][1];
 const entryClass=asList?"listitem":"tile";
 const dirs=folders.map(d=>btn("folder",
   '<span class="folder-cover">'+img(d.cover)+'<i aria-hidden="true"></i></span><span class="entry-text"><b>'+esc(d.name)+
   '</b><small>文件夹 · '+d.count+' 张</small></span>','data-dir="'+esc(d.id)+'" aria-label="打开文件夹 '+esc(d.name)+'"',entryClass+' folder-item')).join("");
 const images=files.map(p=>btn("open",img(p)+'<span class="entry-text"><b>'+esc(p.file)+'</b>'+
   (asList&&fileMeta(p)?'<small>'+esc(fileMeta(p))+'</small>':'')+
   (s.flat?'<small class="image-folder">'+esc(relativeFolder(p))+'</small>':'')+
   '</span>','data-id="'+p.id+'" aria-label="查看 '+esc(p.file)+(s.flat?"，"+esc(relativeFolder(p)):"")+'"',entryClass+' file-item')).join("");
 const scope=g.group==="imported"?'<div class="explorer-scope" aria-label="浏览范围">'+
   btn("folder-view","按文件夹",'aria-pressed="'+!s.flat+'"')+btn("all-pictures","遍历图片",'aria-pressed="'+s.flat+'"')+'</div>':"";
 root.innerHTML='<div class="screen explorer" data-album="'+g.id+'" data-dir="'+esc(s.folder)+'" data-flat="'+s.flat+'">'+
   '<header class="explorer-bar">'+btn("back","‹",'aria-label="'+(s.flat?"返回文件夹":s.folder?"上一级":"我的画册")+'"')+
   '<h1>'+esc(hierarchy.at(-1)||g.name)+'</h1>'+btn("set",asList?"缩略图":"列表",'data-key="grid" data-val="'+(asList?"grid":"list")+'"')+
   btn("explorer-sort","排序",'aria-label="排序 '+esc(orderText)+" "+(descending?"倒序":"正序")+'"')+'</header>'+
   '<nav class="explorer-path" aria-label="目录路径">'+crumbs+'</nav>'+scope+
   '<p class="explorer-count">'+(s.flat?"含子文件夹 · ":folders.length+" 个文件夹 · ")+files.length+' 张图片</p>'+
   '<div class="'+(asList?'list':'contact')+'">'+dirs+images+'</div>'+(!folders.length&&!files.length?'<p>当前范围没有图片或文件夹。</p>':'')+'</div>';
 const path=root.querySelector(".explorer-path");
 path.scrollLeft=path.scrollWidth;
}
const row=(label,control)=>'<label class="row"><span>'+label+'</span>'+control+'</label>';
const sel=(k,label,choices)=>row(label,'<select data-opt="'+k+'">'+choices.map(([v,n])=>'<option value="'+esc(v)+'" '+(String(opt[k])===String(v)?'selected':'')+'>'+n+'</option>').join("")+'</select>');
const check=(k,label)=>row(label,'<input type="checkbox" data-opt="'+k+'" '+(opt[k]?'checked':'')+'>');
const range=(k,label,min,max,step=1)=>row(label+' <small data-value="'+k+'">'+opt[k]+'</small>','<input type="range" min="'+min+'" max="'+max+'" step="'+step+'" data-opt="'+k+'" value="'+opt[k]+'">');
const section=(label,html,open=false)=>'<details '+(open?'open':'')+'><summary>'+label+'</summary>'+html+'</details>';
const fits=[["contain","适应图"],["cover","填满并裁切"],["stretch","拉伸全屏"],["width","宽度占满"],["height","高度占满"]];
function navigation(){return check("film","底部接触印样")+check("seek","图片进度条")+sel("mode","查看方式",[["page","单页"],["vertical","竖向连续"],["horizontal","横向连续"]])+sel("fit","画面适配",fits)+sel("edge","首张／末张操作",[["none","无操作"],["ask","询问"],["wrap","转到首个／最后一个文件"],["folder","转到下一个／上一个文件夹"]])+sel("transition","切换效果",[["none","无效果"],["flip","翻转"],["fade","淡出"],["slide","滑动"]])+sel("tap","点击范围",[["thirds","左右侧翻页，中间工具"],["right","右手单手：右侧前进"],["left","左手单手：左侧前进"],["off","仅滑动翻页"]])+check("random","随机看图")+sel("randomBack","随机后退",[["draw","也随机抽取"],["history","回看随机历史"]])+check("remember","记住图片旋转")}
function slideSettings(){return range("seconds","每张停留秒数",1,30)+check("loop","循环播放")+check("timebar","显示播放进度")+check("slideRandom","幻灯片遵循随机看图")}
function metadata(){return check("info","沉浸时在图像上显示数据")+row("分隔符",'<input data-opt="sep" maxlength="8" value="'+esc(opt.sep)+'">')+'<label>格式<textarea data-opt="template">'+esc(opt.template)+'</textarea></label><p class="example" id="formatPreview"></p><div class="templates">'+plans.map((t,i)=>btn("template",esc(t),'data-num="'+i+'"',"")).join("")+'</div>'}
function previewFormat(){const node=document.getElementById("formatPreview");if(node)node.textContent=template(opt.template,{folder:"FolderName",sep:opt.sep,file:"FileName.jpg",page:2,total:10,pathname:"FolderName/FileName.jpg",width:1024,height:768,filesize:123456})}
function backgrounds(){const p=photo()||photos[0];return '<div class="swatches">'+[["custom","自定义颜色",opt.color],["auto","自动取色",colors.get(p.id)||"#91a7ad"],["blur","模糊","var(--soft)"]].map(([k,n,c])=>btn("bg",'<span class="sample '+k+'" style="background-color:'+esc(c)+';'+(k==="blur"?"--blur-image:url("+p.url+")":"")+'">'+img(p)+'</span>'+n,'data-val="'+k+'" aria-pressed="'+(opt.bg===k)+'"',"")).join("")+'</div>'+row("自定义颜色",'<input type="color" data-opt="color" value="'+esc(opt.color)+'">')+sel("transparent","透明像素背景",[["checker","网格背景"],["white","白色背景"],["black","黑色背景"],["custom","使用自定义颜色"]])}
function colorsPanel(){return sel("preset","基础滤镜",[["none","不用滤镜"],["light","减淡"],["sharp","减淡＋锐化"]])+check("negative","负片")+range("gamma","伽玛补偿",.2,3,.05)+range("brightness","亮度",0,200)+range("contrast","对比度",0,200)+range("saturation","饱和度",0,200)+range("hue","色调",-180,180)+check("mirrorX","水平翻转")+check("mirrorY","垂直翻转")+check("gray","灰度")+check("sepia","棕褐色")+check("red","红色通道")+check("green","绿色通道")+check("blue","蓝色通道")+btn("reset-color","恢复原色")}
function zoomPanel(){return check("fixedZoom","固定缩放比例")+range("zoom","固定初始缩放 %",25,300,5)+check("fixedAnchor","固定缩放位置")+sel("anchor","固定初始位置",[["0% 0%","左上"],["50% 0%","上中"],["100% 0%","右上"],["0% 50%","左中"],["50% 50%","居中"],["100% 50%","右中"],["0% 100%","左下"],["50% 100%","下中"],["100% 100%","右下"]])}
function settings(){return section("浏览与翻页",navigation(),true)+section("沉浸数据与模板",metadata())+section("幻灯片",slideSettings())+section("画面背景与透明区域",backgrounds())+section("滤镜与图片效果",colorsPanel())+section("缩放与对齐",zoomPanel())+section("系统与性能",sel("font","软件字体",[["system","系统"],["serif","衬线"],["mono","等宽"],...(fontFace?[["import","已导入字体"]]:[])])+btn("font","导入字体文件")+check("awake","阅读时保持屏幕常亮")+sel("workers","扫描工作线程",[1,2,3,4].map(n=>[n,String(n)]))+check("exif","根据 EXIF 自动旋转")+check("hdr","兼容时显示 HDR")+sel("interpolation","插值算法",[["bilinear","Bilinear 双线性"],["bicubic","Bicubic 双三次"],["lanczos","Lanczos"]])+'<p class="hint">扫描、EXIF 解码、HDR 和插值由 Android 安装版执行。此离线原型显示 SDR 样片。</p>')}
function renderSettings(){root.innerHTML='<div class="screen settings">'+mast()+'<div class="heading"><h1>设置</h1>'+btn("back","返回")+'</div>'+section("首页显示",homeDisplay())+settings()+'</div>';previewFormat()}
function updateFilter(){
 const exp=1/Math.max(.1,opt.gamma);
 document.getElementById("gammaTable").innerHTML=["R","G","B"].map(c=>'<feFunc'+c+' type="gamma" amplitude="1" exponent="'+exp+'" offset="0"/>').join("");
 document.getElementById("channelMatrix").setAttribute("values",[+opt.red,0,0,0,0,0,+opt.green,0,0,0,0,0,+opt.blue,0,0,0,0,0,1,0].join(" "));
 document.getElementById("kernel").setAttribute("kernelMatrix",opt.preset==="sharp"?"0 -1 0 -1 5 -1 0 -1 0":"0 0 0 0 1 0 0 0 0");
 return 'url(#pictureEffects) brightness('+((opt.brightness/100)*(opt.preset==="none"?1:1.19))+') contrast('+opt.contrast+'%) saturate('+opt.saturation+'%) hue-rotate('+opt.hue+'deg) grayscale('+ +opt.gray+') sepia('+ +opt.sepia+') invert('+ +opt.negative+')';
}
function imageStyle(p,n,continuous){
 const el=n.querySelector(".photo-area img");if(!el)return;
 const bg=n.querySelector(".backdrop");bg.style.backgroundColor=opt.bg==="auto"?(colors.get(p.id)||opt.color):opt.color;
 const orient=opt.remember?(rotations[p.id]||0):(sessions[p.id]||0);
 const frame=n.getBoundingClientRect();const size=data.get(p.id)||sizes[p.id]||{w:640,h:480};
 const w=size.w||size.width||640,h=size.h||size.height||480;
 const fw=frame.width||innerWidth,fh=frame.height||innerHeight;
 const swap=orient%180!==0,sw=swap?h:w,sh=swap?w:h;
 let sx=fw/sw,sy=fh/sh,scale=1;
 if(opt.fit==="width")scale=sx;else if(opt.fit==="height")scale=sy;else if(opt.fit==="cover")scale=Math.max(sx,sy);else if(opt.fit==="contain")scale=Math.min(sx,sy);
 const factor=(continuous?1:s.zoom)*(opt.fixedZoom?opt.zoom/100:1);
 el.style.width=w*(opt.fit==="stretch"?(swap?sy:sx):scale)*factor+"px";el.style.height=h*(opt.fit==="stretch"?(swap?sx:sy):scale)*factor+"px";
 el.style.maxWidth="none";el.style.maxHeight="none";el.style.transform='rotate('+orient+'deg) scale('+(opt.mirrorX?-1:1)+','+(opt.mirrorY?-1:1)+')';
 const xy=(opt.fixedAnchor?opt.anchor:"50% 50%").split(" ");const align=t=>t==="0%"?"start":t==="100%"?"end":"center";el.parentElement.style.placeItems=align(xy[1])+" "+align(xy[0]);
 el.style.filter=updateFilter();el.style.background=opt.transparent==="checker"?'repeating-conic-gradient(#babfbd 0 25%,#e4e9e6 0 50%) 0/14px 14px':opt.transparent==="custom"?opt.color:opt.transparent;
}
function prepareImg(node,p,continuous){
 const im=node.querySelector(".photo-area img");
 function ready(){if(!im.naturalWidth)return;data.set(p.id,{w:im.naturalWidth,h:im.naturalHeight});
 if(!colors.has(p.id)){try{const c=document.createElement("canvas");c.width=c.height=1;const g=c.getContext("2d");g.drawImage(im,0,0,1,1);const v=g.getImageData(0,0,1,1).data;colors.set(p.id,"rgb("+[v[0],v[1],v[2]].join(",")+")")}catch{}}
 imageStyle(p,node,continuous);const text=node.querySelector(".data-overlay");if(text){const d=fields(p);d.page=items().findIndex(q=>q.id===p.id)+1;text.textContent=template(opt.template,d)}}
 im.addEventListener("load",ready,{once:true});if(im.complete)ready();
}
function frame(p){return '<div class="frame-slide" data-frame="'+p.id+'"><div class="backdrop">'+(opt.bg==="blur"?img(p):'')+'</div><div class="photo-area">'+img(p)+'</div></div>'}
function renderViewerChrome(){
 const layer=root.querySelector(".viewer-ui"),p=photo(),arr=items();
 if(!layer||!p)return;
 const head=s.chrome?'<div class="viewer-head">'+btn("back","‹ 返回","","mini")+'<strong id="fileName">'+esc(p.file)+
   '</strong><div class="tools">'+btn("read-tools","阅读","","mini")+btn("paint","画面","","mini")+btn("hide","沉浸","","mini")+'</div></div>':
   btn("hide","工具",'aria-label="显示看图工具"',"restore-ui");
 const film=s.chrome&&opt.film?'<div class="film">'+arr.map(q=>btn("jump",img(q),'data-id="'+q.id+'" aria-label="查看 '+esc(q.file)+'" aria-current="'+(q===p)+'"',"")).join("")+'</div>':"";
 const seek=s.chrome&&opt.seek?'<label class="seekline">选图<input type="range" id="seek" min="0" max="'+(arr.length-1)+'" value="'+s.pos+'"><span id="seekCount">'+(s.pos+1)+' / '+arr.length+'</span></label>':"";
 const timebar=s.play&&opt.timebar?'<div class="playtime"><i style="animation-duration:'+opt.seconds+'s"></i></div>':"";
 const foot=s.chrome?'<div class="viewer-foot">'+btn("prev","‹ 上一张","","mini")+'<span id="pageCount">'+(s.pos+1)+' / '+arr.length+'</span>'+
   btn("next","下一张 ›","","mini")+btn("play",s.play?"暂停":"幻灯片","","mini")+btn("drop","删除","","mini")+'</div>':"";
 layer.innerHTML=head+(film||seek||timebar||foot?'<div class="viewer-bottom">'+film+seek+timebar+foot+'</div>':"");
 for(const node of root.querySelectorAll(".frame-slide")){
   let label=node.querySelector(".data-overlay");
   if(s.chrome||!opt.info){if(label)label.remove();continue}
   const i=arr.findIndex(q=>q.id===node.dataset.frame);
   if(i<0)continue;
   if(!label){label=document.createElement("span");label.className="data-overlay";node.append(label)}
   label.textContent=template(opt.template,{...fields(arr[i]),page:i+1});
 }
 const strip=layer.querySelector(".film"),current=strip?.querySelector('[aria-current="true"]');
 if(current)strip.scrollLeft=current.offsetLeft-strip.clientWidth/2+current.offsetWidth/2;
}
function renderViewer(animate=false){
 if(observer){observer.disconnect();observer=null}
 const arr=items(),p=photo();if(!p){s.page="grid";s.play=false;render();return}
 const cont=opt.mode!=="page";
 root.innerHTML='<section class="viewer"><div class="frame '+(cont?'continuous':'')+'"><div class="frames '+(cont?opt.mode:'')+'">'+
   (cont?arr:[p]).map(frame).join("")+'</div></div><div class="viewer-ui"></div></section>';
 renderViewerChrome();
 const frames=root.querySelector(".frames");const slides=[...frames.children];
 if(animate&&!cont&&opt.transition!=="none")frames.classList.add("tr-"+opt.transition);
 slides.forEach((node,i)=>prepareImg(node,cont?arr[i]:p,cont));
 if(cont){
   slides[s.pos].scrollIntoView({block:"nearest",inline:"nearest"});
   observer=new IntersectionObserver(events=>{const e=events.filter(x=>x.isIntersecting&&x.intersectionRatio>.55).at(-1);if(e&&s.page==="viewer"){const i=arr.findIndex(x=>x.id===e.target.dataset.frame);if(i>=0&&s.pos!==i){s.pos=i;mark();syncLabels()}}},{root:frames,threshold:[.55,.8]});slides.forEach(n=>observer.observe(n));
 }
}
function syncLabels(){
 const p=photo();if(!p)return;
 const count=(s.pos+1)+" / "+items().length;
 ["pageCount","seekCount","fileName","seek"].forEach(k=>{const e=document.getElementById(k);if(e){if(k==="seek")e.value=s.pos;else e.textContent=k==="fileName"?p.file:count}});
 root.querySelectorAll('.film button').forEach(b=>b.setAttribute("aria-current",String(b.dataset.id===p.id)));
}
function render(){if(observer){observer.disconnect();observer=null}document.body.style.fontFamily=opt.font==="serif"?"serif":opt.font==="mono"?"monospace":opt.font==="import"&&fontFace?"PBImported":"";if(s.page==="home")renderHome();else if(s.page==="settings")renderSettings();else if(s.page==="grid")renderGrid();else renderViewer()}
function gotoId(id,manual=false,animate=true){const i=items().findIndex(p=>p.id===id);if(i<0)return;if(manual){s.rand=[];s.randAt=-1} s.pos=i;s.zoom=1;mark();renderViewer(animate);schedule()}
function schedule(){clearTimeout(timeout);if(s.play && s.page==="viewer"&&!sheet.open)timeout=setTimeout(()=>step(1,true),opt.seconds*1000)}
function step(d,auto=false,forced=false){
 const list=items();if(!list.length)return;
 if(opt.random&&(!auto||opt.slideRandom)&&list.length>1){
  const current=photo().id, historical=!auto&&opt.randomBack==="history";
  if(s.randAt<0||s.rand[s.randAt]!==current){
    s.rand=[current];s.randAt=0;s.randDeck=list.filter(p=>p.id!==current).map(p=>p.id);
  }
  let id;
  if(historical&&d<0&&s.randAt>0)id=s.rand[--s.randAt];
  else if(historical&&d>0&&s.randAt+1<s.rand.length)id=s.rand[++s.randAt];
  else{
    if(!s.randDeck.length){
      if(auto&&!opt.loop){s.play=false;renderViewer();return}
      s.randDeck=list.filter(p=>p.id!==current).map(p=>p.id);
    }
    id=s.randDeck.splice(Math.floor(Math.random()*s.randDeck.length),1)[0];
    if(historical&&d<0){s.rand.unshift(id);s.randAt=0;if(s.rand.length>256)s.rand.pop()}
    else{s.rand.splice(s.randAt+1);s.rand.push(id);if(s.rand.length>256)s.rand.shift();s.randAt=s.rand.length-1}
  }
  gotoId(id);return;
 }
 const n=s.pos+d;
 if(n>=0&&n<list.length){gotoId(list[n].id);return}
 if(auto&&!opt.loop){s.play=false;renderViewer();return}
 if(forced||auto&&opt.loop||opt.edge==="wrap"){gotoId(list[d>0?0:list.length-1].id);return}
 if(opt.edge==="ask"){showDialog("已到画册边界",'<p>转到'+(d>0?'第一':'最后一')+'张图片？</p><div class="actions">'+btn("wrap","跳转",'data-dir="'+d+'"')+btn("close","留在此处")+'</div>')}
 if(opt.edge==="folder"){
   const folders=[...new Set(list.map(p=>relativeDir(album(),p)))],at=folders.indexOf(relativeDir(album(),photo())),target=folders[at+d];
   if(target!==undefined){const order=d>0?list:[...list].reverse();gotoId(order.find(q=>relativeDir(album(),q)===target).id)}
   else if(album().group==="system"){const albums=groups.filter(g=>g.group==="system"&&groupCount(g)>0),next=albums[albums.indexOf(album())+d];if(next){s.album=next.id;s.folder="";s.flat=false;const target=items()[d>0?0:items().length-1];gotoId(target.id,true)}}
 }
}
function openPhoto(id,returnTo="grid"){rememberExplorer();s.viewerReturn=returnTo;s.page="viewer";s.chrome=false;s.rand=[];s.randAt=-1;gotoId(id,true,false)}
function back(){if(sheet.open){sheet.close();return}clearTimeout(timeout);s.play=false;rememberExplorer();
 if(s.page==="viewer")s.page=s.viewerReturn;else if(s.page==="grid"&&s.flat)s.flat=false;
 else if(s.page==="grid"&&s.folder)s.folder=parentDir(s.folder);else if(s.page==="settings")s.page=s.from;else s.page="home";
 render();if(s.page==="grid")restoreExplorer()}
function library(g,resume=false){s.album=g.id;s.folder="";s.flat=false;s.pos=0;s.page="grid";const m=history[g.id];
 if(resume&&m){
   s.folder=m.folder||"";s.flat=g.group==="imported"&&(m.recursive??true);
   if(items().some(p=>p.id===m.id)){openPhoto(m.id,"home");return}
   s.folder="";s.flat=false;
 }
 render();restoreExplorer()
}
function albumMenu(id){const g=groups.find(x=>x.id===id),m=history[id],resumable=m&&g.items.some(p=>p.id===m.id&&!deleted.has(p.id));
 showDialog(g.name,'<div class="actions">'+btn("browse","打开资源管理器",'data-album="'+id+'"')+
   (resumable?btn("resume","继续上次阅读",'data-album="'+id+'"'):"")+
   btn("badge",badges[id]===false?"在画册显示进度":"隐藏此画册的进度",'data-album="'+id+'"')+'</div>')}
function setValue(k,value){opt[k]=value;persist();if(k==="random"){s.rand=[];s.randAt=-1} if(k==="seconds")schedule()}
function popRead(){showDialog("阅读工具",navigation()+section("沉浸数据",metadata())+section("幻灯片",slideSettings())+'<div class="actions">'+btn("play",s.play?"暂停幻灯片":"开始幻灯片")+btn("hide","沉浸看图")+'</div>');previewFormat()}
function popPaint(){showDialog("画面",backgrounds()+section("图像效果",colorsPanel(),true)+section("缩放与位置",zoomPanel())+'<div class="actions">'+btn("rotate","向右旋转 90°")+'</div>')}
function recordInput(e){const t=e.target,k=t.dataset.opt;if(!k)return;if(t.type==="range"){setValue(k,+t.value);document.querySelectorAll('[data-value="'+k+'"]').forEach(n=>n.textContent=t.value)}
 else if(t.tagName==="TEXTAREA"||k==="sep"||t.type==="color")setValue(k,t.value);else return;
 previewFormat();if(s.page==="viewer"&&sheet.open){root.querySelectorAll(".frame-slide").forEach(n=>imageStyle(items().find(p=>p.id===n.dataset.frame),n,opt.mode!=="page"))}
}
document.addEventListener("input",e=>{if(e.target.id==="seek"){document.getElementById("seekCount").textContent=(+e.target.value+1)+" / "+items().length;return}recordInput(e)});
document.addEventListener("change",e=>{const t=e.target,k=t.dataset.opt;if(t.id==="seek"){gotoId(items()[+t.value].id,true);return}if(!k)return;
 setValue(k,t.type==="checkbox"?t.checked:t.type==="range"?+t.value:t.value);previewFormat();
 if(s.page==="viewer"){if(["film","seek","info","timebar"].includes(k))renderViewerChrome();else renderViewer()}
 else if(s.page==="home")renderHome();else if(k==="font")document.body.style.fontFamily=t.value==="mono"?"monospace":t.value==="serif"?"serif":"";
});
document.addEventListener("click",e=>{const b=e.target.closest("[data-act]");if(!b)return;const a=b.dataset.act;
 if(a==="settings"){if(s.page!=="settings"){s.from=s.page;s.page="settings";render()}return}
 if(a==="back"){back();return}if(a==="close"){sheet.close();return}
 if(a==="set"){rememberExplorer();setValue(b.dataset.key,b.dataset.val);render();restoreExplorer();return}
 if(a==="album"||a==="browse"||a==="resume"){if(sheet.open)sheet.close();library(groups.find(g=>g.id===b.dataset.album),a==="resume");return}
 if(a==="home-display"){showDialog("首页显示",homeDisplay());return}
 if(a==="album-menu"){albumMenu(b.dataset.album);return}
 if(a==="badge"){badges[b.dataset.album]=badges[b.dataset.album]===false;persist();sheet.close();render();return}
 if(a==="folder"||a==="crumb"){
   rememberExplorer();
   if(a==="folder"||s.folder===b.dataset.dir)s.flat=false;
   s.folder=b.dataset.dir;render();restoreExplorer();return
 }
 if(a==="all-pictures"||a==="folder-view"){rememberExplorer();s.flat=a==="all-pictures";render();restoreExplorer();return}
 if(a==="explorer-sort"){
   const {field,descending}=albumOrder(album());
   showDialog("排序",'<div class="actions">'+orderFields.map(([key,label])=>btn("choose-order",label,'data-val="'+key+'" aria-pressed="'+(key===field)+'"')).join("")+'</div>'+
     '<div class="actions">'+btn("choose-direction","正序",'data-val="asc" aria-pressed="'+!descending+'"')+btn("choose-direction","倒序",'data-val="desc" aria-pressed="'+descending+'"')+'</div>');
   return
 }
 if(a==="choose-order"||a==="choose-direction"){
   rememberExplorer();const current=albumOrder(album());
   orders[s.album]=a==="choose-order"?{...current,field:b.dataset.val}:{...current,descending:b.dataset.val==="desc"};
   persist();sheet.close();render();restoreExplorer();return
 }
 if(a==="open"){openPhoto(b.dataset.id);return}if(a==="jump"){gotoId(b.dataset.id,true);return}
 if(a==="prev"||a==="next"){step(a==="next"?1:-1);return}
 if(a==="hide"){if(sheet.open)sheet.close();s.chrome=!s.chrome;renderViewerChrome();return}
 if(a==="read-tools"){popRead();return}if(a==="paint"){popPaint();return}
 if(a==="play"){if(sheet.open)sheet.close();s.play=!s.play;renderViewer();schedule();return}
 if(a==="wrap"){sheet.close();step(Number(b.dataset.dir),false,true);return}
 if(a==="bg"){setValue("bg",b.dataset.val);if(s.page==="viewer"){renderViewer();popPaint()}else{const opened=[...root.querySelectorAll("details")].map(x=>x.open);renderSettings();root.querySelectorAll("details").forEach((n,i)=>n.open=opened[i])}return}
 if(a==="rotate"){const id=photo().id;const store=opt.remember?rotations:sessions;store[id]=((store[id]||0)+90)%360;persist();renderViewer();return}
 if(a==="reset-color"){for(const k of ["preset","gamma","brightness","contrast","saturation","hue","negative","mirrorX","mirrorY","gray","sepia","red","green","blue"])opt[k]=defaults[k];persist();if(s.page==="viewer"){renderViewer();popPaint()}else{renderSettings();const filters=[...root.querySelectorAll('details')].find(d=>d.firstElementChild.textContent==="滤镜与图片效果");if(filters)filters.open=true}return}
 if(a==="template"){opt.template=plans[+b.dataset.num];persist();document.querySelectorAll('[data-opt="template"]').forEach(t=>t.value=opt.template);previewFormat();return}
 if(a==="font"){document.getElementById("fontFile").click();return}
 if(a==="drop"){clearTimeout(timeout);showDialog("删除这张图片？",'<p>'+esc(photo().file)+' 将从此演示画册移除。</p><div class="actions">'+btn("close","取消")+btn("delete","删除这张图片","","danger")+'</div>');return}
 if(a==="delete"){deleted.add(photo().id);delete history[s.album];s.pos=Math.min(s.pos,items().length-1);s.rand=[];s.randAt=-1;sheet.close();if(s.pos<0){s.page="grid";s.play=false}else mark();persist();render();schedule()}
});
sheet.addEventListener("close",schedule);
document.getElementById("fontFile").onchange=async e=>{const f=e.target.files[0];if(!f)return;try{const face=await new FontFace("PBImported",await f.arrayBuffer()).load();document.fonts.add(face);fontFace=face;setValue("font","import");render()}catch{showDialog("字体无法加载","<p>请选择有效的 TTF 或 OTF 字体。</p>")}};
let down=null,lastTap=0;
root.addEventListener("pointerdown",e=>{if(e.target.closest(".photo-area"))down=[e.clientX,e.clientY]});
root.addEventListener("pointercancel",()=>{down=null});
root.addEventListener("pointerup",e=>{if(!down||s.page!=="viewer")return;const start=down;down=null;const dx=e.clientX-start[0],dy=e.clientY-start[1];
 if(Math.hypot(dx,dy)>26){if(opt.mode==="page"&&Math.abs(dx)>Math.abs(dy))step(dx<0?1:-1);return}
 const now=performance.now();if(now-lastTap<300){clearTimeout(single);lastTap=0;s.zoom=s.zoom>1?1:2.5;renderViewer();return}lastTap=now;
 const frame=e.target.closest(".frame-slide");if(!frame)return;const box=frame.getBoundingClientRect(),x=(e.clientX-box.left)/box.width;
 single=setTimeout(()=>{if(s.page!=="viewer"||sheet.open)return;if(opt.tap==="thirds"&&x<.33)step(-1);else if(opt.tap==="thirds"&&x>.67)step(1);else if(opt.tap==="left"&&x<.62)step(1);else if(opt.tap==="left"&&x>.84)step(-1);else if(opt.tap==="right"&&x>.38)step(1);else if(opt.tap==="right"&&x<.16)step(-1);else{s.chrome=!s.chrome;renderViewerChrome()}},300);
});
document.addEventListener("keydown",e=>{if(e.target.closest("input,select,textarea")||sheet.open)return;if(e.key==="Escape")back();if(s.page==="viewer"&&(e.key==="ArrowRight"||e.key==="ArrowLeft"))step(e.key==="ArrowRight"?1:-1)});
document.addEventListener("visibilitychange",()=>{if(document.hidden&&s.play){s.play=false;clearTimeout(timeout);renderViewer()}});
window.addEventListener("resize",()=>{if(s.page==="viewer")root.querySelectorAll(".frame-slide").forEach(n=>imageStyle(items().find(p=>p.id===n.dataset.frame),n,opt.mode!=="page"))});
render();
})();
