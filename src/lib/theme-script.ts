export const themeInitScript = `(function(){try{
  var s={};var raw=localStorage.getItem('chae-preferences');
  if(raw){var parsed=JSON.parse(raw);s=(parsed&&parsed.state)?parsed.state:s;}
  var el=document.documentElement;
  var style=s.visualStyle==='neobrutalism'?'neobrutalism':'monochrome';
  el.setAttribute('data-style',style);
  var theme=s.theme||'system';
  var dark=theme==='dark'||(theme==='system'&&window.matchMedia('(prefers-color-scheme: dark)').matches);
  el.setAttribute('data-theme',dark?'dark':'light');
  el.setAttribute('data-surface',s.surface==='ink'?'ink':'paper');
  el.setAttribute('data-contrast',s.contrast==='strong'?'strong':'normal');
  el.setAttribute('data-motion',s.reducedMotion==='always'?'reduce':'system');
  var scale=(typeof s.textScale==='number'?s.textScale:100)/100;
  el.style.setProperty('--text-scale',String(scale));
  var meta=document.querySelector('meta[name="theme-color"]');
  if(meta){
    var colors=style==='neobrutalism'
      ? (dark?['#0d0d0d','#0d0d0d']:['#f4f4f0','#f4f4f0'])
      : (dark?['#111110','#111110']:['#ffffff','#ffffff']);
    meta.setAttribute('content',colors[0]);
  }
}catch(e){document.documentElement.setAttribute('data-theme','light');document.documentElement.setAttribute('data-style','monochrome');}})();`
