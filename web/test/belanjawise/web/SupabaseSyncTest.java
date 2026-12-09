package belanjawise.web;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import belanjawise.AIHelper;

/**
 * Tests for SupabaseSync against a fake Supabase REST server on localhost (never the real
 * internet). Prints PASSED n, FAILED m and exits 1 when anything fails.
 */
public class SupabaseSyncTest {

    private static int passed = 0;
    private static int failed = 0;

    // ----- the fake Supabase: one table of (name, content) rows, in arrays -----

    private static String[] names = new String[20];
    private static String[] contents = new String[20];
    private static int rows = 0;
    private static int status = 200;
    private static int posts = 0;
    private static String lastApiKey;
    private static String lastAuthorization;
    private static String lastPrefer;
    private static String lastQuery;
    private static int lastUploadRows;

    /** Runs every check. */
    public static void main(String[] args) throws Exception {
        HttpServer fake = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fake.createContext("/rest/v1/" + SupabaseSync.TABLE, SupabaseSyncTest::handle);
        fake.start();
        String url = "http://127.0.0.1:" + fake.getAddress().getPort();
        try {
            jsonRoundTrip();
            onlyWhenConfigured();
            firstStartUploadsAndRestartDownloads(url);
            failedDownloadStopsTheServer(url);
            failedUploadIsRetried(url);
            keyHeaders(url);
        } finally {
            fake.stop(0);
        }
        System.out.println("PASSED " + passed + ", FAILED " + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void handle(HttpExchange ex) throws IOException {
        lastApiKey = ex.getRequestHeaders().getFirst("apikey");
        lastAuthorization = ex.getRequestHeaders().getFirst("Authorization");
        lastQuery = ex.getRequestURI().getRawQuery();
        String reply = "";
        if (status != 200) {
            reply = "{\"message\":\"fake failure\"}";
        } else if ("GET".equals(ex.getRequestMethod())) {
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < rows; i++) {
                // a space after the colons, like a pretty-printing server, to test the parser
                json.append(i == 0 ? "" : ",").append("{\"name\": \"").append(AIHelper.escapeJson(names[i]))
                        .append("\", \"content\": \"").append(AIHelper.escapeJson(contents[i])).append("\"}");
            }
            reply = json.append("]").toString();
        } else {
            posts++;
            lastPrefer = ex.getRequestHeaders().getFirst("Prefer");
            String body;
            try (InputStream in = ex.getRequestBody()) {
                body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            }
            String[][] upload = SupabaseSync.parseRows(body);
            lastUploadRows = upload.length;
            for (int r = 0; r < upload.length; r++) {
                int at = -1;
                for (int i = 0; i < rows; i++) {
                    if (names[i].equals(upload[r][0])) {
                        at = i;
                    }
                }
                if (at < 0) {
                    at = rows++;
                    names[at] = upload[r][0];
                }
                contents[at] = upload[r][1];
            }
        }
        byte[] bytes = reply.getBytes(StandardCharsets.UTF_8);
        int code = status != 200 ? status : "POST".equals(ex.getRequestMethod()) ? 201 : 200;
        ex.sendResponseHeaders(code, bytes.length == 0 ? -1 : bytes.length);
        try (OutputStream out = ex.getResponseBody()) {
            out.write(bytes);
        }
    }

    private static void resetFake() {
        names = new String[20];
        contents = new String[20];
        rows = 0;
        status = 200;
        posts = 0;
    }

    // ----- checks -----

    private static void jsonRoundTrip() {
        String tricky = "1|ali|EXPENSE|2026-12-01|1250|FOOD|Kedai \"Hjh\" Siti \\ café ☕|TNG\n2|x\ty\r\n";
        String body = SupabaseSync.buildRows(new String[] {"a.txt", "b.txt"}, new String[] {tricky, ""}, 2);
        String[][] back = SupabaseSync.parseRows(body);
        equal("two rows back", 2, back.length);
        equal("name survives", "a.txt", back[0][0]);
        equal("content survives quotes, backslash, tabs, newlines and unicode", tricky, back[0][1]);
        equal("empty content", "", back[1][1]);
        equal("null content reads as empty", "", SupabaseSync.parseRows("[{\"name\":\"c.txt\",\"content\":null}]")[0][1]);
        equal("empty table", 0, SupabaseSync.parseRows("[]").length);
    }

    private static void onlyWhenConfigured() {
        isTrue("no URL -> off", SupabaseSync.create(null, "key", "data") == null);
        isTrue("blank key -> off", SupabaseSync.create("https://x.supabase.co", " ", "data") == null);
        isTrue("both -> on", SupabaseSync.create("https://x.supabase.co/", "key", "data") != null);
    }

    private static void firstStartUploadsAndRestartDownloads(String url) throws IOException {
        resetFake();
        File dir = Files.createTempDirectory("bw-sync").toFile();
        SupabaseSync sync = SupabaseSync.create(url, "sb_secret_test", dir.getPath());
        WebLedger first = new WebLedger(dir.getPath(), new File(dir, "config.txt").getPath(), sync);
        isTrue("first start uploaded the files", posts >= 1 && find("users.txt") != null);
        isTrue("upsert on name", lastQuery != null && lastQuery.contains("on_conflict=name"));
        isTrue("merge duplicates", lastPrefer != null && lastPrefer.contains("resolution=merge-duplicates"));
        equal("api key sent", "sb_secret_test", lastApiKey);

        equal("register works", null, first.register("siti", "secret123", "3000"));
        isTrue("new user is in Supabase", find("users.txt").contains("siti|"));
        equal("nothing changed -> nothing uploaded", 0, sync.push());

        // A brand-new server with an empty disk gets everything back from Supabase.
        File fresh = Files.createTempDirectory("bw-sync2").toFile();
        WebLedger second = new WebLedger(fresh.getPath(), new File(fresh, "config.txt").getPath(),
                SupabaseSync.create(url, "sb_secret_test", fresh.getPath()));
        isTrue("user can log in after a restart", second.login("siti", "secret123") != null);
        equal("income came back too", 300000L, second.profiles().getIncome("siti"));
    }

    private static void failedDownloadStopsTheServer(String url) throws IOException {
        resetFake();
        names[0] = "users.txt";
        contents[0] = "precious data";
        rows = 1;
        status = 500;
        File dir = Files.createTempDirectory("bw-sync3").toFile();
        boolean stopped = false;
        try {
            new WebLedger(dir.getPath(), new File(dir, "config.txt").getPath(),
                    SupabaseSync.create(url, "k", dir.getPath()));
        } catch (IllegalStateException e) {
            stopped = true;
        }
        isTrue("server refuses to start empty when Supabase can't be read", stopped);
        equal("cloud data was not overwritten", "precious data", contents[0]);
        equal("nothing was uploaded", 0, posts);
    }

    private static void failedUploadIsRetried(String url) throws IOException {
        resetFake();
        File dir = Files.createTempDirectory("bw-sync4").toFile();
        SupabaseSync sync = SupabaseSync.create(url, "k", dir.getPath());
        WebLedger ledger = new WebLedger(dir.getPath(), new File(dir, "config.txt").getPath(), sync);
        status = 503;
        equal("register still works while Supabase is down", null, ledger.register("ahmad", "secret123", ""));
        isTrue("not in Supabase yet", !find("users.txt").contains("ahmad|"));
        status = 200;
        isTrue("next upload sends the pending file", sync.push() >= 1);
        isTrue("now in Supabase", find("users.txt").contains("ahmad|"));
    }

    private static void keyHeaders(String url) throws IOException {
        resetFake();
        File dir = Files.createTempDirectory("bw-sync5").toFile();
        SupabaseSync.create(url, "eyJhbGciOiJIUzI1NiJ9.legacy.jwt", dir.getPath()).pull();
        equal("legacy JWT key also sent as Bearer", "Bearer eyJhbGciOiJIUzI1NiJ9.legacy.jwt", lastAuthorization);
        SupabaseSync.create(url, "sb_secret_abc", dir.getPath()).pull();
        equal("new secret key: no Authorization header", null, lastAuthorization);
        SupabaseSync.create(" " + url + "/\n", "sb_secret_P9r\nWQ iu\r\n", dir.getPath()).pull();
        equal("line breaks and spaces pasted into the key are dropped", "sb_secret_P9rWQiu", lastApiKey);
        boolean safe = true; // fine if it is sent; if it fails, the message must not show the key
        try {
            SupabaseSync.create(url, "sb_secret_bad\u0001key", dir.getPath()).pull();
        } catch (IOException e) {
            safe = !e.getMessage().contains("sb_secret_bad");
        }
        isTrue("a bad key fails without printing the key", safe);
    }

    // ----- helpers -----

    private static String find(String name) {
        for (int i = 0; i < rows; i++) {
            if (names[i].equals(name)) {
                return contents[i];
            }
        }
        return null;
    }

    private static void equal(String name, Object expected, Object actual) {
        if (expected == null ? actual == null : expected.equals(actual)) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL  " + name + ": expected <" + expected + "> but got <" + actual + ">");
        }
    }

    private static void isTrue(String name, boolean ok) {
        if (ok) {
            passed++;
        } else {
            failed++;
            System.out.println("FAIL  " + name);
        }
    }
}
