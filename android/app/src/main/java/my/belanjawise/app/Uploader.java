package my.belanjawise.app;

import android.content.Context;
import android.webkit.CookieManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Sends the waiting notifications to the server one by one, on a background thread, as the user who
 * is logged in in the app (the WebView's login cookie). A notification is removed from the outbox
 * only after the server answered; when the phone is offline or the server is asleep it stays and is
 * sent next time (the next notification, or when the app is opened).
 */
final class Uploader {

    /** Added to the user agent so the server knows the request comes from the app. */
    static final String AGENT = "BelanjaWiseApp/" + BuildConfig.VERSION_NAME;

    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor();
    /** A free server can take about a minute to wake up. */
    private static final int CONNECT_TIMEOUT_MS = 30_000;
    private static final int READ_TIMEOUT_MS = 90_000;

    private Uploader() {
    }

    /** Starts sending whatever is waiting (does nothing when the queue is empty). */
    static void flush(Context context) {
        Context app = context.getApplicationContext();
        WORKER.execute(() -> sendAll(app));
    }

    private static void sendAll(Context context) {
        Outbox.Item item;
        while ((item = Outbox.first(context)) != null) {
            String cookie;
            try {
                cookie = CookieManager.getInstance().getCookie(BuildConfig.SERVER_URL);
            } catch (RuntimeException noWebView) {
                return;
            }
            if (cookie == null || !cookie.contains("bw_session=")) {
                Notifier.loginNeeded(context);
                return;
            }
            String[] answer;
            try {
                answer = post(cookie, "text=" + Outbox.encode(item.text) + "&date=" + Outbox.encode(item.date)
                        + "&app=" + Outbox.encode(item.app) + "&key=" + Outbox.encode(item.key));
            } catch (IOException offline) {
                return; // try again later
            }
            int status = Integer.parseInt(answer[0]);
            if (status == 401) {
                Notifier.loginNeeded(context);
                return;
            }
            if (status >= 500) {
                return; // the server has a problem: keep it and try later
            }
            Outbox.removeFirst(context); // 200, or 400 (nothing to read): never send it again
            if (status == 200 && !"0".equals(jsonValue(answer[1], "imported"))) {
                Notifier.saved(context, jsonValue(answer[1], "title"), jsonValue(answer[1], "message"));
            }
        }
    }

    /** POSTs the form to /api/notifications; returns {status, body}. */
    private static String[] post(String cookie, String form) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(BuildConfig.SERVER_URL + "/api/notifications").openConnection();
        try {
            c.setConnectTimeout(CONNECT_TIMEOUT_MS);
            c.setReadTimeout(READ_TIMEOUT_MS);
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("POST");
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=utf-8");
            c.setRequestProperty("Cookie", cookie);
            c.setRequestProperty("User-Agent", AGENT);
            c.setRequestProperty("Accept-Language", Locale.getDefault().toLanguageTag());
            try (OutputStream out = c.getOutputStream()) {
                out.write(form.getBytes(StandardCharsets.UTF_8));
            }
            int status = c.getResponseCode();
            InputStream in = status >= 400 ? c.getErrorStream() : c.getInputStream();
            return new String[] {String.valueOf(status), in == null ? "" : read(in)};
        } finally {
            c.disconnect();
        }
    }

    private static String read(InputStream in) throws IOException {
        try (InputStream input = in) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            int n;
            while ((n = input.read(buffer)) > 0) {
                bytes.write(buffer, 0, n);
            }
            return bytes.toString("UTF-8");
        }
    }

    /**
     * One value from the server's small, flat JSON answer, read with String methods: a number, or a
     * string with \n, \" and \\ escapes undone. "" when missing.
     */
    static String jsonValue(String json, String key) {
        String marker = "\"" + key + "\":";
        int at = json.indexOf(marker);
        if (at < 0) {
            return "";
        }
        int i = at + marker.length();
        if (i < json.length() && json.charAt(i) != '"') {
            int end = i;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') {
                end++;
            }
            return json.substring(i, end).trim();
        }
        StringBuilder value = new StringBuilder();
        for (i = i + 1; i < json.length(); i++) {
            char ch = json.charAt(i);
            if (ch == '"') {
                break;
            }
            if (ch == '\\' && i + 1 < json.length()) {
                char next = json.charAt(++i);
                if (next == 'n') {
                    value.append('\n');
                } else if (next == 't') {
                    value.append('\t');
                } else if (next == 'u' && i + 4 < json.length()) {
                    value.append((char) Integer.parseInt(json.substring(i + 1, i + 5), 16));
                    i += 4;
                } else {
                    value.append(next);
                }
            } else {
                value.append(ch);
            }
        }
        return value.toString();
    }
}
