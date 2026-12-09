package belanjawise.web;

/**
 * The scroll story on the landing page: "how it works" told in four chapters while the picture stays
 * pinned. Seven payment notifications fall in, are sorted into a ledger (the reload between own
 * accounts is struck out), wind into the rosette, and the month's total is printed.
 *
 * The page script moves the picture from the scroll position. Without the script the chapters are
 * shown as a plain list, and with reduced motion the picture jumps from chapter to chapter.
 * Every amount here is a sample, not anybody's data.
 */
public class Story {

    /** The sample notifications: app label, ink, text, amount, category label; own = moved between own accounts. */
    private static final String[][] NOTES = {
        {"Touch 'n Go", "--ink-tng", "Payment at TEALIVE SUNWAY PYRAMID", "-RM8.90", "Food & Drinks"},
        {"ShopeePay", "--ink-shopee", "Payment to 99 Speedmart", "-RM30.00", "Shopping"},
        {"GrabPay", "--ink-grab", "You paid for a Grab ride", "-RM14.20", "Transport"},
        {"Boost", "--ink-boost", "Payment to Kedai Kopi Hainan", "-RM6.50", "Food & Drinks"},
        {"Maybank MAE", "--ink-mae", "Transferred to Touch 'n Go eWallet", "RM100.00", "own"},
        {"CIMB", "--ink-cimb", "FPX payment to TNB", "-RM120.00", "Bills"},
        {"GrabPay", "--ink-grab", "You paid RM23.40 to Grab Food", "-RM23.40", "Food & Drinks"},
    };

    /** A sample month per app, in Note.INKS order; together RM1,284. */
    private static final String[] APPS = {"Touch 'n Go", "ShopeePay", "GrabPay", "Boost", "Maybank MAE", "CIMB"};
    private static final int[] SPENT = {342, 228, 276, 118, 196, 124};

    /** The story section, in the user's language (the sample notifications stay as the apps write them). */
    public static String html(String lang) {
        int total = 0;
        for (int i = 0; i < SPENT.length; i++) {
            total += SPENT[i];
        }
        double[] weights = new double[SPENT.length];
        for (int i = 0; i < SPENT.length; i++) {
            weights[i] = (double) SPENT[i] / total;
        }

        StringBuilder b = new StringBuilder();
        b.append("<section class=\"story\" data-step=\"0\" aria-labelledby=\"story-title\"><div class=\"stage\">");

        // the words: four chapters along a security thread that fills as you scroll
        b.append("<div class=\"chapters\"><h2 id=\"story-title\" class=\"story-kicker\">")
                .append(Html.esc(I18n.t(lang, "How it works"))).append("</h2>")
                .append("<div class=\"rail\" aria-hidden=\"true\"></div>");
        chapter(b, 0, I18n.t(lang, "Six apps. Six inboxes."),
                I18n.t(lang, "Touch 'n Go, ShopeePay, GrabPay, Boost, MAE and CIMB each tell you a little. None of them tells "
                        + "you the month."));
        chapter(b, 1, I18n.t(lang, "Paste them. They sort themselves."),
                I18n.t(lang, "BelanjaWise reads the app, the shop and the amount, files each payment under a category, and "
                        + "sets aside reloads between your own accounts, because those are not spending."));
        chapter(b, 2, I18n.t(lang, "Every app becomes a strand."),
                I18n.t(lang, "Your payments are printed into one note. Each app's strand is as thick as its share of what "
                        + "you spent."));
        b.append("<article class=\"chapter\" data-c=\"3\"><span class=\"k\">04 / 04</span><h3>")
                .append(Html.esc(I18n.t(lang, "The month, in one picture."))).append("</h3><p>")
                .append(Html.esc(I18n.t(lang, "One total, where it went, and what the rest of the month looks like at this pace.")))
                .append("</p><a class=\"button\" href=\"#join\">").append(Html.esc(I18n.t(lang, "Create your ledger")))
                .append("</a></article></div>");

        // the picture
        b.append("<div class=\"scene-fit\" aria-hidden=\"true\"><svg class=\"waves\" viewBox=\"0 0 1200 600\" preserveAspectRatio=\"none\">");
        String[] waveInks = {"--ink-tng", "--ink-shopee", "--ink-grab", "--ink-boost", "--ink-mae", "--ink-cimb"};
        for (int k = 0; k < waveInks.length; k++) {
            b.append("<path d=\"").append(wave(300 + k * 9, 26 + k * 3, k * 0.7)).append("\" style=\"stroke:var(")
                    .append(waveInks[k]).append(")\"/>");
        }
        b.append("</svg><div class=\"scene\">");
        for (int i = 0; i < NOTES.length; i++) {
            boolean own = "own".equals(NOTES[i][4]);
            b.append("<div class=\"n").append(own ? " own" : "").append("\"><i style=\"background:var(").append(NOTES[i][1])
                    .append(")\"></i><div class=\"n-t\"><b>").append(Html.esc(NOTES[i][0])).append("</b><span>")
                    .append(Html.esc(NOTES[i][2])).append("</span></div><em>").append(NOTES[i][3]).append("</em><span class=\"tagc\">")
                    .append(Html.esc(I18n.t(lang, own ? "Own transfer, not spending" : NOTES[i][4]))).append("</span></div>");
        }
        b.append(Note.rosette(false, weights));
        b.append("<div class=\"printed\"><div class=\"rm\"><small>RM</small><span data-story-total>")
                .append(String.format("%,d", total)).append("</span></div><span class=\"cap\">").append(Html.esc(I18n.t(lang, "Sample month · six apps")))
                .append("</span><div class=\"apps\">");
        for (int i = 0; i < APPS.length; i++) {
            b.append("<div><span>").append(Html.esc(APPS[i])).append("</span><i style=\"--to:")
                    .append(String.format(java.util.Locale.ROOT, "%.3f", (double) SPENT[i] / SPENT[0]))
                    .append(";background:var(").append(Note.INKS[i]).append(")\"></i><b>RM").append(SPENT[i]).append("</b></div>");
        }
        b.append("</div></div></div></div></div></section>");
        return b.toString();
    }

    private static void chapter(StringBuilder b, int n, String title, String text) {
        b.append("<article class=\"chapter\" data-c=\"").append(n).append("\"><span class=\"k\">0").append(n + 1)
                .append(" / 04</span><h3>").append(Html.esc(title)).append("</h3><p>").append(Html.esc(text)).append("</p></article>");
    }

    /** A long sine line across the scene background, for the guilloche ground. */
    private static String wave(double y, double amp, double phase) {
        StringBuilder d = new StringBuilder("M");
        for (int x = 0; x <= 2400; x += 40) {
            double yy = y + amp * Math.sin(x / 120.0 + phase) + amp * 0.4 * Math.sin(x / 47.0 + phase * 2);
            d.append(x == 0 ? "" : " L").append(x).append(' ').append(String.format(java.util.Locale.ROOT, "%.1f", yy));
        }
        return d.toString();
    }

    /** Styles for the story. */
    static final String CSS = """
            .story{position:relative;border-top:2px solid var(--ink);--acc:var(--ink-tng)}
            .story[data-step="1"]{--acc:var(--ink-shopee)}.story[data-step="2"]{--acc:var(--ink-grab)}.story[data-step="3"]{--acc:var(--ink-boost)}
            .stage{max-width:1360px;margin:0 auto;padding:56px 28px;display:grid;grid-template-columns:minmax(0,.85fr) minmax(0,1.15fr);gap:40px;align-items:center}
            .chapters{position:relative;padding-left:36px}
            .story-kicker{font-size:13px;letter-spacing:.16em;text-transform:uppercase;font-stretch:var(--wide);margin:0 0 24px;color:var(--ink-2)}
            .chapter{margin-bottom:36px}
            .chapter .k{display:block;font-weight:800;letter-spacing:.14em;font-size:13px;color:var(--serial);font-stretch:var(--wide)}
            .chapter h3{font-size:clamp(28px,3.2vw,46px);line-height:1.02;font-weight:800;font-stretch:var(--wide);letter-spacing:-.02em;margin:10px 0 14px}
            .chapter p{font-size:18px;color:var(--ink-2);max-width:34ch;margin:0 0 18px}
            .rail{position:absolute;left:0;top:0;bottom:0;width:3px;background:var(--rule)}
            .rail::after{content:"";position:absolute;inset:0;background:var(--acc);transform-origin:top;transform:scaleY(var(--p,0));transition:background-color .4s}
            .scene-fit{display:none}

            /* with the script: the stage is pinned and the chapters take turns */
            .story-on .story{height:440vh}
            .story-on .stage{position:sticky;top:0;height:100vh;height:100svh;padding-top:24px;padding-bottom:24px;overflow:hidden}
            .story-on .chapters{min-height:330px}
            .story-on .chapter{position:absolute;left:36px;right:0;top:44px;margin:0;opacity:0;visibility:hidden;transform:translateY(22px);
            transition:opacity .35s ease-out,transform .55s cubic-bezier(.16,1,.3,1),visibility 0s .35s}
            .story-on .story[data-step="0"] .chapter[data-c="0"],.story-on .story[data-step="1"] .chapter[data-c="1"],
            .story-on .story[data-step="2"] .chapter[data-c="2"],.story-on .story[data-step="3"] .chapter[data-c="3"]
            {opacity:1;visibility:visible;transform:none;transition-delay:0s}
            .story-on .scene-fit{display:block;position:relative;height:100%;min-height:0}
            .waves{position:absolute;inset:-10% -40%;width:180%;height:120%;opacity:.22;transform:translateX(calc(var(--p,0) * -22%))}
            .waves path{fill:none;stroke-width:1.4}
            .scene{position:absolute;left:50%;top:50%;width:560px;height:560px;transform:translate(-50%,-50%) scale(var(--s,1))}

            /* the notifications */
            .n{position:absolute;left:0;top:0;width:270px;min-height:58px;display:grid;grid-template-columns:10px minmax(0,1fr) auto;gap:4px 10px;align-items:center;
            padding:9px 12px;background:var(--sheet);border:1px solid var(--rule-2);border-radius:var(--r);box-shadow:0 6px 18px rgba(23,32,43,.10);
            font-size:12.5px;line-height:1.3;opacity:0;will-change:transform}
            .n i{width:10px;height:10px;border-radius:50%}
            .n-t{min-width:0}.n-t b{display:block;font-size:12px}.n-t span{display:block;color:var(--ink-2);white-space:nowrap;overflow:hidden;text-overflow:ellipsis}
            .n em{font-style:normal;font-weight:800;font-size:14px;font-stretch:112%;white-space:nowrap;position:relative}
            .n.own em::after{content:"";position:absolute;left:-3px;right:-3px;top:50%;height:2px;background:var(--bad);transform-origin:left;transform:scaleX(var(--strike,0))}
            .tagc{grid-column:2/-1;justify-self:start;font-size:11px;font-weight:700;letter-spacing:.04em;padding:1px 7px;border-radius:3px;
            background:color-mix(in srgb,var(--acc) 12%,transparent);color:var(--ink);opacity:var(--tag,0);max-height:calc(var(--tag,0) * 20px);overflow:hidden}
            .n.own .tagc{background:var(--bad-bg);color:var(--bad)}

            /* the rosette, drawn by the scroll */
            .story .scene svg.rosette{position:absolute;left:100px;top:100px;width:360px;height:360px;margin:0;opacity:var(--rv,0);
            transform:translateY(calc(var(--d,0) * -110px)) scale(calc(1 - var(--d,0) * .42));transform-origin:center}
            .story .scene svg.rosette polyline{stroke-dasharray:1;stroke-dashoffset:calc(1 - var(--c,0));stroke-width:calc(5px + var(--w) * 42px);transition:none}

            /* the printed month */
            .printed{position:absolute;left:60px;right:60px;top:300px;opacity:var(--d,0);transform:translateY(calc((1 - var(--d,0)) * 30px))}
            .printed .rm{font-size:64px;line-height:1;font-weight:800;font-stretch:var(--wide);letter-spacing:-.03em;text-align:center}
            .printed .rm small{font-size:.36em;vertical-align:.9em;margin-right:.12em}
            .printed .cap{display:block;text-align:center;color:var(--ink-2);font-size:13px;margin:6px 0 14px;letter-spacing:.06em}
            .printed .apps{display:grid;gap:5px;font-size:12.5px}
            .printed .apps div{display:grid;grid-template-columns:92px minmax(0,1fr) 54px;gap:10px;align-items:center}
            .printed .apps i{height:8px;border-radius:2px;transform-origin:left;transform:scaleX(calc(var(--to) * var(--d,0)))}
            .printed .apps b{text-align:right;font-weight:700}

            @media (max-width:860px){
            .stage{grid-template-columns:1fr;gap:12px;padding:40px 16px}
            .story-on .stage{grid-template-rows:auto minmax(0,1fr);align-items:stretch}
            .story-on .chapters{min-height:220px}
            .story-on .chapter{top:34px}
            .chapter h3{font-size:28px;margin:6px 0 8px}.chapter p{font-size:16px;margin-bottom:12px}
            .story-kicker{margin-bottom:12px}}
            @media (prefers-reduced-motion:reduce){.story-on .chapter{transition:none}.waves{transform:none}}
            @media (prefers-color-scheme:dark){.n{box-shadow:0 6px 18px rgba(0,0,0,.35)}.waves{opacity:.3}}
            """;

    /** The script that turns the scroll position into the picture. */
    static final String SCRIPT = """
            (function(){
            var story=document.querySelector('.story');if(!story)return;
            document.documentElement.classList.add('story-on');
            var reduce=window.matchMedia&&matchMedia('(prefers-reduced-motion: reduce)').matches;
            var cards=[].slice.call(story.querySelectorAll('.n')),fit=story.querySelector('.scene-fit'),out=story.querySelector('[data-story-total]');
            var pile=[[40,150,-9],[250,100,7],[120,250,-4],[270,300,10],[20,370,5],[230,420,-8],[110,40,4]];
            var own=cards.map(function(c){return c.classList.contains('own')});
            function seg(p,a,b){return Math.min(1,Math.max(0,(p-a)/(b-a)))}
            function ease(t){return t<.5?4*t*t*t:1-Math.pow(-2*t+2,3)/2}
            function lerp(a,b,t){return a+(b-a)*t}
            function fitScene(){var s=Math.min(1,fit.clientWidth/560,fit.clientHeight/560);story.style.setProperty('--s',Math.max(.4,s).toFixed(3))}
            var last=-1;
            function update(){
            var r=story.getBoundingClientRect(),span=story.offsetHeight-innerHeight,p=span>0?Math.min(1,Math.max(0,-r.top/span)):0;
            var step=p<.25?0:p<.57?1:p<.79?2:3;
            if(reduce)p=[.22,.57,.79,1][step];
            if(p===last)return;last=p;
            story.setAttribute('data-step',step);
            var b=ease(seg(p,.27,.42)),t=ease(seg(p,.45,.55)),c=ease(seg(p,.58,.72)),d=ease(seg(p,.8,.94));
            var j=0;
            cards.forEach(function(card,i){
            var a=ease(seg(p,i*.018,.13+i*.018)),q=pile[i];
            var x=lerp(q[0],q[0],a),y=lerp(-300-i*50,q[1],a),rot=lerp(q[2]*2.5,q[2],a),o=a,s=1;
            x=lerp(x,145,b);y=lerp(y,18+i*64,b);rot=lerp(rot,0,b);
            if(own[i]){x=lerp(x,470,t);rot=lerp(rot,9,t);o=o*(1-t)}else{y=lerp(y,50+j*64,t);j++}
            x=lerp(x,145,c);y=lerp(y,251,c);s=lerp(1,.12,c);o=o*(1-c);
            card.style.transform='translate('+x.toFixed(1)+'px,'+y.toFixed(1)+'px) rotate('+rot.toFixed(2)+'deg) scale('+s.toFixed(3)+')';
            card.style.opacity=o.toFixed(3)});
            var st=story.style;
            st.setProperty('--p',p.toFixed(4));st.setProperty('--tag',seg(p,.36,.46).toFixed(3));st.setProperty('--strike',ease(seg(p,.42,.48)).toFixed(3));
            st.setProperty('--rv',seg(p,.56,.62).toFixed(3));st.setProperty('--c',ease(seg(p,.6,.78)).toFixed(4));st.setProperty('--d',d.toFixed(4));
            if(out)out.textContent=Math.round(1284*d).toLocaleString('en-US')}
            var queued=false;
            function onScroll(){if(!queued){queued=true;requestAnimationFrame(function(){queued=false;update()})}}
            addEventListener('scroll',onScroll,{passive:true});
            addEventListener('resize',function(){fitScene();last=-1;update()});
            fitScene();update();
            document.querySelectorAll('a[href="#join"]').forEach(function(a){a.addEventListener('click',function(e){var dl=document.getElementById('join');
            if(dl){e.preventDefault();dl.open=true;dl.scrollIntoView({behavior:reduce?'auto':'smooth',block:'center'});var f=dl.querySelector('input');if(f)setTimeout(function(){f.focus({preventScroll:true})},reduce?0:500)}})});
            })();
            """;
}
