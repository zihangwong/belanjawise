package belanjawise;

/**
 * The single place that talks to the AI service, using HttpURLConnection and
 * hand-written JSON. Settings come from config.txt. (Task 5, Person D)
 * Not final, so tests can subclass it and override ask().
 */
public class AIHelper {

    private final String apiFormat;
    private final String apiUrl;
    private final String apiKey;
    private final String model;

    /** Reads api_format, api_url, api_key and model from a config file. Never throws. */
    public AIHelper(String configPath) {
        this(null, null, null, null);
    }

    /** Uses the given settings directly. */
    public AIHelper(String apiFormat, String apiUrl, String apiKey, String model) {
        this.apiFormat = apiFormat;
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
        this.model = model;
    }

    /**
     * Sends one prompt and returns the AI's reply. Every AI request goes through here.
     *
     * @throws AIServiceException if there is no config or key, no internet, an HTTP error,
     *                            or a reply we cannot read
     */
    public String ask(String prompt) throws AIServiceException {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /** The JSON request body for this prompt. */
    public String buildRequestBody(String prompt) {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /** Escapes backslash, quote, newline, tab and carriage return for a JSON string. */
    public static String escapeJson(String s) {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /** Reverses escapeJson, and also handles \/ and \\uXXXX. */
    public static String unescapeJson(String s) {
        throw new UnsupportedOperationException("TODO Task 5");
    }

    /**
     * Pulls the reply text out of a response body.
     *
     * @param apiFormat "openai" or "anthropic"
     * @throws AIServiceException if the reply text cannot be found
     */
    public static String extractContent(String json, String apiFormat) throws AIServiceException {
        throw new UnsupportedOperationException("TODO Task 5");
    }
}
