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
const panels = [...document.querySelectorAll(".masthead, .panel")];
const makeProxies = () => panels.map(() => {
  const proxy = document.createElement("span");
  proxy.className = "hh-lens glass";
  return proxy;
});
const proxies = makeProxies();
const lenses = /* @__PURE__ */ new Map();
const frost = {
  refraction: 8e-3,
  bevelDepth: 0.08,
  bevelWidth: 0.15,
  frost: 4,
  shadow: true,
  tiltFactor: 1,
  tiltEase: 500,
  magnify: 1.15,
  interaction: "none",
  interactionStrength: 0.5,
  interactionRadius: 0.35,
  interactionViscosity: 0.65
};
const presets = {
  // Full-width bars amplify perspective displacement at the ends.
  bar: { ...frost, tiltFactor: 0.5 },
  frost,
  stationary: { ...frost, tilt: false }
};
function presetFor(panel) {
  return panel.matches(".masthead") ? "bar" : "stationary";
}
let revision = 0;
let frame = 0;
const tilt = new MutationObserver((records) => {
  for (const target of new Set(records.map((record) => record.target))) {
    const panel = panels[proxies.indexOf(target)];
    if (panel) panel.style.setProperty("--lens-transform", target.style.transform);
  }
});
function clearTransforms() {
  panels.forEach((panel) => panel.style.removeProperty("--lens-transform"));
}
function align() {
  frame = 0;
  positionArtwork();
  if (!stage.contains(proxies[0])) return;
  clearTransforms();
  const geometry = panels.map((p) => [p.getBoundingClientRect(), getComputedStyle(p).borderTopLeftRadius]);
  geometry.forEach(([r, radius], i) => {
    const proxy = proxies[i];
    const preset = presetFor(panels[i]);
    if (!lenses.size) proxy.dataset.preset = preset;
    else if (proxy.dataset.preset !== preset) renew();
    if (proxy.style.transform) panels[i].style.setProperty("--lens-transform", proxy.style.transform);
    Object.assign(proxy.style, { left: r.x + "px", top: r.y + "px", width: r.width + "px", height: r.height + "px", borderRadius: radius });
    lenses.get(proxy)?.updateMetrics?.();
  });
}
function schedule() {
  if (!frame) frame = requestAnimationFrame(align);
}
function clearOptics() {
  releaseMessage();
  root.dataset.optics = "frost";
  tilt.disconnect();
  clearTransforms();
  lenses.forEach((l) => l.destroy());
  lenses.clear();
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
  if (root.dataset.mode === "oled" || !panels.length || reduce.matches || opaque.matches || contrast.matches || document.hidden) return;
  try {
    const dim = night();
    stage.dataset.tone = dim ? "dark" : "light";
    const tint = dim ? "rgba(0, 0, 0, 0.32)" : "rgba(255, 255, 255, 0.32)";
    stage.append(...proxies);
    align();
    for (const [preset, options] of Object.entries(presets)) {
      const target = `.hh-optics > .glass[data-preset="${preset}"]`;
      if (!stage.querySelector(target)) continue;
      const created = liquidGL({
        target,
        snapshot: ".hh-sky",
        zIndex: 1,
        resolution,
        aberration: 0,
        specular: root.dataset.mode !== "oled",
        reveal: "none",
        tilt: true,
        draggable: false,
        helper: false,
        tint,
        ...options,
        on: { init() {
          if (ticket === revision) root.dataset.optics = "liquid";
        } }
      });
      for (const lens of Array.isArray(created) ? created : created ? [created] : []) {
        lenses.set(lens.el, lens);
      }
    }
    if (lenses.size !== proxies.length || !stage.querySelector("canvas")) {
      throw new Error("Glass renderer unavailable");
    }
    for (const renderer of new Set([...lenses.values()].map(lens => lens.renderer))) {
      renderer.canvas.addEventListener("webglcontextlost", failed, {once:true});
      renderer._backendReady?.then(ok => { if (!ok) failed(); }).catch(failed);
    }
    align();
    proxies.forEach((proxy) => tilt.observe(proxy, { attributes: true, attributeFilter: ["style"] }));
    schedule();
  } catch {
    failed();
  }
}
const observer = new ResizeObserver(schedule);
const extent = new ResizeObserver(positionArtwork);
function observePanels() {
  observer.disconnect();
  extent.disconnect();
  panels.forEach((panel) => observer.observe(panel));
  if (reader) for (const child of reader.children) extent.observe(child);
}
observePanels();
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
// The dialog is in the browser top layer. Keep user text outside the
// renderer and sample only the same decorative artwork as the panel.
const message = document.querySelector('#message');
let messageLens;
function releaseMessage() {
  const old = messageLens;
  messageLens = undefined;
  delete message.dataset.glass;
  old?.destroy();
}
function syncMessage() {
  if (!message.open || root.dataset.optics !== 'liquid' || document.hidden ||
      root.dataset.mode === 'oled' || reduce.matches || opaque.matches || contrast.matches) {
    releaseMessage();
    return;
  }
  if (messageLens) {
    messageLens.updateMetrics?.();
    return;
  }
  try {
    const lens = liquidGL({
      ...presets.stationary, target: '#message[open] > .message-pane',
      snapshot: '.hh-sky', zIndex: 1, resolution, aberration: 0, specular: true,
      reveal: 'none', shadow: false, draggable: false, helper: false,
      tint: night() ? 'rgba(0,0,0,.32)' : 'rgba(255,255,255,.32)',
      on: {init(ready) {
        if (ready === messageLens && message.open) message.dataset.glass = 'liquid';
      }}
    });
    messageLens = lens;
    const canvas = message.querySelector(':scope > canvas');
    if (!canvas || !lens?.renderer) return releaseMessage();
    canvas.ariaHidden = 'true';
    const failed = () => { if (messageLens === lens) releaseMessage(); };
    canvas.addEventListener('webglcontextlost', failed, {once:true});
    lens.renderer._backendReady?.then(ok => { if (!ok) failed(); }).catch(failed);
  } catch {
    releaseMessage();
  }
}
const messageState = new MutationObserver(syncMessage);
messageState.observe(message, {attributeFilter:['open']});
messageState.observe(root, {attributeFilter:['data-optics']});
new ResizeObserver(syncMessage).observe(message);
void refresh();
