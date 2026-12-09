package belanjawise.web;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import belanjawise.AIHelper;

/**
 * Keeps the data/ text files in a Supabase table, so the data survives when a cloud server restarts.
 *
 * The table (see web/supabase.sql) has one row per file: name (e.g. "users.txt") and content. At
 * startup pull() downloads every row into data/; after every save push() uploads the files that
 * changed. FileManager keeps reading and writing plain files as before. It talks to Supabase's REST
 * API with HttpURLConnection and builds JSON with String methods: no driver, no jars.
 *
 * Turned on by the SUPABASE_URL and SUPABASE_SECRET_KEY environment variables. The secret key can
 * read and write everything, so it only ever lives in the server's settings, never in code or git.
 */
public class SupabaseSync {

    /** The Supabase table that holds the files. */
    public static final String TABLE = "belanjawise_files";

    /** The data files that are kept in Supabase (reports are generated, so they are not). */
    public static final String[] FILES = {
        "users.txt", "transactions.txt", "budgets.txt", "keywords.txt", "merchant_rules.txt", "profiles.txt",
        "ai_log.txt", "sessions.txt", "goals.txt", "reviews.txt", "upload_keys.txt",
        "accounts.txt", "balance_log.txt", "money_moves.txt",
    };

    private static final int TIMEOUT_MS = 15000;

    private final String baseUrl;
    private final String key;
    private final File dataDir;
    /** What Supabase holds for each of FILES, as far as we know (null = not there yet). */
    private final String[] inCloud = new String[FILES.length];

    private SupabaseSync(String baseUrl, String key, String dataDir) {
        this.baseUrl = baseUrl;
        this.key = key;
        this.dataDir = new File(dataDir);
    }

    /**
     * A sync for this project URL and secret key, or null (sync off) when either is missing.
     *
     * @param url     e.g. https://abcd1234.supabase.co
     * @param key     the project's secret key (sb_secret_...) or legacy service_role key
     * @param dataDir the folder FileManager uses
     */
    public static SupabaseSync create(String url, String key, String dataDir) {
        String base = withoutWhitespace(url);
        String cleanKey = withoutWhitespace(key);
        if (base.isEmpty() || cleanKey.isEmpty()) {
            return null;
        }
        while (base.endsWith("/")) {
            base = base.substring(0, base.length() - 1);
        }
        return new SupabaseSync(base, cleanKey, dataDir);
    }

    /**
     * The text with every space, tab and line break removed ("" for null). URLs and keys never
     * contain any, but a pasted key often picks up a line break in the middle.
     */
    static String withoutWhitespace(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) {
                out.append(s.charAt(i));
            }
        }
        return out.toString();
    }

    /** A sync from the SUPABASE_URL and SUPABASE_SECRET_KEY environment variables, or null. */
    public static SupabaseSync fromEnvironment(String dataDir) {
        return create(System.getenv("SUPABASE_URL"), System.getenv("SUPABASE_SECRET_KEY"), dataDir);
    }

    /** The project address without the key, for log messages. */
    public String describe() {
        return baseUrl;
    }

    /**
     * Downloads every file from Supabase into the data folder, replacing the local copies. Files that
     * Supabase doesn't have yet are left alone and uploaded by the next push().
     *
     * @return how many files were downloaded
     * @throws IOException when Supabase can't be read (the caller must not start with empty data,
     *                     or the next save would overwrite what is in Supabase)
     */
    public int pull() throws IOException {
        String[][] rows = parseRows(request("GET", "?select=name,content", null));
        dataDir.mkdirs();
        int count = 0;
        for (int r = 0; r < rows.length; r++) {
            int f = indexOf(rows[r][0]);
            if (f < 0) {
                continue;
            }
            writeFile(new File(dataDir, FILES[f]), rows[r][1]);
            inCloud[f] = rows[r][1];
            count++;
        }
        return count;
    }

    /**
     * Uploads the files that differ from what Supabase holds, in one request. On failure it prints
     * why and returns -1; the files stay marked as changed, so the next push() tries again.
     *
     * @return how many files were uploaded, or -1 when the upload failed
     */
    public synchronized int push() {
        String[] names = new String[FILES.length];
        String[] contents = new String[FILES.length];
        int[] which = new int[FILES.length];
        int n = 0;
        for (int f = 0; f < FILES.length; f++) {
            File file = new File(dataDir, FILES[f]);
            if (!file.exists()) {
                continue;
            }
            String content;
            try {
                content = readFile(file);
            } catch (IOException e) {
                System.err.println("Supabase: can't read " + file + ": " + e.getMessage());
                continue;
            }
            if (!content.equals(inCloud[f])) {
                names[n] = FILES[f];
                contents[n] = content;
                which[n] = f;
                n++;
            }
        }
        if (n == 0) {
            return 0;
        }
        try {
            request("POST", "?on_conflict=name", buildRows(names, contents, n));
        } catch (IOException e) {
            System.err.println("Supabase: upload failed, will retry on the next save: " + e.getMessage());
            return -1;
        }
        for (int i = 0; i < n; i++) {
            inCloud[which[i]] = contents[i];
        }
        return n;
    }

    /** One HTTP call to the table's REST endpoint; returns the reply body or throws on any non-2xx. */
    private String request(String method, String query, String body) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(baseUrl + "/rest/v1/" + TABLE + query).openConnection();
        c.setRequestMethod(method);
        c.setConnectTimeout(TIMEOUT_MS);
        c.setReadTimeout(TIMEOUT_MS);
        try {
            c.setRequestProperty("apikey", key);
            if (key.startsWith("eyJ")) {
                // Legacy service_role keys are JWTs and also go in Authorization; new sb_secret_ keys must not.
                c.setRequestProperty("Authorization", "Bearer " + key);
            }
        } catch (IllegalArgumentException e) {
            // Java's message would contain the key itself, so it is never passed on or logged.
            throw new IOException("SUPABASE_SECRET_KEY contains characters that can't be sent. Copy it again.");
        }
        c.setRequestProperty("Accept", "application/json");
        if (body != null) {
            c.setDoOutput(true);
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            c.setRequestProperty("Prefer", "resolution=merge-duplicates,return=minimal");
            try (OutputStream out = c.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }
        }
        int code = c.getResponseCode();
        InputStream in = code >= 200 && code < 300 ? c.getInputStream() : c.getErrorStream();
        String reply = in == null ? "" : readAll(in);
        if (code < 200 || code >= 300) {
            String detail = reply.length() > 200 ? reply.substring(0, 200) : reply;
            throw new IOException("Supabase " + method + " returned HTTP " + code + ": " + detail);
        }
        return reply;
    }

    // ----- JSON with String methods -----

    /** [{"name":"...","content":"..."}, ...] for the first n names and contents. */
    static String buildRows(String[] names, String[] contents, int n) {
        StringBuilder json = new StringBuilder("[");
        for (int i = 0; i < n; i++) {
            json.append(i == 0 ? "" : ",").append("{\"name\":\"").append(AIHelper.escapeJson(names[i]))
                    .append("\",\"content\":\"").append(AIHelper.escapeJson(contents[i])).append("\"}");
        }
        return json.append("]").toString();
    }

    /** Reads [{"name":..., "content":...}, ...] into rows of {name, content}; null content reads as "". */
    static String[][] parseRows(String json) {
        String[][] rows = new String[8][];
        int n = 0;
        int pos = 0;
        while (true) {
            int nameAt = json.indexOf("\"name\"", pos);
            if (nameAt < 0) {
                break;
            }
            int[] end = new int[1];
            String name = valueAfter(json, nameAt + 6, end);
            int contentAt = json.indexOf("\"content\"", end[0]);
            String content = contentAt < 0 ? "" : valueAfter(json, contentAt + 9, end);
            if (n == rows.length) {
                String[][] bigger = new String[n * 2][];
                for (int i = 0; i < n; i++) {
                    bigger[i] = rows[i];
                }
                rows = bigger;
            }
            rows[n++] = new String[] {name, content};
            pos = end[0];
        }
        String[][] result = new String[n][];
        for (int i = 0; i < n; i++) {
            result[i] = rows[i];
        }
        return result;
    }

    /**
     * The string (or null) value after a key: skips spaces and the colon, reads up to the closing
     * quote that isn't escaped. end[0] is set to just after the value.
     */
    private static String valueAfter(String json, int from, int[] end) {
        int i = from;
        while (i < json.length() && (json.charAt(i) == ' ' || json.charAt(i) == ':' || json.charAt(i) == '\n'
                || json.charAt(i) == '\r' || json.charAt(i) == '\t')) {
            i++;
        }
        if (json.startsWith("null", i)) {
            end[0] = i + 4;
            return "";
        }
        if (i >= json.length() || json.charAt(i) != '"') {
            end[0] = i;
            return "";
        }
        int start = i + 1;
        int j = start;
        while (j < json.length() && json.charAt(j) != '"') {
            j += json.charAt(j) == '\\' ? 2 : 1;
        }
        end[0] = Math.min(j + 1, json.length());
        return AIHelper.unescapeJson(json.substring(start, Math.min(j, json.length())));
    }

    // ----- files -----

    private static int indexOf(String name) {
        for (int i = 0; i < FILES.length; i++) {
            if (FILES[i].equals(name)) {
                return i;
            }
        }
        return -1;
    }

    private static String readFile(File file) throws IOException {
        try (InputStream in = new FileInputStream(file)) {
            return readAll(in);
        }
    }

    private static void writeFile(File file, String content) throws IOException {
        try (OutputStream out = new FileOutputStream(file)) {
            out.write(content.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            bytes.write(buffer, 0, read);
        }
        in.close();
        return bytes.toString(StandardCharsets.UTF_8);
    }
}
