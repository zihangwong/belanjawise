package belanjawise.web;

/**
 * Draws the guilloche rosette of the "polymer note" look: the fine engraved line pattern printed on
 * ringgit notes. Each payment app is one ink strand; all strands share one ring and weave into a single
 * rosette, which is the picture of "every app in one ledger". Pure SVG, generated here, no image files.
 */
public final class Note {

    /** Ink variable names, one per strand, in the order of the six apps on the login page. */
    static final String[] INKS = {"--ink-tng", "--ink-shopee", "--ink-grab", "--ink-boost", "--ink-mae", "--ink-cimb"};

    private Note() {
    }

    /**
     * The full rosette for the login page.
     *
     * @param animate adds the class that draws each strand in once on load
     */
    public static String rosette(boolean animate) {
        return rosette(animate, null);
    }

    /**
     * The rosette with each strand's weight (0 to 1, in INKS order) given as the CSS variable --w, so a
     * strand is drawn as thick as that app's share of the spending.
     */
    public static String rosette(boolean animate, double[] weights) {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg class=\"rosette").append(animate ? " draw" : "")
                .append("\" viewBox=\"-600 -600 1200 1200\" aria-hidden=\"true\" focusable=\"false\">");
        // each app gets its own wavy ring at a slightly different radius and phase, so the six inks cross
        // each other and weave into one band; a shared inner band ties them together in the middle
        for (int k = 0; k < INKS.length; k++) {
            svg.append("<g class=\"strand s").append(k).append("\" style=\"--strand:var(").append(INKS[k]).append(')');
            if (weights != null) {
                svg.append(";--w:").append(String.format(java.util.Locale.ROOT, "%.3f", weights[k]));
            }
            svg.append("\">");
            svg.append(band(330 + k * 26, 105, 16, k * 0.42, k * 0.9, 640));
            svg.append(band(170 + k * 7, 52, 8, k * (Math.PI * 2 / 8) / INKS.length, k * 0.5, 360));
            svg.append("</g>");
        }
        // engraved frame rings
        svg.append("<circle class=\"ring\" r=\"590\"/><circle class=\"ring thin\" r=\"572\"/>")
                .append("<circle class=\"ring thin\" r=\"100\"/>");
        return svg.append("</svg>").toString();
    }

    /** A small one-colour rosette used as the BelanjaWise mark in the top bar. */
    public static String mark() {
        StringBuilder svg = new StringBuilder();
        svg.append("<svg class=\"mark-svg\" viewBox=\"-600 -600 1200 1200\" aria-hidden=\"true\" focusable=\"false\">");
        for (int k = 0; k < 3; k++) {
            svg.append(band(390, 170, 9, k * (Math.PI * 2 / 9) / 3, 0.0, 180));
        }
        return svg.append("<circle class=\"ring\" r=\"575\"/></svg>").toString();
    }

    /**
     * One closed wavy line around the centre: radius = base + amp * cos(lobes * t + phase), with a slow
     * twist so neighbouring lines cross like engraving.
     */
    static String band(double base, double amp, int lobes, double phase, double twist, int points) {
        StringBuilder p = new StringBuilder("<polyline points=\"");
        for (int i = 0; i <= points; i++) {
            double t = Math.PI * 2 * i / points;
            double r = base + amp * Math.cos(lobes * t + phase) + amp * 0.18 * Math.cos((lobes * 2 + 1) * t + twist);
            long x = Math.round(r * Math.cos(t));
            long y = Math.round(r * Math.sin(t));
            if (i > 0) {
                p.append(' ');
            }
            p.append(x).append(',').append(y);
        }
        return p.append("\" pathLength=\"1\"/>").toString();
    }
}
