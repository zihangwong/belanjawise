package belanjawise;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;

/**
 * The single place that talks to the AI service, using HttpURLConnection and
 * hand-written JSON. Settings come from config.txt. (Task 5, Person D)
 * Not final, so tests can subclass it and override ask().
 *
 * JSON is built and read with String methods only (indexOf, substring, charAt);
 * no JSON library is used.
 */
public class AIHelper {

    /** Connect and read timeout for every request, in milliseconds. */
    static final int TIMEOUT_MS = 20000;

    /** The most tokens the AI may write in one reply. */
    static final int MAX_TOKENS = 1024;

    /**
     * Default value of the anthropic-version header: the latest version listed in
     * Anthropic's API versioning docs (checked 2026-12-06). config.txt can override it
     * with an anthropic_version line.
     */
    static final String DEFAULT_ANTHROPIC_VERSION = "2026-10-21";

    private final String apiFormat;
    private final String apiUrl;
    private final String apiKey;
    private final String model;
    private final String anthropicVersion;

    /** Why the config file could not be used, or null when it was read. */
    private final String configError;

    /**
     * Reads api_format, api_url, api_key and model (and optionally anthropic_version)
     * from a config file of key=value lines. Lines starting with '#' are ignored.
     * Never throws: a missing or unreadable file makes every ask() throw instead.
     */
    public AIHelper(String configPath) {
        String format = null;
        String url = null;
        String key = null;
        String modelName = null;
        String version = DEFAULT_ANTHROPIC_VERSION;
        String error = null;
        File file = new File(configPath == null ? "config.txt" : configPath);
        if (!file.isFile()) {
            error = "config.txt not found at " + file.getPath()
                    + " - copy config.example.txt to config.txt and add your key";
        } else {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
                String line;
                while ((line = in.readLine()) != null) {
                    String trimmed = line.trim();
                    int equals = trimmed.indexOf('=');
                    if (trimmed.isEmpty() || trimmed.startsWith("#") || equals < 0) {
                        continue;
                    }
                    String name = trimmed.substring(0, equals).trim().toLowerCase();
                    String value = stripInlineComment(trimmed.substring(equals + 1)).trim();
                    if (name.equals("api_format")) {
                        format = value;
                    } else if (name.equals("api_url")) {
                        url = value;
                    } else if (name.equals("api_key")) {
                        key = value;
                    } else if (name.equals("model")) {
                        modelName = value;
                    } else if (name.equals("anthropic_version") && !value.isEmpty()) {
                        version = value;
                    }
                }
            } catch (IOException | RuntimeException e) {
                error = "could not read config.txt (" + e.getMessage() + ")";
            }
        }
        this.apiFormat = format;
        this.apiUrl = url;
        this.apiKey = key;
        this.model = modelName;
        this.anthropicVersion = version;
        this.configError = error;
    }

    /** Uses the given settings directly. */
    public AIHelper(String apiFormat, String apiUrl, String apiKey, String model) {
        this.apiFormat = apiFormat;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.model = model;
        this.anthropicVersion = DEFAULT_ANTHROPIC_VERSION;
        this.configError = null;
    }

    /**
     * Sends one prompt and returns the AI's reply. Every AI request goes through here.
     *
     * @throws AIServiceException if there is no config or key, no internet, an HTTP error,
     *                            or a reply we cannot read
     */
    public String ask(String prompt) throws AIServiceException {
        if (configError != null) {
            throw new AIServiceException(configError);
        }
        String format = apiFormat == null ? "" : apiFormat.trim().toLowerCase();
        if (!format.equals("openai") && !format.equals("anthropic")) {
            throw new AIServiceException("unknown api_format '" + (apiFormat == null ? "" : apiFormat)
                    + "' in config.txt (use openai or anthropic)");
        }
        if (isBlank(apiUrl)) {
            throw new AIServiceException("api_url is blank in config.txt");
        }
        if (isBlank(apiKey)) {
            throw new AIServiceException("api_key is blank in config.txt");
        }
        if (isBlank(model)) {
            throw new AIServiceException("model is blank in config.txt");
        }

        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) URI.create(apiUrl.trim()).toURL().openConnection();
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json");
            if (format.equals("openai")) {
                connection.setRequestProperty("Authorization", "Bearer " + apiKey.trim());
            } else {
                connection.setRequestProperty("x-api-key", apiKey.trim());
                connection.setRequestProperty("anthropic-version", anthropicVersion);
            }

            byte[] body = buildRequestBody(prompt).getBytes(StandardCharsets.UTF_8);
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body);
            }

            int status = connection.getResponseCode();
            boolean ok = status >= 200 && status <= 299;
            String response = readAll(ok ? connection.getInputStream() : connection.getErrorStream());
            if (!ok) {
                throw new AIServiceException("HTTP " + status + errorDetail(response));
            }
            return extractContent(response, format);
        } catch (SocketTimeoutException e) {
            throw new AIServiceException("no reply within " + (TIMEOUT_MS / 1000) + " seconds");
        } catch (UnknownHostException e) {
            throw new AIServiceException("no internet connection (cannot find " + e.getMessage() + ")");
        } catch (ConnectException e) {
            throw new AIServiceException("cannot connect to the AI server (" + e.getMessage() + ")");
        } catch (IOException e) {
            throw new AIServiceException("network error (" + e.getMessage() + ")");
        } catch (IllegalArgumentException e) {
            throw new AIServiceException("api_url in config.txt is not a valid URL");
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
    }

    /** The JSON request body for this prompt. */
    public String buildRequestBody(String prompt) {
        return "{\"model\":\"" + escapeJson(model) + "\",\"max_tokens\":" + MAX_TOKENS
                + ",\"messages\":[{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}]}";
    }

    /** Escapes backslash, quote, newline, tab and carriage return for a JSON string. */
    public static String escapeJson(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\') {
                out.append("\\\\");
            } else if (c == '"') {
                out.append("\\\"");
            } else if (c == '\n') {
                out.append("\\n");
            } else if (c == '\t') {
                out.append("\\t");
            } else if (c == '\r') {
                out.append("\\r");
            } else if (c < 0x20) {
                // Other control characters are not allowed raw inside a JSON string.
                String hex = Integer.toHexString(c);
                out.append("\\u");
                for (int pad = hex.length(); pad < 4; pad++) {
                    out.append('0');
                }
                out.append(hex);
            } else {
                out.append(c);
            }
        }
        return out.toString();
    }

    /** Reverses escapeJson, and also handles \/ and \\uXXXX. */
    public static String unescapeJson(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        int i = 0;
        while (i < s.length()) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 >= s.length()) {
                out.append(c);
                i++;
                continue;
            }
            char next = s.charAt(i + 1);
            if (next == 'n') {
                out.append('\n');
            } else if (next == 't') {
                out.append('\t');
            } else if (next == 'r') {
                out.append('\r');
            } else if (next == 'b') {
                out.append('\b');
            } else if (next == 'f') {
                out.append('\f');
            } else if (next == 'u' && isHex(s, i + 2, 4)) {
                out.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
                i += 6;
                continue;
            } else {
                // \" \\ \/ and anything unknown: keep the character after the backslash.
                out.append(next);
            }
            i += 2;
        }
        return out.toString();
    }

    /**
     * Pulls the reply text out of a response body.
     *
     * @param apiFormat "openai" or "anthropic"
     * @throws AIServiceException if the reply text cannot be found
     */
    public static String extractContent(String json, String apiFormat) throws AIServiceException {
        if (json == null) {
            throw new AIServiceException("the AI sent an empty reply");
        }
        String format = apiFormat == null ? "" : apiFormat.trim().toLowerCase();
        int start;
        if (format.equals("openai")) {
            // choices[0].message.content
            int message = valueStart(json, "message", 0);
            start = message < 0 ? -1 : valueStart(json, "content", message);
        } else if (format.equals("anthropic")) {
            // content[0].text - the first "text" after "content":[
            int content = valueStart(json, "content", 0);
            if (content >= 0 && json.charAt(content) == '[') {
                start = valueStart(json, "text", content);
            } else {
                start = -1;
            }
        } else {
            throw new AIServiceException("unknown api_format '" + apiFormat + "'");
        }
        if (start < 0 || json.charAt(start) != '"') {
            throw new AIServiceException("the AI reply had no text in it");
        }
        int end = closingQuote(json, start + 1);
        if (end < 0) {
            throw new AIServiceException("the AI reply was cut off");
        }
        return unescapeJson(json.substring(start + 1, end));
    }

    /**
     * Finds "key" followed by a colon at or after from, and returns the index of the
     * first non-space character of its value, or -1 if the key is not there.
     */
    private static int valueStart(String json, String key, int from) {
        String quoted = "\"" + key + "\"";
        int at = json.indexOf(quoted, from);
        while (at >= 0) {
            int i = skipSpaces(json, at + quoted.length());
            if (i < json.length() && json.charAt(i) == ':') {
                i = skipSpaces(json, i + 1);
                return i < json.length() ? i : -1;
            }
            at = json.indexOf(quoted, at + 1);
        }
        return -1;
    }

    /** The index of the next unescaped quote at or after from, or -1. */
    private static int closingQuote(String json, int from) {
        int i = from;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '\\') {
                i += 2;
            } else if (c == '"') {
                return i;
            } else {
                i++;
            }
        }
        return -1;
    }

    /** Skips spaces, tabs and line breaks. */
    private static int skipSpaces(String s, int i) {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) {
            i++;
        }
        return i;
    }

    /** True when the count characters starting at from are hex digits. */
    private static boolean isHex(String s, int from, int count) {
        if (from + count > s.length()) {
            return false;
        }
        for (int i = from; i < from + count; i++) {
            if (Character.digit(s.charAt(i), 16) < 0) {
                return false;
            }
        }
        return true;
    }

    /** A short ": reason" taken from an error body's "message" field, or "". */
    private static String errorDetail(String body) {
        if (body == null) {
            return "";
        }
        int start = valueStart(body, "message", 0);
        if (start < 0 || body.charAt(start) != '"') {
            return "";
        }
        int end = closingQuote(body, start + 1);
        if (end < 0) {
            return "";
        }
        String message = unescapeJson(body.substring(start + 1, end)).replace('\n', ' ').trim();
        if (message.length() > 120) {
            message = message.substring(0, 117) + "...";
        }
        return message.isEmpty() ? "" : ": " + message;
    }

    /** Reads a whole stream as UTF-8 text; null gives "". */
    private static String readAll(InputStream stream) throws IOException {
        if (stream == null) {
            return "";
        }
        StringBuilder text = new StringBuilder();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = in.readLine()) != null) {
                text.append(line).append('\n');
            }
        }
        return text.toString();
    }

    /** Removes a "  # comment" at the end of a config value. */
    private static String stripInlineComment(String value) {
        for (int i = 1; i < value.length(); i++) {
            if (value.charAt(i) == '#' && Character.isWhitespace(value.charAt(i - 1))) {
                return value.substring(0, i);
            }
        }
        return value;
    }

    /** True for null or only spaces. */
    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
