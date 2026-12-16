(() => {
  const root = document.documentElement;
  const system = matchMedia('(prefers-color-scheme: dark)');
  const defaults = { mode: 'system', artwork: '2', accent: '0' };
  const choices = { mode: ['system','dark','light','oled'], artwork: ['2','0','1','3'], accent: ['0','1','2','3'] };
  function resolve() {
    const mode = root.dataset.mode;
    const nativeDark = mode === 'oled' || mode === 'dark' ||
      (mode === 'system' && system.matches);
    const meta = document.querySelector('meta[name=color-scheme]');
    const nativeScheme = nativeDark ? 'dark' : 'light';
    if (meta.content !== nativeScheme) meta.content = nativeScheme;
    const night = nativeDark || root.dataset.darkreaderScheme === 'dark';
    const scheme = night ? 'dark' : 'light';
    if (root.dataset.scheme !== scheme) root.dataset.scheme = scheme;
    document.querySelector('meta[name=theme-color]').content = mode === 'oled' ? '#000000' : night ? '#101f24' : '#e1efe9';
  }
  for (const key of Object.keys(defaults)) {
    let value;
    try { value = localStorage.getItem('picbranch-' + key); } catch {}
    root.dataset[key] = choices[key].includes(value) ? value : defaults[key];
  }
  system.addEventListener('change', resolve);
  new MutationObserver(resolve).observe(root, {attributes:true, attributeFilter:['data-darkreader-scheme','data-mode']});
  resolve();
})();
