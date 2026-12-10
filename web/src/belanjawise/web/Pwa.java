package belanjawise.web;

import java.io.ByteArrayOutputStream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;

/**
 * What makes BelanjaWise installable on a phone's home screen (a Progressive Web App): the web app
 * manifest, a small service worker that shows an offline page when there is no connection, and
 * the app icon. The manifest also registers BelanjaWise as a share target, so text shared from
 * another app (a payment receipt, a copied notification) opens the import form.
 *
 * The icon is drawn here and encoded as PNG by hand (zlib from java.util.zip), so no image
 * library or desktop graphics are needed on the server.
 */
public final class Pwa {

    /** Obsidian: the installed app's splash screen and title bar (the pages then follow the light or dark theme). */
    public static final String THEME_COLOR = "#101110";

    // the icon: obsidian ground (--obsidian) with electric lime bars (--lime), the design's accent
    private static final int BRAND_R = 0x10;
    private static final int BRAND_G = 0x11;
    private static final int BRAND_B = 0x10;
    private static final int MARK_R = 0xba;
    private static final int MARK_G = 0xf7;
    private static final int MARK_B = 0x6b;

    private static byte[] icon192;
    private static byte[] icon512;

    private Pwa() {
    }

    /** The web app manifest (JSON) in the user's language. */
    public static String manifest(String lang) {
        return "{\"name\":\"BelanjaWise\",\"short_name\":\"BelanjaWise\","
                + "\"description\":\"" + jsonText(I18n.t(lang, "All your payment apps in one ledger.")) + "\","
                + "\"lang\":\"" + I18n.htmlLang(lang) + "\",\"start_url\":\"/home?source=pwa\",\"scope\":\"/\","
                + "\"display\":\"standalone\",\"background_color\":\"" + THEME_COLOR + "\",\"theme_color\":\"" + THEME_COLOR + "\","
                + "\"icons\":["
                + "{\"src\":\"/icon-192.png\",\"sizes\":\"192x192\",\"type\":\"image/png\",\"purpose\":\"any\"},"
                + "{\"src\":\"/icon-512.png\",\"sizes\":\"512x512\",\"type\":\"image/png\",\"purpose\":\"any\"},"
                + "{\"src\":\"/icon-512.png\",\"sizes\":\"512x512\",\"type\":\"image/png\",\"purpose\":\"maskable\"}],"
                + "\"share_target\":{\"action\":\"/share\",\"method\":\"GET\","
                + "\"params\":{\"title\":\"title\",\"text\":\"text\",\"url\":\"url\"}},"
                + "\"shortcuts\":[{\"name\":\"" + jsonText(I18n.t(lang, "Paste notifications")) + "\",\"url\":\"/add#paste\"}]}";
    }

    /**
     * The service worker: keeps a copy of the offline page and shows it when a page can't be loaded.
     * Everything else always comes from the network, so nobody's data is ever cached on the phone.
     */
    public static String serviceWorker() {
        return "const CACHE='bw-offline-v1';\n"
                + "self.addEventListener('install',e=>{e.waitUntil(caches.open(CACHE).then(c=>c.add('/offline')));"
                + "self.skipWaiting();});\n"
                + "self.addEventListener('activate',e=>{e.waitUntil(caches.keys().then(keys=>Promise.all("
                + "keys.filter(k=>k!==CACHE).map(k=>caches.delete(k)))).then(()=>self.clients.claim()));});\n"
                + "self.addEventListener('fetch',e=>{if(e.request.mode!=='navigate')return;"
                + "e.respondWith(fetch(e.request).catch(()=>caches.match('/offline')));});\n";
    }

    /** The 192 x 192 PNG icon. */
    public static synchronized byte[] icon192() {
        if (icon192 == null) {
            icon192 = icon(192);
        }
        return icon192;
    }

    /** The 512 x 512 PNG icon. */
    public static synchronized byte[] icon512() {
        if (icon512 == null) {
            icon512 = icon(512);
        }
        return icon512;
    }

    /**
     * A square icon: obsidian with three lime rounded bars of rising height (a small bar chart),
     * kept inside the middle 60% so it also works as a maskable (cut to a circle) icon.
     */
    static byte[] icon(int size) {
        int[] rgba = new int[size * size];
        double[][] bars = {
            // x, y top, width, height as fractions of the icon
            {0.27, 0.52, 0.12, 0.23},
            {0.44, 0.40, 0.12, 0.35},
            {0.61, 0.27, 0.12, 0.48},
        };
        int samples = 4;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                int inside = 0;
                for (int sy = 0; sy < samples; sy++) {
                    for (int sx = 0; sx < samples; sx++) {
                        double x = (px + (sx + 0.5) / samples) / size;
                        double y = (py + (sy + 0.5) / samples) / size;
                        for (int b = 0; b < bars.length; b++) {
                            if (inRoundedRect(x, y, bars[b][0], bars[b][1], bars[b][2], bars[b][3], 0.035)) {
                                inside++;
                                break;
                            }
                        }
                    }
                }
                double mark = inside / (double) (samples * samples);
                int r = (int) Math.round(BRAND_R + (MARK_R - BRAND_R) * mark);
                int g = (int) Math.round(BRAND_G + (MARK_G - BRAND_G) * mark);
                int bl = (int) Math.round(BRAND_B + (MARK_B - BRAND_B) * mark);
                rgba[py * size + px] = (r << 24) | (g << 16) | (bl << 8) | 0xff;
            }
        }
        return png(size, size, rgba);
    }

    private static boolean inRoundedRect(double x, double y, double left, double top, double w, double h, double r) {
        if (x < left || x > left + w || y < top || y > top + h) {
            return false;
        }
        double cx = Math.max(left + r, Math.min(x, left + w - r));
        double cy = Math.max(top + r, Math.min(y, top + h - r));
        double dx = x - cx;
        double dy = y - cy;
        return dx * dx + dy * dy <= r * r;
    }

    /** Encodes RGBA pixels (0xRRGGBBAA, row by row) as a PNG file. */
    static byte[] png(int width, int height, int[] rgba) {
        byte[] raw = new byte[height * (1 + width * 4)];
        int p = 0;
        for (int y = 0; y < height; y++) {
            raw[p++] = 0; // filter: none
            for (int x = 0; x < width; x++) {
                int c = rgba[y * width + x];
                raw[p++] = (byte) (c >>> 24);
                raw[p++] = (byte) (c >>> 16);
                raw[p++] = (byte) (c >>> 8);
                raw[p++] = (byte) c;
            }
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        while (!deflater.finished()) {
            int n = deflater.deflate(buffer);
            compressed.write(buffer, 0, n);
        }
        deflater.end();

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1a, '\n'}, 0, 8);
        byte[] header = new byte[13];
        putInt(header, 0, width);
        putInt(header, 4, height);
        header[8] = 8; // bits per channel
        header[9] = 6; // RGBA
        chunk(out, "IHDR", header);
        chunk(out, "IDAT", compressed.toByteArray());
        chunk(out, "IEND", new byte[0]);
        return out.toByteArray();
    }

    private static void chunk(ByteArrayOutputStream out, String type, byte[] data) {
        byte[] length = new byte[4];
        putInt(length, 0, data.length);
        out.write(length, 0, 4);
        byte[] typeBytes = type.getBytes(java.nio.charset.StandardCharsets.US_ASCII);
        out.write(typeBytes, 0, 4);
        out.write(data, 0, data.length);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        byte[] sum = new byte[4];
        putInt(sum, 0, (int) crc.getValue());
        out.write(sum, 0, 4);
    }

    private static void putInt(byte[] b, int at, int v) {
        b[at] = (byte) (v >>> 24);
        b[at + 1] = (byte) (v >>> 16);
        b[at + 2] = (byte) (v >>> 8);
        b[at + 3] = (byte) v;
    }

    private static String jsonText(String s) {
        return belanjawise.AIHelper.escapeJson(s);
    }
}
