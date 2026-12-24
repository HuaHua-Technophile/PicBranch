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
// The header tilts separately. Empty children inherit each card's actual
// geometry, without exposing text, forms or screenshots to the renderer.
let view = reader.querySelector(".el-scrollbar__view");
if (!view) {
  view = document.createElement("div");
  view.append(...reader.childNodes);
  reader.append(view);
}
const cards = [...view.querySelectorAll(".surface")];
for (const card of cards) {
  const pane = document.createElement("span");
  pane.className = "card-lens";
  pane.ariaHidden = "true";
  card.append(pane);
}
// Keep the shared drawing buffer inside the same scroll layer as its cards.
// Native compositor scrolling then moves the last frame with the content;
// liquidGL repositions and clears it before drawing the next visible slice.
const buffer = document.createElement("div");
buffer.className = "card-buffer";
buffer.ariaHidden = "true";
view.classList.add("card-view");
view.prepend(buffer);
let cardLenses = [];
const header = document.querySelector(".masthead");
const proxy = document.createElement("span");
proxy.className = "hh-lens";
let lens;
let revision = 0;
let frame = 0;
function syncTilt() {
  header.style.setProperty("--lens-transform", proxy.style.transform);
}
const tilt = new MutationObserver(syncTilt);
function align() {
  frame = 0;
  positionArtwork();
  if (!stage.contains(proxy)) return;
  // Measure the resting box so an active tilt never feeds back into layout.
  header.style.removeProperty("--lens-transform");
  const r = header.getBoundingClientRect();
  syncTilt();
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
  tilt.disconnect();
  header?.style.removeProperty("--lens-transform");
  delete root.dataset.cards;
  for (const item of cardLenses) item.destroy();
  cardLenses = [];
  buffer.replaceChildren();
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
    const tint = dim ? "rgba(0, 0, 0, 0.32)" : "rgba(255, 255, 255, 0.32)";
    stage.append(proxy);
    align();
    const common = {
      content: false,
      stack: false,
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
      tilt: true,
      tiltFactor: 0.5,
      tiltEase: 500,
      interaction: "none",
      draggable: false,
      helper: false,
      tint
    };
    const created = liquidGL({
      ...common,
      target: ".hh-optics > .hh-lens",
      on: { init() {
        if (ticket === revision) root.dataset.optics = "liquid";
      } }
    });
    lens = Array.isArray(created) ? created[0] : created;
    if (!lens?.renderer || !stage.querySelector("canvas")) return failed();
    tilt.observe(proxy, { attributes: true, attributeFilter: ["style"] });
    const sections = liquidGL({
      ...common, target: ".surface > .card-lens",
      zIndex: 2, shadow: false, tilt: false, magnify: 1.02,
      on: { init() {
        if (ticket === revision) root.dataset.cards = "liquid";
      } }
    });
    cardLenses = Array.isArray(sections) ? sections : sections ? [sections] : [];
    const shared = cardLenses[0]?.renderer;
    if (!shared || cardLenses.length !== cards.length ||
        cardLenses.some(item => item.renderer !== shared)) return failed();
    buffer.append(shared.canvas);
    for (const renderer of [lens.renderer, shared]) {
      renderer.canvas.addEventListener("webglcontextlost", failed, {once:true});
      renderer._backendReady?.then(ok => { if (!ok) failed(); }).catch(failed);
    }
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
    if (event.target !== reader) return;
    positionArtwork();
    // Refresh the newly exposed strip in the same scroll event, even on
    // slow GPUs where the library's animation ticker may miss a frame.
    cardLenses[0]?.renderer?.render();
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
