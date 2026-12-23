package cv.yuhatine.chae.ui.support;

/** Pre-paint script applying the saved style/theme before Vaadin renders. */
public final class ThemeInit {

    public static final String SCRIPT = ""
            + "(function(){try{"
            + "var raw=localStorage.getItem('chae-preferences');if(!raw)return;"
            + "var parsed=JSON.parse(raw);var s=(parsed&&parsed.state)?parsed.state:(parsed||{});"
            + "var dark=s.theme==='dark'||(s.theme==='system'&&window.matchMedia('(prefers-color-scheme: dark)').matches);"
            + "var r=document.documentElement;"
            + "r.setAttribute('data-style',s.visualStyle==='neobrutalism'?'neobrutalism':'monochrome');"
            + "r.setAttribute('data-theme',dark?'dark':'light');"
            + "r.setAttribute('data-surface',s.surface==='ink'?'ink':'paper');"
            + "r.setAttribute('data-contrast',s.contrast==='strong'?'strong':'normal');"
            + "r.setAttribute('data-motion',s.reducedMotion==='always'?'reduce':'system');"
            + "r.style.setProperty('--text-scale',String((Number(s.textScale)||100)/100));"
            + "var m=document.querySelector('meta[name=\"theme-color\"]');"
            + "if(m){var n=s.visualStyle==='neobrutalism';"
            + "m.setAttribute('content',n?(dark?'#0d0d0d':'#f4f4f0'):(dark?'#111110':'#ffffff'));}"
            + "}catch(e){}})();";

    private ThemeInit() {
    }
}
