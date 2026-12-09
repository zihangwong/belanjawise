package belanjawise.web;

/**
 * The scroll layer of the member pages. Cards and charts rise and tilt into place in 3D as they scroll
 * into view, and the charts build with the scroll (bars grow, the donut sweeps round). On the
 * dashboard each section is a chapter with a one-line headline from the user's own numbers, a rail
 * to jump between chapters, and a rosette that turns away in 3D as you scroll past it.
 *
 * The script writes one number per element, --v from 0 (below the fold) to 1 (in place); without the
 * script, or with reduced motion, everything stays at 1, so the pages read the same.
 */
public class Chapters {

    /** The headline that opens a dashboard chapter: "02 / 06" and one sentence (already escaped HTML). */
    static String head(int n, int of, String line) {
        return "<header class=\"chap-head\"><span class=\"k\">0" + n + " / 0" + of + "</span><p class=\"chap-line\">"
                + line + "</p></header>";
    }

    /** The rail of chapter links, fixed at the side on wide screens. Each entry is {id, label}. */
    static String rail(String lang, String[][] chapters) {
        StringBuilder b = new StringBuilder("<nav class=\"chap-rail\" aria-label=\"")
                .append(Html.esc(I18n.t(lang, "Dashboard chapters"))).append("\"><ol>");
        for (int i = 0; i < chapters.length; i++) {
            b.append("<li><a href=\"#").append(chapters[i][0]).append("\"><i></i><span>").append(Html.esc(chapters[i][1]))
                    .append("</span></a></li>");
        }
        return b.append("</ol></nav>").toString();
    }

    static final String CSS = """
            /* 3D scroll-in: the script sets --v from 0 to 1 */
            .reveal-on [data-reveal]{transform-origin:50% 100%;opacity:calc(.12 + var(--v,1) * .88);
            transform:perspective(1300px) translateY(calc((1 - var(--v,1)) * 80px)) rotateX(calc((1 - var(--v,1)) * 24deg)) scale(calc(.93 + var(--v,1) * .07))}
            .reveal-on [data-reveal][data-shown]{transform:none;opacity:1}
            .reveal-on .chap-head[data-reveal]{transform-origin:0 50%;transform:translateX(calc((1 - var(--v,1)) * -40px));opacity:var(--v,1)}

            /* charts build with the scroll */
            svg.chart .mark{transform-box:fill-box;transform-origin:bottom;transform:scaleY(clamp(0,calc((var(--v,1) - var(--i,0) * .55) / .45),1))}
            .hbar-fill,.bar{transform-origin:left;transform:scaleX(var(--v,1))}
            .donut .sweep{fill:none;stroke:var(--sheet);stroke-width:36;stroke-dasharray:1 1;stroke-dashoffset:calc(-1 * var(--v,1));pointer-events:none}
            [data-shown] .donut .sweep{display:none}
            .donut .donut-total{opacity:var(--v,1)}

            /* dashboard chapters */
            .chap{margin:64px 0 0;scroll-margin-top:84px}
            .chap-head{display:flex;flex-wrap:wrap;gap:6px 16px;align-items:baseline;margin:0 0 16px}
            .chap-head .k{font-weight:800;font-size:13px;letter-spacing:.14em;color:var(--serial);font-stretch:var(--wide)}
            .chap-line{font-size:clamp(22px,2.6vw,34px);font-weight:800;font-stretch:var(--wide);letter-spacing:-.015em;line-height:1.12;margin:0;max-width:34ch}
            .chap-line b{color:var(--ink-tng)}
            .chap[data-tone="warn"] .chap-line b{color:var(--bad)}

            /* the rosette turns away as you scroll past the month */
            .dash-note{perspective:900px}
            .reveal-on .dash-note svg.rosette{transform:rotateX(calc(var(--out,0) * 58deg)) rotateZ(calc(var(--out,0) * 140deg)) scale(calc(1 - var(--out,0) * .25))}
            .reveal-on .dash-note .rm{transform:translateY(calc(var(--out,0) * 36px));opacity:calc(1 - var(--out,0) * .6)}

            /* chapter rail */
            .chap-rail{display:none}
            @media (min-width:1280px){
            .chap-rail{display:block;position:fixed;right:20px;top:50%;transform:translateY(-50%);z-index:20}
            .chap-rail ol{list-style:none;margin:0;padding:0;display:grid;gap:4px;position:relative}
            .chap-rail ol::before{content:"";position:absolute;right:5px;top:10px;bottom:10px;width:2px;background:var(--rule)}
            .chap-rail a{display:flex;flex-direction:row-reverse;align-items:center;gap:10px;padding:6px 0;text-decoration:none;color:var(--muted);font-size:13px;font-weight:700}
            .chap-rail i{position:relative;width:12px;height:12px;border-radius:50%;background:var(--paper);border:2px solid var(--rule-2);flex:none;transition:transform .2s,background-color .2s,border-color .2s}
            .chap-rail span{opacity:0;transform:translateX(6px);transition:opacity .2s,transform .2s;white-space:nowrap;background:var(--sheet);padding:2px 8px;border-radius:3px;border:1px solid var(--rule)}
            .chap-rail a:hover span,.chap-rail a:focus-visible span,.chap-rail a[aria-current] span{opacity:1;transform:none}
            .chap-rail a[aria-current]{color:var(--ink)}
            .chap-rail a[aria-current] i{background:var(--ink-tng);border-color:var(--ink-tng);transform:scale(1.25)}
            .chap-rail a:hover i{border-color:var(--ink)}}
            @media (prefers-reduced-motion:reduce){.chap-rail i,.chap-rail span{transition:none}}
            """;

    static final String SCRIPT = """
            (function(){
            if(document.body.classList.contains('landing'))return;
            var reduce=window.matchMedia&&matchMedia('(prefers-reduced-motion: reduce)').matches;
            var els=[].slice.call(document.querySelectorAll('main .dash-note, main .chap-head, main .card, main .tiles')).filter(function(el){
            return !(el.parentElement&&el.parentElement.closest('[data-reveal]'))&&!el.closest('.dash-note .apps-key')});
            els.forEach(function(el){el.setAttribute('data-reveal','')});
            var note=document.querySelector('.dash-note');
            var links=[].slice.call(document.querySelectorAll('.chap-rail a'));
            var chaps=links.map(function(a){return document.getElementById(a.getAttribute('href').slice(1))});
            function rail(){var cur=-1;for(var i=0;i<chaps.length;i++){if(chaps[i]&&chaps[i].getBoundingClientRect().top<innerHeight*.45)cur=i}
            if(innerHeight+scrollY>=document.documentElement.scrollHeight-4)cur=chaps.length-1;
            links.forEach(function(a,i){if(i===cur)a.setAttribute('aria-current','true');else a.removeAttribute('aria-current')})}
            if(reduce){els.forEach(function(el){el.setAttribute('data-shown','')});rail();addEventListener('scroll',rail,{passive:true});return}
            document.documentElement.classList.add('reveal-on');
            function update(){
            var h=innerHeight,toEnd=document.documentElement.scrollHeight-(scrollY+h),endBoost=Math.max(0,1-toEnd/220);
            els.forEach(function(el){var r=el.getBoundingClientRect(),v;
            if(r.height>h*1.3)v=1;else v=Math.min(1,Math.max(0,(h-r.top)/(h*.42)));
            v=Math.max(v,endBoost);
            if(v>=1){if(!el.hasAttribute('data-shown')){el.setAttribute('data-shown','');el.style.setProperty('--v','1')}}
            else{el.removeAttribute('data-shown');el.style.setProperty('--v',v.toFixed(3))}});
            if(note){var nr=note.getBoundingClientRect();note.style.setProperty('--out',Math.min(1,Math.max(0,-nr.top/Math.max(1,nr.height))).toFixed(3))}
            rail()}
            var queued=false;
            addEventListener('scroll',function(){if(!queued){queued=true;requestAnimationFrame(function(){queued=false;update()})}},{passive:true});
            addEventListener('resize',update);
            update();
            })();
            """;
}
