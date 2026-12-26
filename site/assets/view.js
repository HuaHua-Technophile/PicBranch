// art.js and art.css are built by llm-pareto-frontier/scripts/export-palette.mjs (static).
import { mountPalette, mountScrollbar } from './art.js';

const root = document.documentElement;
const strings = {
  zh: '主题|明|暗',
  en: 'Theme|Light|Dark',
  es: 'Tema|Claro|Oscuro',
  fr: 'Thème|Clair|Sombre',
  pt: 'Tema|Claro|Escuro',
  ru: 'Тема|Светлая|Тёмная',
  ja: 'テーマ|ライト|ダーク'
};
const words = strings[root.lang.split('-')[0]].split('|');
mountPalette(document.getElementById('art-menu'));

// A preference change also applies to an already running popup or swatch
// animation. The palette handles cancelled close animations in its own code.
const motion = matchMedia('(prefers-reduced-motion: reduce)');
motion.addEventListener('change', () => {
  if (!motion.matches) return;
  for (const dialog of document.querySelectorAll('dialog.art-popup')) {
    for (const animation of dialog.getAnimations({ subtree: true })) animation.cancel();
  }
});

function setMode(value) {
  delete root.dataset.followSystem;
  root.dataset.mode = value;
  try { localStorage.setItem('picbranch-mode', value); } catch {}
}
const choice = document.querySelector('.hh-choice');
const cycle = choice.querySelector('.hh-cycle');
const modes = [...choice.querySelectorAll('[data-value]')];
choice.setAttribute('aria-label', words[0]);
modes.forEach((button, i) => {
  button.title = button.ariaLabel = [words[1], words[2], 'OLED'][i];
  button.onclick = () => setMode(button.dataset.value);
});
function renderTheme() {
  const index = modes.findIndex(button => button.dataset.value === root.dataset.mode);
  const current = modes[index];
  const next = modes[(index + 1) % modes.length];
  modes.forEach((button,i) => button.setAttribute('aria-pressed', index === i));
  cycle.replaceChildren(current.firstElementChild.cloneNode(true));
  cycle.title = cycle.ariaLabel = current.title + ' → ' + next.title;
  cycle.onclick = () => next.click();
}
new MutationObserver(renderTheme).observe(root, {attributeFilter: ['data-mode']});
renderTheme();
choice.hidden = false;
document.querySelector('#compact-nav').addEventListener('click', event => {
  if (event.target.closest('a')) event.currentTarget.open = false;
});
const menus = document.querySelectorAll('.tools details');
for (const wrapper of menus) {
  wrapper.addEventListener('toggle', () => {
    if (wrapper.open) for (const item of menus) if (item !== wrapper) item.open = false;
  });
}
for (const type of ['pointerdown','focusin','keydown']) {
  document.addEventListener(type, event => {
    for (const item of menus) {
      if (!item.open) continue;
      if (type === 'keydown') {
        if (event.key !== 'Escape') continue;
        item.querySelector('summary').focus();
      } else if (item.contains(event.target)) continue;
      item.open = false;
    }
  });
}
// A single scroll owner per surface. Leave the fallback in place until
// the scrollbar component has mounted and its CSS is available.
for (const host of document.querySelectorAll('.panel, .menu, .message-scroll')) {
  const savedTop = host.scrollTop;
  const children = [...host.childNodes];
  try {
    const unmount = mountScrollbar(host);
    const wrap = host.querySelector('.el-scrollbar__wrap');
    if (!wrap || getComputedStyle(wrap).overflowY !== 'auto') {
      unmount();
      host.replaceChildren(...children);
      continue;
    }
    host.classList.add('with-scroll');
    if (host.matches('.message-scroll')) wrap.tabIndex = -1;
    if (host.matches('.panel')) {
      host.removeAttribute('tabindex');
      wrap.tabIndex = 0;
      wrap.setAttribute('aria-label', host.getAttribute('aria-label'));
      wrap.setAttribute('role', 'region');
      host.removeAttribute('role');
      host.removeAttribute('aria-label');
    }
    wrap.scrollTop = savedTop;
  } catch {
    host.replaceChildren(...children);
  }
}
import('./glass.js');
