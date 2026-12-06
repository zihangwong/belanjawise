package belanjawise;

import java.io.File;
import java.nio.file.Files;

/** Tests for Task 5 (Person D): AIAdvisor, using a fake AI so no network is needed. */
public class AIAdvisorTest {

    /**
     * A stand-in for AIHelper: returns a fixed reply, or throws when the reply is null.
     * It also remembers the last prompt so tests can look at it.
     */
    static class FakeAIHelper extends AIHelper {
        private final String reply;
        String lastPrompt;

        /** @param reply what ask() returns; null makes ask() throw AIServiceException */
        FakeAIHelper(String reply) {
            super("openai", "http://unused", "unused", "unused");
            this.reply = reply;
        }

        /** Returns the fixed reply instead of calling the internet. */
        @Override
        public String ask(String prompt) throws AIServiceException {
            lastPrompt = prompt;
            if (reply == null) {
                throw new AIServiceException("fake AI is offline");
            }
            return reply;
        }
    }

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        suggestCategoryReadsTheCode();
        suggestCategoryLogsTheReply();
        monthlyAdviceTrimsAndLogs();
        failuresArePassedOn();
    }

    private static FileManager tempFiles() throws Exception {
        File dir = new File(Files.createTempDirectory("bw-advisor").toFile(), "data");
        return new FileManager(dir.getPath());
    }

    private static void suggestCategoryReadsTheCode() throws Exception {
        FileManager files = tempFiles();
        Check.equal("reply ' food ' -> FOOD", "FOOD",
                new AIAdvisor(new FakeAIHelper(" food "), files).suggestCategory("ali", "Restoran A", 1250));
        Check.equal("reply in a sentence -> TRANSPORT", "TRANSPORT",
                new AIAdvisor(new FakeAIHelper("I think TRANSPORT."), files).suggestCategory("ali", "Grab", 1500));
        Check.equal("no code -> null", null,
                new AIAdvisor(new FakeAIHelper("no idea"), files).suggestCategory("ali", "XYZ", 100));
        Check.equal("part of a word is not a code", null,
                new AIAdvisor(new FakeAIHelper("SEAFOOD"), files).suggestCategory("ali", "XYZ", 100));
        Check.equal("income code is not an expense code", null,
                new AIAdvisor(new FakeAIHelper("REFUND"), files).suggestCategory("ali", "XYZ", 100));
        Check.equal("TRANSFER_OUT is one word", "TRANSFER_OUT",
                new AIAdvisor(new FakeAIHelper("transfer_out"), files).suggestCategory("ali", "TAN", 100));

        FakeAIHelper fake = new FakeAIHelper("FOOD");
        new AIAdvisor(fake, files).suggestCategory("ali", "Kedai Kopi Ah Seng", 850);
        Check.isTrue("prompt has the merchant", fake.lastPrompt.contains("Kedai Kopi Ah Seng"));
        Check.isTrue("prompt has the amount", fake.lastPrompt.contains("RM8.50"));
        Check.isTrue("prompt lists the codes", fake.lastPrompt.contains("ENTERTAINMENT"));
    }

    private static void suggestCategoryLogsTheReply() throws Exception {
        FileManager files = tempFiles();
        new AIAdvisor(new FakeAIHelper("FOOD"), files).suggestCategory("ali", "Restoran A", 1250);
        String log = files.readAiLog();
        Check.isTrue("category reply is logged", log.contains("|ali|category|"));
        Check.isTrue("logged reply text", log.contains("|FOOD"));
    }

    private static void monthlyAdviceTrimsAndLogs() throws Exception {
        FileManager files = tempFiles();
        FakeAIHelper fake = new FakeAIHelper("\n  1. Cook at home.\n2. Set a food budget.  \n");
        String advice = new AIAdvisor(fake, files).monthlyAdvice("ali", "Food RM320.00");
        Check.equal("advice is trimmed", "1. Cook at home.\n2. Set a food budget.", advice);
        Check.isTrue("advice prompt has the summary", fake.lastPrompt.contains("Food RM320.00"));
        Check.isTrue("advice is logged", files.readAiLog().contains("|ali|advice|"));
    }

    private static void failuresArePassedOn() throws Exception {
        FileManager files = tempFiles();
        Check.throwsType("suggestCategory passes on AIServiceException", AIServiceException.class,
                () -> new AIAdvisor(new FakeAIHelper(null), files).suggestCategory("ali", "X", 100));
        Check.throwsType("monthlyAdvice passes on AIServiceException", AIServiceException.class,
                () -> new AIAdvisor(new FakeAIHelper(null), files).monthlyAdvice("ali", "summary"));
        Check.equal("nothing logged when the AI fails", "(no AI replies yet)", files.readAiLog());
    }
}
