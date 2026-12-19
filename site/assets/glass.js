import liquidGL from "./liquidGL.js";
import { drawArtwork } from "./art.js";
const reader = document.querySelector(".panel");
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
let travel = 0;
let resolution = 2;
function positionArtwork() {
  if (!reader) return;
  const range = reader.scrollHeight - reader.clientHeight;
  const progress = range > 0 ? Math.min(1, Math.max(0, reader.scrollTop / range)) : 0;
  surface.style.top = -progress * travel + "px";
}
function paintArtwork() {
  const oled = root.dataset.mode === "oled";
  travel = !reader || reduce.matches || oled ? 0 : innerHeight * 2;
  const height = innerHeight + travel;
  resolution = Math.min(2, 7680 / height, 7680 / innerWidth, Math.sqrt(6e6 / (height * innerWidth)));
  surface.style.height = height + "px";
  sky.width = Math.max(1, Math.round(innerWidth * resolution));
  sky.height = Math.max(1, Math.round(height * resolution));
  if (oled) {
    const ctx = sky.getContext("2d");
    ctx.fillStyle = "#000";
    ctx.fillRect(0, 0, sky.width, sky.height);
  } else drawArtwork(sky, Number(root.dataset.artwork || 0), night(), root.dataset.artColor ?? "-1");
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
function refresh() {
  const ticket = ++revision;
  root.dataset.optics = "frost";
  tilt.disconnect();
  clearTransforms();
  lenses.forEach((l) => l.destroy());
  lenses.clear();
  stage.replaceChildren();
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
    align();
    proxies.forEach((proxy) => tilt.observe(proxy, { attributes: true, attributeFilter: ["style"] }));
    schedule();
  } catch {
    ++revision;
    root.dataset.optics = "frost";
    lenses.forEach((l) => l.destroy());
    lenses.clear();
    stage.replaceChildren();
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
window.addEventListener("resize", renew);
document.addEventListener("visibilitychange", renew);
function changeTheme() {
  clearTimeout(settle);
  refresh();
}
new MutationObserver(changeTheme).observe(root, { attributes: true, attributeFilter: ["data-mode", "data-scheme", "data-artwork", "data-art-color"] });
for (const media of [reduce, opaque, contrast]) media.addEventListener("change", renew);
void refresh();
