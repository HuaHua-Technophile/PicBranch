import { drawArtwork } from './art.js';

const root = document.documentElement;
const strings = {
  zh: '外观|主题|明|暗|主题色|背景|恢复默认|松绿|湖蓝|紫藤|红陶|雾山|潮汐丝绸|瓷光花瓣|星环',
  en: 'Appearance|Theme|Light|Dark|Accent|Background|Reset|Pine|Blue|Violet|Clay|Misty Hills|Tidal Silk|Porcelain Petals|Orbital Light',
  es: 'Apariencia|Tema|Claro|Oscuro|Color|Fondo|Restablecer|Pino|Azul|Violeta|Arcilla|Montañas|Marea|Pétalos|Órbita',
  fr: 'Apparence|Thème|Clair|Sombre|Couleur|Fond|Réinitialiser|Pin|Bleu|Violet|Argile|Montagnes|Marée|Pétales|Orbite',
  pt: 'Aparência|Tema|Claro|Escuro|Cor|Fundo|Restaurar|Pinho|Azul|Violeta|Argila|Montanhas|Maré|Pétalas|Órbita',
  ru: 'Оформление|Тема|Светлая|Тёмная|Цвет|Фон|Сбросить|Сосна|Синий|Фиолетовый|Глина|Горы|Прилив|Лепестки|Орбита',
  ja: '外観|テーマ|ライト|ダーク|テーマカラー|背景|初期設定に戻す|松|青|紫|赤土|霧の山|潮の流れ|花びら|星の輪'
};
const words = strings[root.lang.split('-')[0]].split('|');
const appearance = document.querySelector('#appearance');
const summary = appearance.querySelector('summary');
summary.title = summary.ariaLabel = words[0];
const menu = appearance.querySelector('.menu');
const buttons = [];
function change(key, value) {
  if (key === 'mode') delete root.dataset.followSystem;
  root.dataset[key] = value;
  if (key === 'mode') renderTheme();
  try { localStorage.setItem('picbranch-' + key, value); } catch {}
  update();
}
function update() {
  for (const {button, key, value} of buttons) {
    button.setAttribute('aria-pressed', root.dataset[key] === value);
    if (key === 'artwork') {
      button.disabled = root.dataset.mode === 'oled';
      drawArtwork(button.firstChild, +value, root.dataset.scheme === 'dark');
    }
  }
}
function group(label, key, names, values) {
  const field = document.createElement('fieldset');
  const legend = document.createElement('legend');
  legend.textContent = label;
  field.append(legend);
  values.forEach((value,i) => {
    const button = document.createElement('button');
    button.title = button.ariaLabel = names[i];
    if (key === 'accent') button.dataset.accent = value;
    if (key === 'artwork') button.append(document.createElement('canvas'));
    button.onclick = () => change(key, value);
    buttons.push({button, key, value});
    field.append(button);
  });
  menu.append(field);
}
const choice = document.querySelector('.hh-choice');
const cycle = choice.querySelector('.hh-cycle');
const modes = [...choice.querySelectorAll('[data-value]')];
choice.setAttribute('aria-label', words[1]);
modes.forEach((button, i) => {
  button.title = button.ariaLabel = [words[2], words[3], 'OLED'][i];
  button.onclick = () => change('mode',button.dataset.value);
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
group(words[4], 'accent', words.slice(7,11), ['0','1','2','3']);
group(words[5], 'artwork', words.slice(11), ['2','0','1','3']);
const reset = document.createElement('button');
reset.textContent = words[6];
reset.onclick = () => {
  try { localStorage.removeItem('picbranch-mode'); } catch {}
  root.dataset.followSystem = 'true';
  root.dataset.mode = matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  change('artwork','2');
  change('accent','0');
};
menu.append(reset);
update();
appearance.hidden = false;
document.querySelector('#compact-nav').addEventListener('click', event => {
  if (event.target.closest('a')) event.currentTarget.open = false;
});
const menus = document.querySelectorAll('.tools details');
for (const wrapper of menus) {
  wrapper.addEventListener('toggle', () => {
    if (!wrapper.open) return;
    for (const item of menus) if (item !== wrapper) item.open = false;
    update();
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
new MutationObserver(() => {
  if (appearance.open) update();
}).observe(root, {attributes:true, attributeFilter:['data-scheme']});
import('./glass.js');
