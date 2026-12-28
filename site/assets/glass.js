import { createArtSurface } from "./art.js";
let liquidGL;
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
  if (!document.hidden && !opaque.matches && !contrast.matches) artwork.position(reader);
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
// Empty children mirror card bounds without capturing text, forms or images.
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
// Use the full, untransformed border box, never the visible scroll slice.
const slimBar = {
  refraction: 0.007, aberration: 0, bevelDepth: 0.084, bevelWidth: 0.108,
  frost: 4.2, shadow: true, specular: true, reveal: "none",
  tilt: false, tiltFactor: 0, tiltEase: 400, draggable: false,
  interaction: "none", interactionStrength: 5, interactionRadius: 2.4,
  interactionViscosity: 0.5, magnify: 1,
  tint: "rgba(0,0,0,0.02)", helper: false
};
function isSlim({width, height}) {
  return height > 0 && height <= 160 && width >= height * 4;
}
function material(slim, fixed) {
  if (slim) return slimBar;
  return {
    refraction: 0.008, aberration: 0, bevelDepth: 0.08, bevelWidth: 0.15,
    frost: 4, shadow: fixed, specular: true, reveal: "none",
    tilt: false, tiltFactor: 0, tiltEase: 500, draggable: false,
    interaction: "none", interactionStrength: 0.5, interactionRadius: 0.35,
    interactionViscosity: 0.65, magnify: 1,
    tint: night() ? "rgba(0,0,0,0.32)" : "rgba(255,255,255,0.32)", helper: false
  };
}
function updateMaterial(item, slim, fixed) {
  if (item.el.hasAttribute("data-slim") === slim) return;
  item.el.toggleAttribute("data-slim", slim);
  const next = material(slim, fixed);
  // liquidGL shares initial options across all nodes for one selector.
  item.options = { ...item.options, ...next };
  item.setTint(next.tint);
  if (item._activated && !fixed) item.setShadow(next.shadow);
}
const panes = [...view.querySelectorAll(".card-lens")];
let cardLenses = [];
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
  if (lens) updateMaterial(lens, isSlim(r), true);
  else proxy.toggleAttribute("data-slim", isSlim(r));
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
  delete root.dataset.cards;
  for (const item of cardLenses) item.destroy();
  cardLenses = [];
  buffer.replaceChildren();
  lens?.destroy();
  lens = undefined;
  stage.replaceChildren();
}
async function refresh() {
  const ticket = ++revision;
  clearOptics();
  function failed() {
    if (ticket !== revision) return;
    ++revision;
    clearOptics();
  }
  if (document.hidden || opaque.matches || contrast.matches) return;
  paintArtwork();
  if (root.dataset.mode === "oled" || !header || reduce.matches) return;
  try {
    liquidGL ??= (await import("./liquidGL.js")).default;
    if (ticket !== revision || reduce.matches || opaque.matches || contrast.matches || document.hidden) return;
    stage.append(proxy);
    align();
    const common = {
      content: false,
      stack: false,
      snapshot: ".hh-sky",
      zIndex: 1,
      resolution: Math.min(2, resolution),
    };
    const created = liquidGL({
      ...common,
      ...material(proxy.hasAttribute("data-slim"), true),
      target: ".hh-optics > .hh-lens",
      on: { init() {
        if (ticket === revision) root.dataset.optics = "liquid";
      } }
    });
    lens = Array.isArray(created) ? created[0] : created;
    if (!lens?.renderer || !stage.querySelector("canvas")) return failed();
    for (const pane of panes) {
      pane.toggleAttribute("data-slim", isSlim(pane.getBoundingClientRect()));
    }
    for (const slim of [false, true]) {
      const target = ".surface > .card-lens" + (slim ? "[data-slim]" : ":not([data-slim])");
      if (!view.querySelector(target)) continue;
      const sections = liquidGL({
        ...common, target, zIndex: 2,
        ...material(slim, false),
        localShadow: true,
        on: { init() {
          if (ticket === revision) root.dataset.cards = "liquid";
        } }
      });
      if (sections) cardLenses.push(...(Array.isArray(sections) ? sections : [sections]));
    }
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
// Font loading and expanding FAQ rows can change a card without a resize.
const cardSizes = new ResizeObserver(entries => {
  for (const {target} of entries) {
    const item = cardLenses.find(item => item.el === target);
    if (item) updateMaterial(item, isSlim(target.getBoundingClientRect()), false);
  }
});
for (const pane of panes) cardSizes.observe(pane);
const extent = new ResizeObserver(positionArtwork);
if (reader) for (const child of reader.children) extent.observe(child);
if (reader) {
  document.addEventListener("scroll", (event) => {
    if (event.target !== reader) return;
    if (!reduce.matches && root.dataset.mode !== "oled") positionArtwork();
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
function changeTheme() {
  clearTimeout(settle);
  refresh();
}
document.addEventListener("visibilitychange", changeTheme);
new MutationObserver(changeTheme).observe(root, { attributes: true, attributeFilter: ["data-mode", "data-scheme", "data-artwork", "data-art-color"] });
for (const media of [reduce, opaque, contrast]) media.addEventListener("change", changeTheme);
refresh();
