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
        adviceWithIncomeAddsSavingsSection();
        adviceWithoutIncomeIsUnchanged();
        failuresArePassedOn();
    }

    private static void adviceWithIncomeAddsSavingsSection() throws Exception {
        FileManager files = tempFiles();
        FakeAIHelper fake = new FakeAIHelper("1. Cook at home.\nSavings and investing: keep an emergency fund.");
        String advice = new AIAdvisor(fake, files).monthlyAdvice("ali", "Food RM320.00", 300000);
        Check.isTrue("income prompt has the income", fake.lastPrompt.contains("RM3,000.00"));
        Check.isTrue("income prompt asks for the savings section", fake.lastPrompt.contains("Savings and investing"));
        Check.isTrue("income prompt names the topics",
                fake.lastPrompt.contains("emergency fund") && fake.lastPrompt.contains("EPF")
                        && fake.lastPrompt.contains("ASB") && fake.lastPrompt.contains("fixed deposit"));
        Check.isTrue("income prompt forbids specific products", fake.lastPrompt.contains("specific"));
        Check.isTrue("income prompt asks for the disclaimer",
                fake.lastPrompt.contains("This is general information, not financial advice."));
        Check.isTrue("disclaimer added when the AI left it out",
                advice.endsWith("This is general information, not financial advice."));
        Check.isTrue("logged reply has the disclaimer", files.readAiLog().contains("not financial advice."));
        Check.isTrue("income advice logged as advice", files.readAiLog().contains("|ali|advice|"));

        FakeAIHelper polite = new FakeAIHelper("Tips.\nThis is general information, not financial advice.");
        String once = new AIAdvisor(polite, files).monthlyAdvice("ali", "x", 300000);
        Check.isTrue("disclaimer not repeated",
                once.indexOf("not financial advice") == once.lastIndexOf("not financial advice"));
    }

    private static void adviceWithoutIncomeIsUnchanged() throws Exception {
        FileManager files = tempFiles();
        FakeAIHelper fake = new FakeAIHelper("  1. Cook at home.  ");
        String advice = new AIAdvisor(fake, files).monthlyAdvice("ali", "Food RM320.00", 0);
        Check.equal("income 0 returns the trimmed reply", "1. Cook at home.", advice);
        Check.isTrue("income 0 has no savings section", !fake.lastPrompt.contains("Savings and investing"));
        Check.isTrue("income 0 advice is logged", files.readAiLog().contains("|ali|advice|"));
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
        Check.isTrue("prompt puts clinics and barbers under OTHER",
                fake.lastPrompt.contains("OTHER (Other): ") && fake.lastPrompt.contains("clinics")
                        && fake.lastPrompt.contains("barbers"));
        Check.isTrue("prompt puts grocery shops under SHOPPING",
                fake.lastPrompt.contains("SHOPPING (Shopping & Daily): ") && fake.lastPrompt.contains("kedai runcit"));
        Check.isTrue("prompt puts pasar malam stalls under FOOD", fake.lastPrompt.contains("pasar malam"));
        Check.isTrue("prompt explains Malay words", fake.lastPrompt.contains("gunting rambut = haircut"));
        Check.isTrue("prompt sends a person's name to TRANSFER_OUT",
                fake.lastPrompt.contains("person's name") && fake.lastPrompt.contains("TRANSFER_OUT"));
        Check.isTrue("prompt says OTHER when unsure", fake.lastPrompt.contains("If unsure, reply OTHER"));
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
