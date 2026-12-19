(() => {
  const root = document.documentElement;
  const system = matchMedia('(prefers-color-scheme: dark)');
  system.addEventListener('change', () => {
    if (root.dataset.followSystem) root.dataset.mode = system.matches ? 'dark' : 'light';
  });
  const defaults = { artwork: '2', accent: '0' };
  const choices = { mode: ['light','dark','oled'], artwork: ['2','0','1','3'], accent: ['0','1','2','3'] };

  for (const [key, options] of Object.entries(choices)) {
    let value;
    try { value = localStorage.getItem('picbranch-' + key); } catch {}
    if (!options.includes(value)) {
      if (key === 'mode') {
        root.dataset.followSystem = 'true';
        value = system.matches ? 'dark' : 'light';
      } else {
        value = defaults[key];
      }
    }
    root.dataset[key] = value;
  }

  function resolve() {
    const mode = root.dataset.mode;
    const scheme = mode === 'light' ? 'light' : 'dark';
    if (root.dataset.scheme !== scheme) root.dataset.scheme = scheme;
    document.querySelector('meta[name=color-scheme]').content = scheme === 'light' ? 'only light' : 'dark';
    document.querySelector('meta[name=theme-color]').content = mode === 'oled' ? '#000000' : mode === 'dark' ? '#101f24' : '#e1efe9';
  }
  new MutationObserver(resolve).observe(root, {attributes:true, attributeFilter:['data-mode']});
  resolve();
})();
