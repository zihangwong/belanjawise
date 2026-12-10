package belanjawise.web;

/**
 * The Android app's look: liquid glass over a soft mint ground. Every rule is scoped to body.app, so the
 * website keeps its polymer-note look and only pages opened inside the app change. Glass is nearly
 * clear: a light blur, a specular rim on the top-left edge, a softer one bottom-right, and an inner glow.
 * The tab bar and round buttons also bend what is behind them (an SVG displacement filter, which the
 * Android WebView supports; other browsers fall back to the plain blur). Day and night.
 */
final class Glass {

    private Glass() {
    }

    /** The app's bottom tabs: path, label, icon. The middle slot is the round ledger button. */
    private static final String[][] TABS = {
        {"/home", "Home", "home"}, {"/insights", "Insights", "chart"}, {"/transactions", "Transactions", "wallet"},
        {"/planning", "Planning", "gauge"}, {"/settings", "Me", "user"}
    };

    /** Lucide icons (ISC licence) used by the app shell and home page. */
    static final String SPRITE = "<svg width=\"0\" height=\"0\" style=\"position:absolute\" aria-hidden=\"true\"><defs>"
            + "<filter id=\"bw-refract\" x=\"0\" y=\"0\" width=\"100%\" height=\"100%\" color-interpolation-filters=\"sRGB\">"
            + "<feTurbulence type=\"fractalNoise\" baseFrequency=\"0.008 0.012\" numOctaves=\"2\" seed=\"7\" result=\"n\"/>"
            + "<feGaussianBlur in=\"n\" stdDeviation=\"2\" result=\"nb\"/>"
            + "<feDisplacementMap in=\"SourceGraphic\" in2=\"nb\" scale=\"34\" xChannelSelector=\"R\" yChannelSelector=\"G\"/>"
            + "</filter></defs>"
            + "<symbol id=\"i-home\" viewBox=\"0 0 24 24\"><path d=\"M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8\"/><path d=\"M3 10a2 2 0 0 1 .709-1.528l7-5.999a2 2 0 0 1 2.582 0l7 5.999A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z\"/></symbol>"
            + "<symbol id=\"i-chart\" viewBox=\"0 0 24 24\"><path d=\"M3 3v16a2 2 0 0 0 2 2h16\"/><path d=\"M18 17V9\"/><path d=\"M13 17V5\"/><path d=\"M8 17v-3\"/></symbol>"
            + "<symbol id=\"i-repeat\" viewBox=\"0 0 24 24\"><path d=\"m16 3 4 4-4 4\"/><path d=\"M20 7H4\"/><path d=\"m8 21-4-4 4-4\"/><path d=\"M4 17h16\"/></symbol>"
            + "<symbol id=\"i-user\" viewBox=\"0 0 24 24\"><path d=\"M19 21v-2a4 4 0 0 0-4-4H9a4 4 0 0 0-4 4v2\"/><circle cx=\"12\" cy=\"7\" r=\"4\"/></symbol>"
            + "<symbol id=\"i-wallet\" viewBox=\"0 0 24 24\"><path d=\"M19 7V4a1 1 0 0 0-1-1H5a2 2 0 0 0 0 4h15a1 1 0 0 1 1 1v4h-3a2 2 0 0 0 0 4h3a1 1 0 0 0 1-1v-2a1 1 0 0 0-1-1\"/><path d=\"M3 5v14a2 2 0 0 0 2 2h15a1 1 0 0 0 1-1v-4\"/></symbol>"
            + "<symbol id=\"i-plus\" viewBox=\"0 0 24 24\"><path d=\"M5 12h14\"/><path d=\"M12 5v14\"/></symbol>"
            + "<symbol id=\"i-gauge\" viewBox=\"0 0 24 24\"><path d=\"m12 14 4-4\"/><path d=\"M3.34 19a10 10 0 1 1 17.32 0\"/></symbol>"
            + "<symbol id=\"i-list\" viewBox=\"0 0 24 24\"><path d=\"M3 12h.01\"/><path d=\"M3 18h.01\"/><path d=\"M3 6h.01\"/><path d=\"M8 12h13\"/><path d=\"M8 18h13\"/><path d=\"M8 6h13\"/></symbol>"
            + "<symbol id=\"i-sparkle\" viewBox=\"0 0 24 24\"><path d=\"M12 3l1.9 5.1L19 10l-5.1 1.9L12 17l-1.9-5.1L5 10l5.1-1.9z\"/><path d=\"M19 15v4\"/><path d=\"M17 17h4\"/></symbol>"
            + "<symbol id=\"i-settings\" viewBox=\"0 0 24 24\"><path d=\"M12.22 2h-.44a2 2 0 0 0-2 2v.18a2 2 0 0 1-1 1.73l-.43.25a2 2 0 0 1-2 0l-.15-.08a2 2 0 0 0-2.73.73l-.22.38a2 2 0 0 0 .73 2.73l.15.1a2 2 0 0 1 1 1.72v.51a2 2 0 0 1-1 1.74l-.15.09a2 2 0 0 0-.73 2.73l.22.38a2 2 0 0 0 2.73.73l.15-.08a2 2 0 0 1 2 0l.43.25a2 2 0 0 1 1 1.73V20a2 2 0 0 0 2 2h.44a2 2 0 0 0 2-2v-.18a2 2 0 0 1 1-1.73l.43-.25a2 2 0 0 1 2 0l.15.08a2 2 0 0 0 2.73-.73l.22-.39a2 2 0 0 0-.73-2.73l-.15-.08a2 2 0 0 1-1-1.74v-.5a2 2 0 0 1 1-1.74l.15-.09a2 2 0 0 0 .73-2.73l-.22-.38a2 2 0 0 0-2.73-.73l-.15.08a2 2 0 0 1-2 0l-.43-.25a2 2 0 0 1-1-1.73V4a2 2 0 0 0-2-2z\"/><circle cx=\"12\" cy=\"12\" r=\"3\"/></symbol>"
            + "</svg>";

    /** One icon from the sprite. */
    static String icon(String name) {
        return "<svg class=\"gi\" aria-hidden=\"true\"><use href=\"#i-" + name + "\"/></svg>";
    }

    /** The soft colour behind the glass, fixed to the screen. */
    static final String BACKDROP = "<div class=\"g-bg\" aria-hidden=\"true\"><i class=\"b1\"></i><i class=\"b2\"></i>"
            + "<i class=\"b3\"></i><i class=\"b4\"></i></div>";

    /** A glass ring and a small glass bead, drawn in CSS, for the home hero. */
    static final String OBJECTS = "<div class=\"g-ring\" aria-hidden=\"true\"></div><div class=\"g-bead\" aria-hidden=\"true\"></div>";

    /** The floating glass tab bar; {@code here} marks the current tab. */
    static String tabBar(String lang, String here) {
        String path = here == null ? "/" : here.replaceFirst("\\?.*$", "");
        StringBuilder b = new StringBuilder("<nav class=\"g-tabs glass liquid\" aria-label=\"")
                .append(Html.esc(I18n.t(lang, "Main"))).append("\">");
        for (int i = 0; i < TABS.length; i++) {
            boolean on = path.equals(TABS[i][0]) || (i == 0 && ("/".equals(path) || "/money".equals(path)))
                    || (i == 1 && ("/advice".equals(path) || "/report".equals(path) || "/subscriptions".equals(path)))
                    || (i == 2 && "/add".equals(path));
            String label = I18n.t(lang, TABS[i][1]);
            if (i == 2) {
                b.append("<a class=\"g-ledger\" href=\"").append(TABS[i][0]).append("\" aria-label=\"").append(Html.esc(label))
                        .append('"').append(on ? " aria-current=\"page\"" : "").append("><span class=\"g-arc\"></span>")
                        .append(icon(TABS[i][2])).append("</a>");
                continue;
            }
            b.append("<a class=\"g-tab").append(on ? " on" : "").append("\" href=\"").append(TABS[i][0]).append('"')
                    .append(on ? " aria-current=\"page\"" : "").append('>').append(icon(TABS[i][2]))
                    .append("<span>").append(Html.esc(label)).append("</span></a>");
        }
        return b.append("</nav>").toString();
    }

    static final String CSS = """
            body.app{--mist:#f5f6f1;--mint:#3f9f7c;--mint-deep:#1f6b52;--mint-soft:#dcefe5;
            --b1:#86d4b4;--b2:#b5dcd8;--b3:#f1dcb2;--b4:#e4f1e9;--btn-a:#2f8466;--btn-b:#1d5c46;--orb-a:#3a8f71;--orb-b:#174a3a;
            --dk-a:rgba(40,112,86,.94);--dk-b:rgba(22,72,56,.96);
            --g-hi:rgba(255,255,255,.35);--g-top:rgba(255,255,255,.46);--g-mid:rgba(255,255,255,.16);--g-end:rgba(255,255,255,.30);
            --g-spec:rgba(255,255,255,.95);--g-spec2:rgba(255,255,255,.55);--g-glow:rgba(255,255,255,.38);--g-shadow:rgba(8,50,36,.20);
            --g-cell:rgba(255,255,255,.4);--blob:.42;
            background:var(--mist);padding-bottom:calc(112px + env(safe-area-inset-bottom))}
            @media (prefers-color-scheme:dark){body.app{--mist:#0a1311;--mint:#4fc896;--mint-deep:#7fe0b4;--mint-soft:#163329;
            --b1:#34c38f;--b2:#5bd1e6;--b3:#9be15d;--b4:#cdefe0;--btn-a:#22342e;--btn-b:#0b1311;--orb-a:#2c3f39;--orb-b:#0b1311;
            --dk-a:rgba(30,52,45,.82);--dk-b:rgba(6,14,12,.9);
            --g-hi:rgba(255,255,255,.08);--g-top:rgba(255,255,255,.13);--g-mid:rgba(255,255,255,.04);--g-end:rgba(255,255,255,.08);
            --g-spec:rgba(255,255,255,.42);--g-spec2:rgba(255,255,255,.14);--g-glow:rgba(255,255,255,.05);--g-shadow:rgba(0,0,0,.5);
            --g-cell:rgba(255,255,255,.06);--blob:.32}}
            body.app .g-bg{position:fixed;inset:0;z-index:-1;overflow:hidden;pointer-events:none}
            body.app .g-bg i{position:absolute;border-radius:50%;filter:blur(48px);opacity:var(--blob)}
            body.app .g-bg .b1{width:62vw;height:62vw;right:-14vw;top:12vh;background:var(--b1)}
            body.app .g-bg .b2{width:60vw;height:60vw;left:-24vw;top:46vh;background:var(--b2)}
            body.app .g-bg .b3{width:56vw;height:56vw;right:-10vw;top:70vh;background:var(--b3)}
            body.app .g-bg .b4{width:70vw;height:70vw;left:10vw;top:-24vh;background:var(--b4)}

            /* the glass itself */
            body.app .glass,body.app .card,body.app .tiles,body.app .flash,body.app .warn,body.app .dash-note{position:relative;border:0;border-radius:24px;
            background:radial-gradient(120% 60% at 20% 0%,var(--g-hi),transparent 60%),linear-gradient(135deg,var(--g-top),var(--g-mid) 55%,var(--g-end));
            -webkit-backdrop-filter:blur(8px) saturate(180%);backdrop-filter:blur(8px) saturate(180%);
            box-shadow:inset 1.5px 1.5px 0 var(--g-spec),inset -1px -1.5px 0 var(--g-spec2),inset 0 0 22px var(--g-glow),0 16px 32px -12px var(--g-shadow)}
            body.app .liquid{-webkit-backdrop-filter:blur(3px) saturate(190%);backdrop-filter:url(#bw-refract) blur(3px) saturate(190%)}
            body.app .glass.dark{color:#f3f7f5;background:radial-gradient(90% 55% at 15% 0%,rgba(124,203,166,.18),transparent 65%),
            linear-gradient(135deg,var(--dk-a),var(--dk-b));
            box-shadow:inset 1.5px 1.5px 0 rgba(255,255,255,.4),inset -1px -1px 0 rgba(255,255,255,.12),inset 0 0 26px rgba(124,203,166,.12),0 24px 40px -14px rgba(4,20,15,.55)}
            body.app .tiles{overflow:hidden}body.app .tile{border-color:rgba(255,255,255,.35)}
            body.app .warn{color:#a3342f;background:linear-gradient(135deg,rgba(255,238,232,.85),rgba(255,244,240,.6))}
            @media (prefers-color-scheme:dark){body.app .warn{color:var(--bad);background:linear-gradient(135deg,rgba(90,30,34,.6),rgba(90,30,34,.3))}}
            body.app .flash{padding:12px 16px;margin:0 0 16px}

            /* shell: brand only on top, tabs at the bottom */
            body.app .top{display:none}
                        body.app .top-in{padding:calc(6px + env(safe-area-inset-top)) 16px 0}
            body.app main{padding:calc(14px + env(safe-area-inset-top)) 16px 24px}
            body.app footer{background:transparent;border:0}body.app .foot-in{justify-content:center;font-size:13px}
            body.app .chap-rail{display:none}
            body.app .chap{margin-top:36px}
            body.app .chap-line{font-size:19px;line-height:1.3;font-weight:600;font-stretch:100%;letter-spacing:-.01em}
            body.app .chap-head .k{color:var(--mint-deep)}
            body.app .g-tab,body.app .g-ledger,body.app .g-cap,body.app .g-ai,body.app .g-qa a,body.app .g-round{text-decoration:none}
            body.app .g-cap{color:var(--ink)}
            body.app h1{font-stretch:100%;font-weight:700;letter-spacing:-.015em}
            body.app h2{letter-spacing:.06em}

            /* buttons and fields */
            body.app :is(button,.button):not(.link,.linkish,.chips *){border-radius:999px;border:0;color:#f3f7f5;
            background:linear-gradient(135deg,var(--btn-a),var(--btn-b));box-shadow:inset 1px 1px 0 rgba(255,255,255,.3),0 10px 20px -10px rgba(5,25,18,.6)}
            body.app :is(button,.button):not(.link,.linkish,.chips *)::before,
            body.app :is(button,.button):not(.link,.linkish,.chips *):not([aria-busy=true])::after{display:none}
            body.app :is(button,.button):not(.link,.linkish,.chips *):is(.secondary,.secondary:hover){color:var(--ink);
            background:linear-gradient(135deg,var(--g-top),var(--g-end));-webkit-backdrop-filter:blur(8px);backdrop-filter:blur(8px);
            box-shadow:inset 1.5px 1.5px 0 var(--g-spec),inset -1px -1px 0 var(--g-spec2),0 8px 18px -10px var(--g-shadow)}
            body.app .g-tabs a::after{display:none}
            body.app :is(button,.button):not(.link,.linkish,.chips *).danger{background:transparent;color:var(--bad);box-shadow:inset 0 0 0 1.5px var(--bad)}
            body.app input,body.app select,body.app textarea{border-radius:14px;border:0;background:var(--g-cell);
            box-shadow:inset 1px 1px 0 var(--g-spec2),inset 0 0 0 1px rgba(15,26,23,.08)}
            @media (prefers-color-scheme:dark){
            body.app input,body.app select,body.app textarea{box-shadow:inset 1px 1px 0 rgba(255,255,255,.12),inset 0 0 0 1px rgba(255,255,255,.1)}}

            /* tab bar */
            body.app .g-tabs{position:fixed;left:12px;right:12px;bottom:calc(14px + env(safe-area-inset-bottom));z-index:20;height:72px;
            border-radius:36px;display:flex;flex-wrap:nowrap;align-items:center;justify-content:space-around;padding:0 6px;max-width:520px;
            width:auto;margin:0 auto;overflow:visible;-webkit-mask-image:none;mask-image:none}
            body.app .g-tab{flex:1;max-width:76px;display:flex;flex-direction:column;align-items:center;gap:3px;padding:7px 0 5px;border-radius:22px;
            color:var(--ink-2);text-decoration:none;font-size:10.5px;font-weight:600;line-height:1.1;min-width:0}
            body.app .g-tab span{max-width:72px;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
            body.app .g-tab.on{color:var(--mint-deep);background:linear-gradient(135deg,var(--g-top),var(--g-mid));
            box-shadow:inset 1px 1px 0 var(--g-spec),inset -1px -1px 0 var(--g-spec2)}
            body.app .g-ledger{position:relative;width:62px;height:62px;flex:none;border-radius:50%;display:grid;place-items:center;color:#e9fff4;
            background:radial-gradient(circle at 35% 30%,var(--orb-a),var(--orb-b) 70%);
            box-shadow:inset 1.5px 1.5px 0 rgba(255,255,255,.35),0 12px 24px -8px rgba(5,25,18,.6),0 0 0 4px rgba(255,255,255,.3)}
            body.app .g-arc{position:absolute;inset:9px;border-radius:50%;background:conic-gradient(from 200deg,#7ce0b2 0 70%,rgba(124,224,178,.15) 70%);
            -webkit-mask:radial-gradient(circle,transparent calc(50% - 3px),#000 calc(50% - 2px));mask:radial-gradient(circle,transparent calc(50% - 3px),#000 calc(50% - 2px))}
            body.app .g-ledger[aria-current]{box-shadow:inset 1.5px 1.5px 0 rgba(255,255,255,.35),0 0 0 4px var(--mint),0 0 18px rgba(124,224,178,.6)}
            body.app .gi{width:22px;height:22px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round;flex:none}
            body.app .g-ledger .gi{width:20px;height:20px}

            /* home */
            .g-home{display:flex;flex-direction:column;gap:16px;margin-bottom:24px}
            .g-head{display:flex;justify-content:space-between;align-items:flex-start;gap:12px}
            .g-brand{display:flex;align-items:center;gap:6px;font-size:11px;font-weight:700;letter-spacing:.12em}
            .g-brand i{width:5px;height:5px;border-radius:50%;background:var(--mint)}
            .g-brand em{font-family:Georgia,"Times New Roman",serif;font-weight:400;letter-spacing:0;color:var(--muted);font-size:14px}
            body.app .g-hello{font-size:26px;line-height:1.15;margin:6px 0 4px}
            .g-round{width:44px;height:44px;border-radius:22px;display:grid;place-items:center;color:var(--ink);flex:none}
            .g-hero{position:relative;min-height:190px}
            .g-spend{position:relative;z-index:1;width:min(64%,250px);min-height:180px;border-radius:28px;padding:18px 18px 16px;
            display:flex;flex-direction:column;justify-content:space-between;gap:10px}
            .g-spend .k{display:flex;align-items:center;gap:6px;font-size:13px;font-weight:500;color:#9db3aa}
            .g-spend .rm{font-size:clamp(34px,11vw,44px);font-weight:600;letter-spacing:-.03em;line-height:1.05;white-space:nowrap}
            .g-spend .rm small{font-size:.42em;letter-spacing:0;margin-right:2px}
            .g-spend .rm sub{font-size:.48em;vertical-align:baseline;letter-spacing:0}
            .g-spend .d{display:inline-block;padding:4px 8px;border-radius:8px;font-size:11px;font-weight:500;line-height:1.35;color:#f3f7f5;
            background:rgba(255,255,255,.1);box-shadow:inset 0 0 0 1px rgba(255,255,255,.12)}
            .g-spend .trend{display:flex;align-items:flex-end;justify-content:space-between;gap:8px}
            .g-spend svg{flex:none}
            .g-ring{position:absolute;width:42%;max-width:170px;aspect-ratio:1;right:2%;top:-12px;border-radius:50%;transform:rotate(-24deg) scaleX(.62);
            background:conic-gradient(from 120deg,rgba(255,255,255,.95),rgba(130,214,175,.55),rgba(47,167,122,.5),rgba(255,255,255,.9),rgba(160,225,200,.45),rgba(255,255,255,.95));
            -webkit-mask:radial-gradient(circle,transparent 54%,#000 55.5%);mask:radial-gradient(circle,transparent 54%,#000 55.5%);
            filter:drop-shadow(0 18px 18px rgba(20,90,60,.25))}
            .g-bead,.g-orb{position:absolute;border-radius:50%;
            background:radial-gradient(circle at 32% 26%,#fff 0 6%,rgba(255,255,255,.55) 14%,rgba(160,228,198,.45) 40%,rgba(47,167,122,.55) 78%,rgba(20,112,79,.65));
            box-shadow:inset -8px -12px 20px rgba(20,112,79,.35),inset 6px 8px 14px rgba(255,255,255,.7),0 16px 26px -12px rgba(20,90,60,.45)}
            .g-bead{width:38px;height:38px;right:6%;top:76px}
            .g-fore{position:absolute;right:0;bottom:4px;width:34%;text-align:left}
            .g-fore span{display:block;font-size:11px;font-weight:500;color:var(--muted)}
            .g-fore b{font-size:17px;font-weight:600}
            .g-qa{display:flex;flex-wrap:nowrap;justify-content:space-between;padding:14px 6px 12px;width:auto;margin:0;overflow:visible;
            -webkit-mask-image:none;mask-image:none}
            .g-qa a{flex:1;display:flex;flex-direction:column;align-items:center;gap:8px;font-size:12px;font-weight:500;color:var(--ink);
            text-decoration:none;text-align:center;line-height:1.2;min-height:44px}
            .g-login{display:flex;flex-direction:column;gap:16px;max-width:460px;margin:0 auto}
            .g-login-hero{position:relative;min-height:160px;padding-top:8px}
            .g-login-hero .g-hello{font-size:30px;width:68%;margin-top:28px}
            .g-login-hero p{margin:0;width:62%}
            .g-login-card{padding:20px 18px}
            .g-login-card h2{margin:0 0 6px;font-size:20px;text-transform:none;letter-spacing:-.01em;font-stretch:100%}
            .g-login-card form{display:flex;flex-direction:column;gap:6px}
            .g-login-card label{font-size:13px;font-weight:500;color:var(--ink-2);margin-top:6px}
            .g-login-card button{margin-top:12px;min-height:48px}
            .g-login-card details{margin-top:16px;border-top:1px solid var(--g-spec2);padding-top:12px}
            .g-login-card summary{cursor:pointer;font-weight:600;font-size:14px;min-height:32px;display:flex;align-items:center}
            .g-login-card .hint{font-size:12px;color:var(--muted);margin:4px 0 0}
            .g-apps{list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:8px}
            .g-apps li{display:flex;align-items:center;gap:6px;padding:6px 12px;border-radius:999px;font-size:12px;font-weight:500}
            .g-apps i{width:7px;height:7px;border-radius:50%}
            .g-login-note{margin:-6px 0 0}
            .g-safe{padding:16px 18px;display:flex;flex-direction:column;gap:4px}
            .g-safe-top{display:flex;justify-content:space-between;align-items:center}
            .g-safe h2{margin:0;font-size:12px;font-weight:500;color:var(--muted);text-transform:none;letter-spacing:0;font-stretch:100%}
            .g-est{font-size:11px;font-weight:500;padding:2px 8px;border-radius:999px;background:var(--g-cell);color:var(--muted)}
            .g-safe .big{font-size:34px;font-weight:700;letter-spacing:-.03em;line-height:1.1;color:var(--mint-deep)}
            .g-safe.neg .big{color:var(--bad)}
            .g-safe .ln{margin:0;font-size:13px;color:var(--ink-2)}
            .g-safe .g-fast{color:var(--bad);font-weight:500}.g-safe .g-fast:before{content:"\\26A0\\FE0E  "}
            .g-split{display:flex;gap:2px;height:10px;margin:10px 0 6px;border-radius:5px;overflow:hidden}
            .g-split i{display:block;min-width:0}
            .g-safe .s{background:var(--ink)}.g-safe .b{background:var(--warn)}.g-safe .l{background:var(--mint)}
            .g-key{list-style:none;margin:0;padding:0;display:flex;flex-wrap:wrap;gap:4px 14px;font-size:12px;color:var(--ink-2)}
            .g-key a{color:inherit;text-decoration:none}
            .g-key i{display:inline-block;width:8px;height:8px;border-radius:2px;margin-right:6px}
            .g-key b{font-weight:600;color:var(--ink)}
            .g-safe .from{margin:4px 0 0;font-size:11px;color:var(--muted)}
            .g-ai{display:block;padding:16px 18px;min-height:128px;overflow:hidden;color:var(--ink);text-decoration:none}
            .g-ai .g-orb{width:92px;height:92px;right:22px;top:18px}
            .g-ai .txt{position:relative;z-index:1;width:62%;display:flex;flex-direction:column;gap:4px}
            .g-ai .lab{display:flex;align-items:center;gap:6px;font-size:11px;font-weight:500;color:var(--muted)}
            .g-ai .lab .gi{width:14px;height:14px;color:var(--mint)}
            .g-ai .ttl{font-size:17px;font-weight:600;line-height:1.25}
            .g-ai .ln{font-size:13px;color:var(--ink-2)}
            .g-ai .fig{font-size:22px;font-weight:600;letter-spacing:-.02em;color:var(--mint-deep)}
            .g-sec{display:flex;justify-content:space-between;align-items:center}
            .g-sec h2{margin:0;font-size:17px;text-transform:none;letter-spacing:-.005em;font-stretch:100%;font-weight:600;display:flex;gap:8px;align-items:center}
            .g-live{display:inline-flex;align-items:center;gap:5px;padding:2px 8px;border-radius:999px;font-size:11px;font-weight:500;
            background:var(--mint-soft);color:var(--mint-deep);letter-spacing:0}
            .g-live:before{content:"";width:6px;height:6px;border-radius:50%;background:var(--mint)}
            .g-sec a{font-size:13px;font-weight:500;color:var(--muted);text-decoration:none}
            .g-cards{display:flex;gap:12px;overflow-x:auto;margin:-14px -16px -18px;padding:14px 16px 18px;scroll-snap-type:x mandatory;scrollbar-width:none}
            .g-cards::-webkit-scrollbar{display:none}
            .g-cap{flex:none;width:150px;min-height:150px;padding:14px;display:flex;flex-direction:column;justify-content:space-between;gap:8px;
            scroll-snap-align:start;overflow:hidden}
            .g-cap:before{content:"";position:absolute;inset:0;border-radius:inherit;pointer-events:none;
            background:linear-gradient(180deg,color-mix(in srgb,var(--app) 24%,transparent),transparent 75%)}
            .g-cap>*{position:relative}
            .g-app{display:inline-flex;align-items:center;gap:6px;padding:4px 9px;border-radius:999px;background:rgba(255,255,255,.75);
            font-size:11px;font-weight:500;width:max-content;max-width:100%;color:#17202b}
            .g-app i{width:7px;height:7px;border-radius:50%;background:var(--app);flex:none}
            .g-cap .m{font-size:14px;font-weight:500;line-height:1.3;overflow:hidden;display:-webkit-box;-webkit-line-clamp:2;-webkit-box-orient:vertical}
            .g-cap .a{font-size:22px;font-weight:600;letter-spacing:-.02em}
            .g-cap .w{font-size:11px;color:var(--muted)}
            """;
}
