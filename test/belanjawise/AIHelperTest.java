package belanjawise;

import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * Tests for Task 5 (Person D): AIHelper.
 * No test touches the real internet: the only network call goes to a closed local port.
 */
public class AIHelperTest {

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        escapeJsonEscapesSpecialCharacters();
        unescapeJsonReversesEscapes();
        requestBodyHasModelAndMessage();
        extractsOpenAiContent();
        extractsAnthropicText();
        missingContentThrows();
        missingConfigFileThrows();
        blankKeyOrUrlThrows();
        unknownFormatThrows();
        configFileIsRead();
        closedPortThrows();
    }

    private static void escapeJsonEscapesSpecialCharacters() {
        Check.equal("escapeJson quote newline backslash",
                "He said \\\"hi\\\"\\n\\\\", AIHelper.escapeJson("He said \"hi\"\n\\"));
        Check.equal("escapeJson tab and carriage return", "a\\tb\\rc", AIHelper.escapeJson("a\tb\rc"));
        Check.equal("escapeJson null is empty", "", AIHelper.escapeJson(null));
    }

    private static void unescapeJsonReversesEscapes() {
        String original = "He said \"hi\"\n\\ and\ttab\r";
        Check.equal("unescapeJson reverses escapeJson", original,
                AIHelper.unescapeJson(AIHelper.escapeJson(original)));
        Check.equal("unescapeJson slash", "a/b", AIHelper.unescapeJson("a\\/b"));
        Check.equal("unescapeJson unicode", "caf\u00e9", AIHelper.unescapeJson("caf\\u00e9"));
    }

    private static void requestBodyHasModelAndMessage() {
        String body = new AIHelper("openai", "u", "k", "m").buildRequestBody("hello");
        Check.isTrue("body has model", body.contains("\"model\":\"m\""));
        Check.isTrue("body has max_tokens", body.contains("\"max_tokens\":1024"));
        Check.isTrue("body has messages",
                body.contains("\"messages\":[{\"role\":\"user\",\"content\":\"hello\"}]"));
        String quoted = new AIHelper("anthropic", "u", "k", "m").buildRequestBody("say \"x\"\nnow");
        Check.isTrue("body escapes the prompt", quoted.contains("\"content\":\"say \\\"x\\\"\\nnow\""));
    }

    private static void extractsOpenAiContent() throws Exception {
        String json = "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"Hi \\\"there\\\"\\nbye\"}}]}";
        Check.equal("openai content", "Hi \"there\"\nbye", AIHelper.extractContent(json, "openai"));
    }

    private static void extractsAnthropicText() throws Exception {
        String json = "{\"content\":[{\"type\":\"text\",\"text\":\"caf\\u00e9\"}]}";
        Check.equal("anthropic text", "caf\u00e9", AIHelper.extractContent(json, "anthropic"));
    }

    private static void missingContentThrows() {
        Check.throwsType("openai error body throws", AIServiceException.class,
                () -> AIHelper.extractContent("{\"error\":{\"message\":\"bad key\"}}", "openai"));
        Check.throwsType("anthropic error body throws", AIServiceException.class,
                () -> AIHelper.extractContent("{\"type\":\"error\",\"error\":{\"message\":\"x\"}}", "anthropic"));
        Check.throwsType("unterminated content throws", AIServiceException.class,
                () -> AIHelper.extractContent("{\"message\":{\"content\":\"abc", "openai"));
    }

    private static void missingConfigFileThrows() {
        try {
            new AIHelper("no-such-config.txt").ask("x");
            Check.fail("missing config throws", "nothing was thrown");
        } catch (AIServiceException e) {
            Check.isTrue("missing config message mentions config.txt", e.getMessage().contains("config.txt"));
        } catch (Exception e) {
            Check.fail("missing config throws", "got " + e);
        }
    }

    private static void blankKeyOrUrlThrows() {
        Check.throwsType("blank key throws", AIServiceException.class,
                () -> new AIHelper("openai", "http://127.0.0.1:9/v1", " ", "m").ask("x"));
        Check.throwsType("blank url throws", AIServiceException.class,
                () -> new AIHelper("openai", "", "k", "m").ask("x"));
    }

    private static void unknownFormatThrows() {
        Check.throwsType("unknown format throws", AIServiceException.class,
                () -> new AIHelper("gemini", "http://127.0.0.1:9/v1", "k", "m").ask("x"));
    }

    private static void configFileIsRead() throws Exception {
        File config = new File(Files.createTempDirectory("bw-ai").toFile(), "config.txt");
        try (PrintWriter out = new PrintWriter(config, StandardCharsets.UTF_8)) {
            out.println("# a comment line");
            out.println("api_format = openai");
            out.println("api_url=http://127.0.0.1:9/v1");
            out.println("api_key=test-key");
            out.println("model=test-model");
        }
        AIHelper ai = new AIHelper(config.getPath());
        Check.isTrue("config model is used", ai.buildRequestBody("x").contains("\"model\":\"test-model\""));
        try {
            ai.ask("x");
            Check.fail("config closed port throws", "nothing was thrown");
        } catch (AIServiceException e) {
            Check.isTrue("config file was read (not a missing-config error)",
                    !e.getMessage().contains("config.txt"));
        }
    }

    private static void closedPortThrows() {
        Check.throwsType("closed local port throws", AIServiceException.class,
                () -> new AIHelper("openai", "http://127.0.0.1:9/v1", "k", "m").ask("x"));
    }
}
