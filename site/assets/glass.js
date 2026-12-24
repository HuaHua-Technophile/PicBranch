import liquidGL from "./liquidGL.js";
import { createArtSurface } from "./art.js";
const reader = document.querySelector(".panel.with-scroll .el-scrollbar__wrap") || document.querySelector(".panel");
const reduce = matchMedia("(prefers-reduced-motion: reduce)");
const opaque = matchMedia("(prefers-reduced-transparency: reduce)");
const contrast = matchMedia("(forced-colors: active)");
const root = document.documentElement;
const surface = document.createElement("div");
const sky = document.createElement("canvas");
surface.className = "hh-sky";
surface.ariaHidden = "true";
surface.append(sky);
document.body.prepend(surface);
const artwork = createArtSurface(surface, sky);
let resolution = 2;
function positionArtwork() {
  artwork.position(reader);
}
function paintArtwork() {
  const bg = root.dataset.mode === 'oled' ? '#000' : '';
  resolution = artwork.paint(Number(root.dataset.artwork || 0), night(), root.dataset.artColor ?? '-1', bg, reduce.matches);
  positionArtwork();
}

function night() {
  const scheme = getComputedStyle(document.body).colorScheme;
  return scheme === "dark" || scheme !== "light" && root.dataset.scheme === "dark";
}
const stage = document.createElement("div");
stage.className = "hh-optics";
stage.ariaHidden = "true";
stage.inert = true;
document.body.append(stage);
// Only the fixed header gets a lens. Never track scrolling content or a
// resizable dialog with GPU geometry.
const header = document.querySelector(".masthead");
const proxy = document.createElement("span");
proxy.className = "hh-lens";
let lens;
let revision = 0;
let frame = 0;
function align() {
  frame = 0;
  positionArtwork();
  if (!stage.contains(proxy)) return;
  const r = header.getBoundingClientRect();
  Object.assign(proxy.style, {
    left: r.x + "px", top: r.y + "px", width: r.width + "px", height: r.height + "px",
    borderRadius: getComputedStyle(header).borderTopLeftRadius
  });
  lens?.updateMetrics?.();
}
function schedule() {
  if (!frame) frame = requestAnimationFrame(align);
}
function clearOptics() {
  root.dataset.optics = "frost";
  lens?.destroy();
  lens = undefined;
  stage.replaceChildren();
}
function refresh() {
  const ticket = ++revision;
  clearOptics();
  function failed() {
    if (ticket !== revision) return;
    ++revision;
    clearOptics();
  }
  paintArtwork();
  if (root.dataset.mode === "oled" || !header || reduce.matches || opaque.matches || contrast.matches || document.hidden) return;
  try {
    const dim = night();
    stage.dataset.tone = dim ? "dark" : "light";
    const tint = dim ? "rgba(0, 0, 0, 0.32)" : "rgba(255, 255, 255, 0.32)";
    stage.append(proxy);
    align();
    const created = liquidGL({
      target: ".hh-optics > .hh-lens",
      snapshot: ".hh-sky",
      zIndex: 1,
      resolution,
      aberration: 0,
      refraction: 0.008,
      bevelDepth: 0.08,
      bevelWidth: 0.15,
      frost: 4,
      specular: true,
      shadow: true,
      magnify: 1.15,
      reveal: "none",
      tilt: false,
      interaction: "none",
      draggable: false,
      helper: false,
      tint,
      on: { init() {
        if (ticket === revision) root.dataset.optics = "liquid";
      } }
    });
    lens = Array.isArray(created) ? created[0] : created;
    if (!lens?.renderer || !stage.querySelector("canvas")) return failed();
    const renderer = lens.renderer;
    renderer.canvas.addEventListener("webglcontextlost", failed, {once:true});
    renderer._backendReady?.then(ok => { if (!ok) failed(); }).catch(failed);
    schedule();
  } catch {
    failed();
  }
}
const observer = new ResizeObserver(schedule);
if (header) observer.observe(header);
const extent = new ResizeObserver(positionArtwork);
if (reader) for (const child of reader.children) extent.observe(child);
if (reader) {
  document.addEventListener("scroll", (event) => {
    if (event.target === reader) positionArtwork();
  }, { passive: true, capture: true });
  document.addEventListener("wheel", (event) => {
    if (!reader || event.ctrlKey || event.shiftKey || event.defaultPrevented || !(event.target instanceof Element)) return;
    if (!event.target.closest(".masthead") || event.target.closest("input,select,dialog,.menu")) return;
    const unit = event.deltaMode === 1 ? 16 : event.deltaMode === 2 ? reader.clientHeight : 1;
    reader.scrollTop += event.deltaY * unit;
  }, { passive: true });
  document.addEventListener("keydown", (event) => {
    if (!reader || event.target !== document.body || event.ctrlKey || event.altKey || event.metaKey) return;
    const page = reader.clientHeight * 0.9;
    const steps = {
      PageUp: -page,
      PageDown: page,
      " ": event.shiftKey ? -page : page,
      Home: -reader.scrollHeight,
      End: reader.scrollHeight,
      ArrowDown: 40,
      ArrowUp: -40
    };
    if (Object.hasOwn(steps, event.key)) {
      event.preventDefault();
      reader.scrollTop += steps[event.key];
    }
  });
}
window.addEventListener("pageshow", schedule);
document.fonts.ready.then(schedule);
document.addEventListener("animationend", schedule);
let settle;
function renew() {
  clearTimeout(settle);
  settle = setTimeout(refresh, 180);
}
window.addEventListener("resize", () => {
  artwork.layout();
  positionArtwork();
  renew();
});
document.addEventListener("visibilitychange", renew);
function changeTheme() {
  clearTimeout(settle);
  refresh();
}
new MutationObserver(changeTheme).observe(root, { attributes: true, attributeFilter: ["data-mode", "data-scheme", "data-artwork", "data-art-color"] });
for (const media of [reduce, opaque, contrast]) media.addEventListener("change", renew);
refresh();
