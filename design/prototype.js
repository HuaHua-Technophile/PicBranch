(() => {
  'use strict';

  function start() {
    const shell = document.querySelector('.shell');
    const stage = document.querySelector('.stage');
    const catalog = typeof photos !== 'undefined' ? photos : window.photos;
    if (!shell || !stage || !Array.isArray(catalog) || typeof window.renderPrototype !== 'function') return;

    const state = {
      scheme: 'gallery', device: 'phone', theme: 'auto', screen: 'grid',
      source: 'all', filter: '', idx: null, zoom: false, detail: false, immersive: false, density: 'normal'
    };
    const options = {
      scheme: ['gallery', 'folders', 'journal', 'proof', 'desk'],
      device: ['phone', 'tablet'], theme: ['auto', 'light', 'dark']
    };
    const missions = { all: null, earth: '地球观测', moon: '阿波罗计划' };
    const positions = new Map();
    const cards = '[data-action="open"][data-id], [data-action="pick"][data-id]';
    const marker = 'picbranchDesignRoute';
    let parentScreen = null;
    let list = [];
    let gesture = null;
    let ignoreClickUntil = 0;

    function visible() {
      const mission = missions[state.source];
      const dir = state.filter;
      const items = catalog.filter(p => (!mission || p.mission === mission) &&
        (!dir || p.dir === dir || p.dir.startsWith(dir + '/')));
      if (state.scheme === 'journal') items.sort((a, b) => b.date.localeCompare(a.date));
      return items;
    }

    function gridKey() {
      return JSON.stringify([state.scheme, state.source, state.filter]);
    }

    function scrollUnits(scroll, pixels) {
      // Tablet previews are rendered with CSS zoom; scrollTop uses local layout pixels.
      const scale = scroll.getBoundingClientRect().height / scroll.offsetHeight;
      return pixels / (scale || 1);
    }

    function rememberGrid() {
      if (state.screen !== 'grid') return;
      const scroll = stage.querySelector('.scroll');
      if (!scroll) return;
      const top = scroll.getBoundingClientRect().top;
      const anchor = [...scroll.querySelectorAll(cards)].find(el => el.getBoundingClientRect().bottom > top);
      positions.set(gridKey(), {
        top: scroll.scrollTop,
        id: anchor?.dataset.id,
        offset: anchor ? scrollUnits(scroll, anchor.getBoundingClientRect().top - top) : 0
      });
    }

    function findCard(scroll, id) {
      return [...scroll.querySelectorAll(cards)].find(el => el.dataset.id === id);
    }

    function restoreGrid(revealSelected) {
      if (state.screen !== 'grid') return;
      const scroll = stage.querySelector('.scroll');
      if (!scroll) return;
      const saved = positions.get(gridKey());
      if (saved) {
        scroll.scrollTop = saved.top;
        const anchor = findCard(scroll, saved.id);
        if (anchor) scroll.scrollTop += scrollUnits(scroll, anchor.getBoundingClientRect().top - scroll.getBoundingClientRect().top) - saved.offset;
      }
      if (revealSelected) {
        const card = findCard(scroll, state.idx);
        if (!card) return;
        const box = card.getBoundingClientRect();
        const view = scroll.getBoundingClientRect();
        if (box.top < view.top) scroll.scrollTop += scrollUnits(scroll, box.top - view.top);
        else if (box.bottom > view.bottom) scroll.scrollTop += scrollUnits(scroll, box.bottom - view.bottom);
      }
    }

    function draw(revealSelected = false) {
      const focused = stage.contains(document.activeElement) ? document.activeElement.closest('[data-action]') : null;
      list = visible();
      if (!list.some(p => p.id === state.idx)) state.idx = list[0]?.id ?? null;
      if (state.screen === 'viewer' && !list.length) state.screen = 'grid';
      for (const name of Object.keys(options)) {
        shell.dataset[name] = state[name];
        for (const button of document.querySelectorAll('#' + name + ' [data-' + name + ']')) {
          const selected = button.dataset[name] === state[name];
          button.setAttribute('aria-pressed', String(selected));
          button.classList.toggle('active', selected);
        }
      }
      window.renderPrototype(state, list);
      restoreGrid(revealSelected);
      if (focused) {
        const controls = [...stage.querySelectorAll('[data-action]:not(:disabled)')];
        const identity = ['action', 'id', 'dir', 'source', 'year'];
        const same = controls.find(el => identity.every(name => el.dataset[name] === focused.dataset[name]));
        const selected = state.screen === 'grid' && controls.find(el => el.dataset.id === state.idx);
        (same || selected || controls[0])?.focus({preventScroll: true});
      }
    }

    function route() {
      return {screen: state.screen, source: state.source, filter: state.filter, idx: state.idx, parentScreen};
    }

    function saveHistory(method) {
      try {
        history[method]({...history.state, [marker]: route()}, '');
      } catch {
        // Embedded file viewers may disable history. In-page navigation still works.
        parentScreen = null;
      }
    }

    function change(changes, revealSelected = false) {
      rememberGrid();
      Object.assign(state, changes);
      draw(revealSelected);
      saveHistory('replaceState');
    }

    function forward(changes) {
      rememberGrid();
      parentScreen = state.screen;
      Object.assign(state, {zoom: false, detail: false, immersive: false}, changes);
      draw();
      saveHistory('pushState');
    }

    function back() {
      if (state.detail) { change({detail: false}); return; }
      if (state.immersive) { change({immersive: false}); return; }
      const target = state.screen === 'grid' ? 'sources' :
        state.screen === 'sources' && parentScreen === 'viewer' ? 'viewer' : 'grid';
      if (target === parentScreen && history.state?.[marker]) {
        history.back();
      } else {
        parentScreen = null;
        change({screen: target, zoom: false}, target === 'grid');
      }
    }

    window.addEventListener('popstate', event => {
      const previous = event.state?.[marker];
      if (!previous) return;
      const returning = state.screen === 'viewer' && previous.screen === 'grid' &&
        state.source === previous.source;
      const selection = returning ? state.idx : previous.idx;
      rememberGrid();
      Object.assign(state, {
        screen: previous.screen, source: previous.source, filter: state.scheme === 'folders' ? previous.filter : '',
        idx: selection, zoom: false, detail: false, immersive: false
      });
      parentScreen = previous.parentScreen;
      draw(returning);
      saveHistory('replaceState');
    });

    function step(delta) {
      const at = list.findIndex(p => p.id === state.idx);
      const next = at >= 0 ? list[at + delta] : undefined;
      if (next) change({idx: next.id, zoom: false, detail: false}, state.screen === 'grid');
    }

    function open(id, pickOnly) {
      if (!list.some(p => p.id === id)) return;
      if (pickOnly && state.scheme === 'desk') {
        change({idx: id, zoom: false, detail: false});
      } else if (state.screen === 'viewer') {
        change({idx: id, zoom: false, detail: false});
      } else {
        forward({screen: 'viewer', idx: id});
      }
    }

    function chooseOption(name, value) {
      if (!options[name].includes(value) || state[name] === value) return;
      const patch = {[name]: value};
      if (name === 'scheme') {
        Object.assign(patch, {filter: '', detail: false, zoom: false, immersive: false});
      }
      change(patch);
    }

    document.addEventListener('click', event => {
      const target = event.target.closest?.('button, a, [data-action], [role="button"]');
      if (!target || target.disabled || target.getAttribute('aria-disabled') === 'true') return;
      for (const name of Object.keys(options)) {
        if (target.closest('#' + name) && target.hasAttribute('data-' + name)) {
          chooseOption(name, target.dataset[name]);
          return;
        }
      }
      const control = target.closest('[data-action]');
      if (!control || !stage.contains(control)) return;
      event.preventDefault();
      if (event.detail && performance.now() < ignoreClickUntil) return;
      const data = control.dataset;
      switch (data.action) {
        case 'sources':
          if (state.screen !== 'sources') forward({screen: 'sources'});
          break;
        case 'open-source':
          if (Object.hasOwn(missions, data.source)) forward({screen: 'grid', source: data.source, filter: '', idx: null});
          break;
        case 'open':   open(data.id, false); break;
        case 'pick':   open(data.id, true); break;
        case 'expand': open(state.idx, false); break;
        case 'back':   back(); break;
        case 'next':   step(1); break;
        case 'prev':   step(-1); break;
        case 'zoom':   change({zoom: !state.zoom}); break;
        case 'details': change({detail: !state.detail}); break;
        case 'chrome': change({immersive: !state.immersive, detail:false}); break;
        case 'density': change({density: state.density === 'normal' ? 'compact' : 'normal'}); break;
        case 'filter': change({filter: data.dir ?? '', detail: false, zoom: false}); break;
        case 'year': {
          const heading = [...stage.querySelectorAll('[data-year-heading]')].find(el => el.dataset.yearHeading === data.year);
          const scroll = heading?.closest('.scroll');
          if (scroll) scroll.scrollTop += scrollUnits(scroll, heading.getBoundingClientRect().top - scroll.getBoundingClientRect().top);
          break;
        }
      }
    });

    document.addEventListener('keydown', event => {
      if (event.defaultPrevented || event.altKey || event.ctrlKey || event.metaKey ||
          event.target.closest?.('input, textarea, select, [contenteditable="true"]')) return;
      if (event.key === 'Escape') {
        event.preventDefault(); back();
      } else if (state.screen === 'viewer' || (state.scheme === 'desk' && state.device === 'tablet' &&
          state.screen === 'grid' && stage.contains(event.target))) {
        if (event.key === 'ArrowLeft' || event.key === 'ArrowRight') {
          event.preventDefault(); step(event.key === 'ArrowLeft' ? -1 : 1);
        }
      }
    });

    const distance = touches => Math.hypot(touches[0].clientX - touches[1].clientX,
      touches[0].clientY - touches[1].clientY);
    stage.addEventListener('touchstart', event => {
      if (state.screen !== 'viewer' || state.detail) return;
      const action = event.target.closest?.('[data-action]')?.dataset.action;
      if (action && action !== 'zoom') return;
      const t = event.touches;
      if (t.length === 1) gesture = {x: t[0].clientX, y: t[0].clientY, span: 0, ratio: 1};
      if (t.length === 2 && gesture) gesture.span = distance(t);
    }, {passive: true});
    stage.addEventListener('touchmove', event => {
      if (!gesture) return;
      const t = event.touches;
      if (gesture.span > 0 && t.length === 2) {
        gesture.ratio = distance(t) / gesture.span;
        if (event.cancelable) event.preventDefault();
      } else if (!state.zoom && t.length === 1) {
        const dx = Math.abs(t[0].clientX - gesture.x);
        const dy = Math.abs(t[0].clientY - gesture.y);
        if (dx > 12 && dx > dy * 1.4 && event.cancelable) event.preventDefault();
      }
    }, {passive: false});
    stage.addEventListener('touchend', event => {
      if (!gesture) return;
      const g = gesture;
      gesture = null;
      if (state.screen !== 'viewer' || state.detail) return;
      if (g.span > 0) {
        ignoreClickUntil = performance.now() + 400;
        if (g.ratio > 1.18 || g.ratio < 0.85) change({zoom: g.ratio > 1});
      } else if (!state.zoom && event.changedTouches.length) {
        const t = event.changedTouches[0];
        const dx = t.clientX - g.x, dy = t.clientY - g.y;
        if (Math.abs(dx) > 42 && Math.abs(dx) > Math.abs(dy) * 1.4) {
          ignoreClickUntil = performance.now() + 400;
          step(dx < 0 ? 1 : -1);
        }
      }
    }, {passive: true});
    stage.addEventListener('touchcancel', () => { gesture = null; }, {passive: true});

    draw();
    saveHistory('replaceState');
  }

  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', start, {once: true});
  else start();
})();
