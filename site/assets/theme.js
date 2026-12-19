(() => {
  const root = document.documentElement;
  const system = matchMedia('(prefers-color-scheme: dark)');
  system.addEventListener('change', () => {
    if (root.dataset.followSystem) root.dataset.mode = system.matches ? 'dark' : 'light';
  });
  let mode;
  try {
    mode = localStorage.getItem('picbranch-mode');
    // The first four scenes retain their IDs. Map pine, blue, violet and clay once.
    if (localStorage.getItem('picbranch-palette-v1') === null) {
      const art = localStorage.getItem('picbranch-artwork');
      const accent = localStorage.getItem('picbranch-accent');
      if (art && /^[0-3]$/.test(art)) localStorage.setItem('journal-art', art);
      if (accent && /^[0-3]$/.test(accent)) localStorage.setItem('art-accent', ['2','1','7','5'][accent]);
      localStorage.setItem('picbranch-palette-v1', '1');
    }
  } catch { /* storage is optional */ }
  if (!['light','dark','oled'].includes(mode)) {
    root.dataset.followSystem = 'true';
    mode = system.matches ? 'dark' : 'light';
  }
  root.dataset.mode = mode;

  function resolve() {
    const mode = root.dataset.mode;
    const scheme = mode === 'light' ? 'light' : 'dark';
    if (root.dataset.scheme !== scheme) root.dataset.scheme = scheme;
    document.querySelector('meta[name=theme-color]').content = mode === 'oled' ? '#000000' : mode === 'dark' ? '#101f24' : '#e1efe9';
  }
  new MutationObserver(resolve).observe(root, {attributes:true, attributeFilter:['data-mode']});
  resolve();
})();
