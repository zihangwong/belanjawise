package belanjawise.web;

import belanjawise.Money;

/**
 * The second visual layer of the design system, drawn over the shared parts: editorial type (Manrope
 * for amounts, light and large; Inter for text), an asymmetric bento of borderless tiles with room to
 * breathe, one orange-red focal tile per page, a yellow and a white tile beside it, a narrow rail on
 * wide screens and a floating glass tab bar on phones. Glass is used sparingly: the tab bar, chips,
 * segmented controls, the chart tooltip and a soft sheen on the hero. Its styles come last, so they
 * win over the older ones without changing any page's markup or meaning.
 */
final class Skin {

    private Skin() {
    }

    /**
     * An amount in the display type: a small RM, the whole ringgit light and large, the sen smaller.
     *
     * @param sen  the amount in sen (a negative amount gets a minus sign)
     * @param size the size class: xl, l, m or sm
     */
    static String fig(long sen, String size) {
        String text = Money.format(Math.abs(sen)).replaceFirst("^RM", "");
        int dot = text.lastIndexOf('.');
        String whole = dot < 0 ? text : text.substring(0, dot);
        String cents = dot < 0 ? "" : text.substring(dot);
        return "<span class=\"fig " + size + "\">" + (sen < 0 ? "<span class=\"neg\">−</span>" : "") + "<span class=\"cur\">RM</span>"
                + whole + "<span class=\"c\">" + cents + "</span></span>";
    }

    /** The styles, joined at run time (one constant would pass the class file's limit for a string). */
    static final String CSS = String.join("", Skin.TYPE, Skin.SHELL, Skin.TILES, Skin.HOME, Skin.PAGES);

    /** Type: Inter for reading, Manrope for amounts and titles. */
    private static final String TYPE = """
            body{font:400 15px/1.55 var(--font);letter-spacing:-.003em}
            h1,h2,h3{font-family:var(--display)}
            h1{font-weight:400;letter-spacing:-.035em}
            .ph h1{font-size:clamp(30px,3.4vw,44px);line-height:1.05}
            .ph-k{font-size:13px;color:var(--muted);font-weight:400}
            .fig{font-family:var(--display);font-weight:300;letter-spacing:-.045em;line-height:.92;font-variant-numeric:tabular-nums;
            white-space:nowrap;display:inline-flex;align-items:flex-start}
            .fig .cur{font-size:.26em;font-weight:500;letter-spacing:0;margin:.22em .14em 0 0;opacity:.9}
            .fig .c{font-size:.36em;font-weight:400;letter-spacing:-.01em;margin-top:.12em;opacity:.62}
            .fig .neg{margin-right:.04em}
            .fig.xl{font-size:clamp(76px,9vw,132px)}.fig.l{font-size:clamp(46px,4.8vw,68px)}.fig.m{font-size:clamp(34px,3.2vw,44px)}
            .fig.sm{font-size:28px}
            .kpi .v,.big-num,.mid-num,.fc-big,.mm-bal,.hero-num{font-family:var(--display);font-weight:300;letter-spacing:-.04em}
            .big-num{font-size:clamp(34px,3.4vw,46px)}
            .k,.card-h h2,.hero-top h2{font-family:var(--font);font-size:13.5px;font-weight:450;letter-spacing:0;text-transform:none;color:var(--muted)}
            .card-h h2{gap:10px}
            .lead-line{font-family:var(--display);font-size:clamp(19px,1.8vw,24px);font-weight:400;letter-spacing:-.02em;line-height:1.25;max-width:34ch}
            .lead-line b{font-weight:600}
            """;

    /** The shell: a narrow translucent rail on wide screens, a floating glass tab bar on phones. */
    private static final String SHELL = """
            .bar{background:color-mix(in srgb,var(--bg) 72%,transparent);-webkit-backdrop-filter:blur(20px) saturate(170%);
            backdrop-filter:blur(20px) saturate(170%);border-bottom:0;height:62px}
            .brand{font-family:var(--display);font-weight:700;letter-spacing:-.03em}
            .bw-mark{width:32px;height:32px}
            main{padding:14px 18px calc(124px + env(safe-area-inset-bottom))}
            .tabbar{left:12px;right:12px;bottom:calc(12px + env(safe-area-inset-bottom));padding:6px;border-radius:24px;border:1px solid var(--glass-line);
            background:var(--glass);-webkit-backdrop-filter:blur(34px) saturate(200%);backdrop-filter:blur(34px) saturate(200%);
            box-shadow:var(--glass-hi),inset 0 -1px 0 rgba(255,255,255,.08),0 16px 40px rgba(0,0,0,.2)}
            .tabbar a{min-height:54px;gap:2px;font-size:10.5px;font-weight:500;color:var(--muted)}
            .tabbar .tab-ic{width:auto;height:28px}
            .tabbar a[aria-current]{color:var(--text)}
            .tabbar a[aria-current] .tab-ic{background:none;color:var(--accent)}
            .tabbar .gi{width:22px;height:22px;stroke-width:1.7}
            .ava{background:var(--accent);color:#fff}
            .bar-r{display:flex;align-items:center;gap:10px}
            .theme-tg{width:36px;min-height:36px;background:var(--glass);border:1px solid var(--glass-line);box-shadow:var(--glass-hi);
            -webkit-backdrop-filter:blur(20px) saturate(180%);backdrop-filter:blur(20px) saturate(180%)}
            .theme-tg .gi{width:17px;height:17px}
            .theme-tg .gi+.gi{display:none}
            [data-theme=dark] .theme-tg .gi{display:none}[data-theme=dark] .theme-tg .gi+.gi{display:block}
            @media (prefers-color-scheme:dark){:root:not([data-theme]) .theme-tg .gi{display:none}:root:not([data-theme]) .theme-tg .gi+.gi{display:block}}
            .side-foot{display:grid;justify-items:center;gap:12px}
            .seg{background:color-mix(in srgb,var(--surface-3) 70%,transparent);-webkit-backdrop-filter:blur(22px) saturate(170%);
            backdrop-filter:blur(22px) saturate(170%);box-shadow:var(--glass-hi);border-radius:99px}
            .seg>button,.seg>a{border-radius:99px;font-weight:500}
            .seg>[aria-pressed=true],.seg>[aria-current]{background:var(--surface);box-shadow:0 1px 2px rgba(0,0,0,.08)}
            .pop{border-radius:22px;border-color:var(--line)}
            .tip{background:rgba(14,14,14,.74);color:#F4F4F2;border:1px solid rgba(255,255,255,.12);border-radius:11px;padding:7px 11px;
            -webkit-backdrop-filter:blur(22px) saturate(170%);backdrop-filter:blur(22px) saturate(170%);font-weight:500}
            .toast{background:rgba(14,14,14,.86);color:#F4F4F2;-webkit-backdrop-filter:blur(22px);backdrop-filter:blur(22px)}
            .toast>.gi{color:var(--good)}
            .month-nav{background:color-mix(in srgb,var(--surface) 60%,transparent);border-color:var(--line);
            -webkit-backdrop-filter:blur(22px);backdrop-filter:blur(22px);box-shadow:var(--glass-hi)}
            .ph{margin:8px 0 26px}
            .foot{color:var(--faint)}
            @media (min-width:1024px){
            .shell{grid-template-columns:var(--side) minmax(0,1fr)}
            .side{z-index:45;align-items:center;padding:22px 0 18px;gap:8px;border-right:1px solid var(--line);
            background:color-mix(in srgb,var(--bg) 70%,transparent);-webkit-backdrop-filter:blur(20px);backdrop-filter:blur(20px)}
            .side .brand{padding:0 0 22px}.side .brand span{display:none}
            .side nav{gap:4px;justify-items:center}
            .side nav a{flex-direction:column;justify-content:center;gap:4px;width:66px;height:auto;padding:10px 0 8px;border-radius:16px;
            font-size:10.5px;font-weight:500;color:var(--muted);position:relative}
            .side nav a .gi{width:22px;height:22px;stroke-width:1.7}
            .side nav a:hover{background:var(--surface-3);color:var(--text)}
            .side nav a[aria-current]{background:none;color:var(--text)}
            .side nav a[aria-current] .gi{color:var(--text)}
            .side nav a[aria-current]::after{content:"";width:18px;height:3px;border-radius:2px;background:var(--accent);margin-top:1px}
            .side-foot{border-top:0;padding-top:0}
            .side .menu>summary{padding:4px;border-radius:50%}
            .side .menu>summary .menu-who,.side .menu>summary>.gi{display:none}
            .side .pop{left:8px;right:auto;width:290px}
            main{padding:40px 52px 44px;max-width:1440px}
            .foot{padding:8px 52px 32px;max-width:1440px}
            }
            @media (max-width:719px){.ph{margin:4px 0 18px}.ph h1{font-size:30px}}
            """;

    /** Tiles: borderless, rounder, more room; a thin ring only on dark. Chips are light glass. */
    private static final String TILES = """
            .bento{gap:var(--gap)}
            .card{border:0;border-radius:var(--r-lg);padding:30px 32px;box-shadow:var(--ring);margin-bottom:var(--gap)}
            .col,.stack-col,.cols{gap:var(--gap)}
            .card-h{margin-bottom:18px}
            .card-h a{font-weight:450;color:var(--text-2)}
            .chip,.tag,.count{height:26px;font-weight:500;background:color-mix(in srgb,var(--surface-3) 65%,transparent);
            -webkit-backdrop-filter:blur(16px);backdrop-filter:blur(16px);box-shadow:var(--glass-hi)}
            .count.hot{background:var(--accent);color:#fff}
            button,.button{font-weight:550;letter-spacing:-.005em}
            .ph-a .button:not(.secondary){background:var(--accent);color:#fff}
            .ph-a .button:not(.secondary):hover{background:#D93A15}
            .secondary,button.secondary,.button.secondary{border-color:var(--line-2);background:color-mix(in srgb,var(--surface) 55%,transparent)}
            input,select,textarea{border-radius:14px;border-color:var(--line-2);background:var(--surface)}
            .lst>li{grid-template-columns:42px minmax(0,1fr) auto;gap:14px;padding:13px 0}
            .lst>li .lg{justify-self:start}
            .li-t b{font-weight:500}
            .li-t span{display:flex;align-items:center;gap:6px;overflow:hidden}
            .li-t span>.appt{flex:none}
            .amt{font-family:var(--display);font-weight:500;font-size:15.5px;letter-spacing:-.01em}
            .amt.in{color:var(--good)}
            .empty-ic{border-radius:50%}
            .al-ic{border-radius:50%}
            .lv-alert .al-ic{background:var(--accent);color:#fff}
            .lv-warn .al-ic{background:var(--sun);color:#0E0E0E}
            .al-t{font-weight:500}
            dialog.sheet{border-radius:30px}
            @media (max-width:719px){
            :root{--gap:14px}
            .card{padding:22px;border-radius:24px}
            .bento{gap:var(--gap)}
            }
            """;

    /** Home: the orange hero, the yellow total, the white month tile. */
    private static final String HOME = """
            .hero{position:relative;overflow:hidden;border-radius:var(--r-xl);padding:34px 38px 30px;box-shadow:none}
            .hero::after{content:"";position:absolute;inset:0;border-radius:inherit;pointer-events:none;
            background:radial-gradient(120% 80% at 100% 0%,rgba(255,255,255,.26),transparent 55%),linear-gradient(180deg,rgba(255,255,255,.14),rgba(255,255,255,0) 36%);
            box-shadow:inset 0 1px 0 rgba(255,255,255,.4),inset 0 0 0 1px rgba(255,255,255,.1)}
            .hero>*{position:relative;z-index:1}
            .hero-top h2{color:var(--hero-2);font-size:14px}
            .hero-chip{background:var(--hero-chip);color:var(--hero-chip-ink);font-weight:550;height:28px;padding:0 12px 0 10px;
            -webkit-backdrop-filter:blur(12px);backdrop-filter:blur(12px);box-shadow:inset 0 1px 0 rgba(255,255,255,.3)}
            .st-over .hero-chip{background:var(--hero-over-chip);color:var(--hero-over-chip-ink)}
            .hero-num{margin:auto 0 12px;padding-top:28px;font-size:inherit;line-height:1;color:var(--hero-num)}
            .hero-line{font-size:15.5px;color:var(--hero-2);opacity:1}
            .hero-line b{color:var(--hero-ink);font-weight:550}
            .hero-foot{padding-top:30px}
            .today{display:grid;gap:7px;min-width:180px;margin-left:auto;text-align:right}
            .today span{font-size:12.5px;color:var(--hero-2)}.today b{color:var(--hero-ink);font-weight:550}
            .today i{display:block;height:6px;border-radius:3px;background:rgba(255,255,255,.26);overflow:hidden}
            .today i>u{display:block;height:100%;background:#fff;border-radius:3px}
            .hero-top{flex-wrap:wrap;align-items:flex-start}
            .hero-top .grow{flex:1}
            .sbar{gap:3px;height:14px}
            .sbar i{border-radius:4px}
            .sbar .s,.skey i.s,.ssum i.s{background:rgba(255,255,255,.94)}
            .sbar .b,.skey i.b,.ssum i.b{background:repeating-linear-gradient(135deg,rgba(255,255,255,.9) 0 1.6px,transparent 1.6px 5px);
            box-shadow:inset 0 0 0 1px rgba(255,255,255,.6)}
            .sbar .g,.skey i.g,.ssum i.g{background:rgba(14,14,14,.3);box-shadow:none}
            .sbar .l,.skey i.l{background:var(--sun)}
            .skey{gap:8px 22px;color:var(--hero-2)}
            .skey b{font-weight:550}
            .hero-how{border-top-color:var(--hero-line)}
            .hero button{background:#fff;color:#0E0E0E}
            .hero input{border-color:rgba(255,255,255,.4)}

            .kpi.sun,.kpi.paper{--text:#0E0E0E;--text-2:#3A3936;--muted:rgba(14,14,14,.6);--faint:rgba(14,14,14,.4);--line:rgba(14,14,14,.1);
            --spark:#0E0E0E;--bar:rgba(14,14,14,.14);--bar-hi:#0E0E0E;--surface-3:rgba(14,14,14,.08);--accent-text:#0E0E0E;color:#0E0E0E;
            overflow:hidden;box-shadow:none}
            .kpi.sun{background:var(--sun)}.kpi.paper{background:var(--paper)}
            .kpi.sun::after,.kpi.paper::after{content:"";position:absolute;inset:0;border-radius:inherit;pointer-events:none;
            background:linear-gradient(180deg,rgba(255,255,255,.45),rgba(255,255,255,0) 34%);box-shadow:inset 0 1px 0 rgba(255,255,255,.7)}
            .kpi.sun>*,.kpi.paper>*{position:relative;z-index:1}
            .kpi .v{margin:18px 0 8px;line-height:1}
            .kpi .d{color:var(--muted)}
            .kpi .d .up{color:#C2330E;font-weight:550}.kpi .d .down{color:#1A8A50;font-weight:550}
            .kpi.sun .chip,.kpi.paper .chip{background:rgba(14,14,14,.08);color:#0E0E0E;box-shadow:none}
            .kpi .spark{height:64px}
            .kpi .mini-bars{padding-top:18px}

            .fc-track{height:12px;border-radius:6px;background:var(--surface-3)}
            .fc-track .sp{background:var(--text)}
            .fc-track .rg,.fc-key i.rg{background:var(--hatch)}
            .fc-track .in,.fc-key i.in{background:var(--accent)}
            .fc-income.good{color:var(--good)}
            .fc-big{font-size:clamp(34px,3.2vw,44px);margin:12px 0 6px}
            @media (max-width:719px){
            .hero{padding:16px 18px 8px;border-radius:24px;min-height:0}
            .hero-top{gap:8px}
            .today{min-width:0;width:100%;flex-basis:100%;margin:4px 0 0;grid-template-columns:minmax(0,1fr);gap:6px;text-align:left}
            .bento>.hero{min-width:0;max-width:100%}
            .ph{flex-wrap:nowrap;align-items:center}.ph h1{font-size:26px}.ph-a .button{min-height:40px;padding:0 14px}
            .hero-num{padding-top:8px;margin:0 0 2px}
            .hero .fig.xl{font-size:48px}
            .hero-top h2{font-size:13px}.hero-chip{height:24px;font-size:11.5px}.today span{font-size:11.5px}.today i{height:4px}
            .hero-line{font-size:13px}
            .hero-foot{padding-top:12px}
            .sbar{height:8px}
            .skey{gap:2px 12px;font-size:11.5px;margin-top:8px}
            .skey i{width:8px;height:8px}
            .hero-how{margin-top:6px}.hero .disclose>summary{min-height:32px;font-size:12.5px}
            .kpi .v{margin:10px 0 6px}.kpi .fig.l{font-size:42px}
            .bento>.hero.r2{grid-column:span 2;grid-row:auto}
            .bento>#total,.bento>#allowance{grid-column:span 1;padding:16px 14px;border-radius:22px}
                                    #total .chip,#total .kpi-h .gi,#allowance .kpi-h .gi{display:none}
            #total .k,#allowance .k{font-size:12px}
            .bento>#total .fig.l,.bento>#allowance .fig.l{font-size:28px}
            #total .v,#allowance .v{margin:8px 0 4px}
            #total .d,#allowance .d{font-size:11px;line-height:1.35}
            #total .spark{height:30px;margin-top:8px}
            .hero-line,.skey b,#total .d,#allowance .d .vs,.hero-how{display:none}
            .skey{gap:2px 14px}
            .hero-foot{padding-bottom:10px}
            #allowance .mini-bars{height:30px;padding-top:0;margin-top:8px}

            .kpi .spark{height:44px}.kpi .mini-bars{height:48px}
            }
            """;

    /** Other pages: calendar ramp in orange, quieter tables and figures. */
    private static final String PAGES = """
            :root{--q0:var(--surface-3);--q1:#FDE3DA;--q2:#F9B39C;--q3:#F57650;--q4:#F2441C;--q-ink:#FFFFFF}
            @media (prefers-color-scheme:dark){:root:not([data-theme=light]){--q1:#3A1A12;--q2:#6E2A17;--q3:#B8391A;--q4:#F2441C;--q-ink:#FFFFFF}}
            :root[data-theme=dark]{--q1:#3A1A12;--q2:#6E2A17;--q3:#B8391A;--q4:#F2441C;--q-ink:#FFFFFF}
            th{font-weight:450}
            .mm-bal{font-size:inherit;margin:18px 0 8px}
            .big-num{margin:10px 0 8px}
            .wk{background:#0E0E0E;color:#F4F4F2;--text:#F4F4F2;--text-2:#C8C8C4;--muted:#8D8D88;--faint:#5A5A56;--line:rgba(255,255,255,.08);
            --line-2:rgba(255,255,255,.16);--surface:#1E1E1E;--surface-3:#262626;--bar:#2C2C2C;--bar-hi:#F4F4F2;--good:#3DD68C;--risk:#FF6A45;
            --btn:#F4F4F2;--btn-ink:#0E0E0E;box-shadow:var(--ring)}
            .kpi .mini-bars{height:72px}
            .kpi-row{gap:16px 44px}
            """;
}
