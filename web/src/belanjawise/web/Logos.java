package belanjawise.web;

import belanjawise.PaymentApp;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Merchant and payment-app recognition: the real logo of a known merchant or app, drawn bare on light
 * pages and on a round white disc on dark pages, or a thin line glyph of the category when there is no
 * logo. The logo files live in the logos folder next to this class (see logos/SOURCES.md) and are served
 * at /logos/name; only the names in FILES can be asked for.
 */
final class Logos {

    private Logos() {
    }

    /** Every logo file that may be served. */
    static final String[] FILES = {"7eleven.png", "airasia.svg", "apple.svg", "cimb.png", "grab.svg", "icloud.svg", "maxis.png",
        "maybank.png", "netflix.svg", "openai.svg", "rapidkl.png", "shopee.svg", "spotify.svg", "tealive.png", "tng.png",
        "unifi.png", "uniqlo.svg", "zus.png"};

    /** Words in a merchant's name (lower case) and the logo they stand for; the first match wins. */
    private static final String[][] MERCHANTS = {
        {"grab", "grab.svg"}, {"zus", "zus.png"}, {"tealive", "tealive.png"}, {"touch 'n go", "tng.png"}, {"touch n go", "tng.png"},
        {"unifi", "unifi.png"}, {"maxis", "maxis.png"}, {"spotify", "spotify.svg"}, {"netflix", "netflix.svg"},
        {"icloud", "icloud.svg"}, {"apple", "icloud.svg"}, {"chatgpt", "openai.svg"}, {"openai", "openai.svg"},
        {"rapid", "rapidkl.png"}, {"uniqlo", "uniqlo.svg"}, {"7-eleven", "7eleven.png"}, {"7eleven", "7eleven.png"},
        {"airasia", "airasia.svg"}, {"shopee", "shopee.svg"}, {"maybank", "maybank.png"}, {"cimb", "cimb.png"}};

    /** Line glyphs (24 by 24, stroked) by category code, plus a few extra kinds. */
    private static final String[][] GLYPHS = {
        {"FOOD", "<path d=\"M7 3v8a2 2 0 0 0 2 2v8M5 3v5M9 3v5M17 21V3c-2 1-3 4-3 7h3\"/>"},
        {"TRANSPORT", "<path d=\"M5 16V11l2-5h10l2 5v5\"/><path d=\"M4 16h16v2H4z\"/>"},
        {"SHOPPING", "<path d=\"M5 8h14l-1 12H6z\"/><path d=\"M9 8V6a3 3 0 0 1 6 0v2\"/>"},
        {"BILLS", "<path d=\"M6 3h12v18l-3-2-3 2-3-2-3 2z\"/><path d=\"M9 8h6M9 12h6\"/>"},
        {"ENTERTAINMENT", "<path d=\"M4 8a2 2 0 0 0 0 4v4h16v-4a2 2 0 0 0 0-4V4H4z\"/>"},
        {"TRANSFER_OUT", "<path d=\"M5 9h13l-3-3M19 15H6l3 3\"/>"},
        {"INTERNAL", "<path d=\"M5 9h13l-3-3M19 15H6l3 3\"/>"},
        {"INCOME", "<path d=\"M12 19V5M6 11l6-6 6 6\"/>"},
        {"CASH", "<rect x=\"3\" y=\"6.5\" width=\"18\" height=\"11\" rx=\"2.5\"/><circle cx=\"12\" cy=\"12\" r=\"2.4\"/>"},
        {"BANK", "<path d=\"M3 10h18L12 4z\"/><path d=\"M5 10v8M10 10v8M14 10v8M19 10v8M3 20h18\"/>"},
        {"WALLET", "<rect x=\"3\" y=\"6\" width=\"18\" height=\"13\" rx=\"3\"/><path d=\"M16 12.5h2\"/>"},
        {"MANUAL", "<path d=\"M4 20h4L19 9l-4-4L4 16z\"/><path d=\"m13.5 6.5 4 4\"/>"},
        {"REPEAT", "<path d=\"m17 2 4 4-4 4\"/><path d=\"M3 11v-1a4 4 0 0 1 4-4h14\"/><path d=\"m7 22-4-4 4-4\"/><path d=\"M21 13v1a4 4 0 0 1-4 4H3\"/>"},
        {"FIT", "<path d=\"M6 8v8M18 8v8M3 10v4M21 10v4M6 12h12\"/>"},
        {"OTHER", "<circle cx=\"7\" cy=\"12\" r=\"1\"/><circle cx=\"12\" cy=\"12\" r=\"1\"/><circle cx=\"17\" cy=\"12\" r=\"1\"/>"}};

    /** The logo file for a merchant's name, or null when it is not one BelanjaWise knows. */
    static String fileFor(String merchant) {
        if (merchant == null) {
            return null;
        }
        String m = merchant.toLowerCase();
        for (int i = 0; i < MERCHANTS.length; i++) {
            if (m.contains(MERCHANTS[i][0])) {
                return MERCHANTS[i][1];
            }
        }
        return null;
    }

    /** The logo file for a payment-app code, or null (Manual, banks without a logo). */
    static String appFile(String app) {
        if (PaymentApp.MAE.equals(app)) {
            return "maybank.png";
        } else if (PaymentApp.CIMB.equals(app)) {
            return "cimb.png";
        } else if (PaymentApp.TNG.equals(app)) {
            return "tng.png";
        } else if (PaymentApp.SHOPEEPAY.equals(app)) {
            return "shopee.svg";
        } else if (PaymentApp.GRABPAY.equals(app)) {
            return "grab.svg";
        }
        return null;
    }

    /** A logo as a round mark (bare on light, on a white disc on dark); size is "", "big" or "sm". */
    static String mark(String file, String size) {
        return "<span class=\"lg" + (size.isEmpty() ? "" : " " + size) + "\" aria-hidden=\"true\"><img src=\"/logos/" + file
                + "\" alt=\"\" loading=\"lazy\" data-l=\"" + file.substring(0, file.indexOf('.')) + "\"></span>";
    }

    /** A thin line glyph for a kind (a category code, CASH, BANK, WALLET, MANUAL, REPEAT...). */
    static String glyph(String kind, String size) {
        String path = GLYPHS[GLYPHS.length - 1][1];
        for (int i = 0; i < GLYPHS.length; i++) {
            if (GLYPHS[i][0].equals(kind)) {
                path = GLYPHS[i][1];
            }
        }
        return "<span class=\"lg gl" + (size.isEmpty() ? "" : " " + size) + "\" aria-hidden=\"true\"><svg viewBox=\"0 0 24 24\" "
                + "fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.6\" stroke-linecap=\"round\" stroke-linejoin=\"round\">"
                + path + "</svg></span>";
    }

    /** The merchant's logo, or the glyph of its category. */
    static String merchant(String name, String category, String size) {
        String file = fileFor(name);
        return file != null ? mark(file, size) : glyph(category == null ? "OTHER" : category, size);
    }

    /** The paying app as a small inline logo (its name for screen readers), or its name when there is no logo. */
    static String appTag(String app) {
        String file = appFile(app);
        String label = Html.esc(PaymentApp.label(app));
        return file == null ? label : "<img class=\"appt\" src=\"/logos/" + file + "\" alt=\"" + label + "\" title=\"" + label
                + "\" loading=\"lazy\" data-l=\"" + file.substring(0, file.indexOf('.')) + "\">";
    }

    /** The bytes of a logo file, or null when the name is not in FILES or the file cannot be read. */
    static byte[] bytes(String name) {
        boolean known = false;
        for (int i = 0; i < FILES.length; i++) {
            known = known || FILES[i].equals(name);
        }
        if (!known) {
            return null;
        }
        try (InputStream in = Logos.class.getResourceAsStream("logos/" + name)) {
            if (in != null) {
                return in.readAllBytes();
            }
        } catch (IOException e) {
            // fall through to the source folder
        }
        String[] roots = {"web/src/belanjawise/web/logos/", "../web/src/belanjawise/web/logos/"};
        for (int i = 0; i < roots.length; i++) {
            Path p = Path.of(roots[i] + name);
            try {
                if (Files.isRegularFile(p)) {
                    return Files.readAllBytes(p);
                }
            } catch (IOException e) {
                // try the next folder
            }
        }
        return null;
    }

    /** The content type for a logo file name. */
    static String type(String name) {
        return name.endsWith(".svg") ? "image/svg+xml" : "image/png";
    }

    /** Styles for logos and glyphs: bare on light, a round disc on dark (the disc colours come from the theme). */
    static final String CSS = """
            .lg{width:36px;height:36px;flex:none;display:grid;place-items:center;border-radius:50%;background:var(--lg-bg);overflow:hidden}
            .lg img{display:block;width:var(--lg-fit);height:var(--lg-fit);object-fit:contain}
            .lg img[data-l=tng],.lg img[data-l=rapidkl]{width:var(--lg-fit-w);height:var(--lg-fit-w)}
            .lg img[data-l=maybank],.lg img[data-l=zus]{width:var(--lg-fit-full);height:var(--lg-fit-full)}
            .lg img[data-l=openai],.lg img[data-l=apple]{filter:var(--lg-mono)}
            .lg.gl{background:var(--lg-gl-bg);color:var(--muted)}
            .lg.gl svg{width:var(--lg-gl-fit);height:var(--lg-gl-fit)}
            .lg.big{width:42px;height:42px}.lg.sm{width:28px;height:28px}
            .appt{display:inline-block;width:var(--appt-w);height:var(--appt-h);max-width:46px;vertical-align:-3px;object-fit:contain;
            border-radius:var(--appt-r);background:var(--lg-bg);padding:var(--appt-pad)}
            .appt[data-l=maybank]{padding:0}
            .sr{position:absolute;width:1px;height:1px;overflow:hidden;clip:rect(0 0 0 0);white-space:nowrap}
            """;
}
