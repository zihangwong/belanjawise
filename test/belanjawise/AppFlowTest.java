package belanjawise;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;

/** Tests for Task 3 (Person B): end-to-end menu flows through App. Filled in by the owner of that task. */
public class AppFlowTest {

    private static PrintStream realOut;

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        realOut = System.out;
        keywordExpenseFlow();
        aiFallbackFlow();
        adminFlow();
        garbageInputFlow();
        inputEndsMidMenu();
        importInboxFlow();
        registerIncomeFlow();
    }

    /** Register ali, log in, add an expense classified by the keyword table, then logout twice. */
    private static void keywordExpenseFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        String input = "2\nali\npw123\n\n1\nali\npw123\n1\nRestoran Ah Seng\n12.50\n2026-12-03\n0\n0\n";
        String out = capture(input, dir);
        String transactions = new String(Files.readAllBytes(dir.resolve("transactions.txt")), "UTF-8");
        Check.isTrue("keyword expense saved",
                transactions.contains("|ali|EXPENSE|2026-12-03|1250|FOOD|Restoran Ah Seng|MANUAL"));
        Check.isTrue("users.txt created", Files.exists(dir.resolve("users.txt")));
    }

    /** An unknown merchant with no config.txt falls back to asking the user, and the choice is learned. */
    private static void aiFallbackFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        String input = "2\nali\npw123\n\n1\nali\npw123\n1\nWarung Pak Abu\n9\n2026-12-03\n1\n0\n0\n";
        String out = capture(input, dir);
        Check.isTrue("AI fallback message shown", out.contains("AI is unavailable right now"));
        String transactions = new String(Files.readAllBytes(dir.resolve("transactions.txt")), "UTF-8");
        Check.isTrue("expense saved with chosen category", transactions.contains("|FOOD|Warung Pak Abu|"));
        String rules = new String(Files.readAllBytes(dir.resolve("merchant_rules.txt")), "UTF-8");
        Check.isTrue("chosen category learned", rules.contains("ali|WARUNG PAK ABU|FOOD"));
    }

    /** First run creates admin/admin123; logging in as admin lists users including the ADMIN role. */
    private static void adminFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        String out = capture("1\nadmin\nadmin123\n1\n0\n0\n", dir);
        Check.isTrue("admin listed", out.contains("admin"));
        Check.isTrue("role shown", out.contains("ADMIN"));
    }

    /** Letters and out-of-range numbers at the main menu are re-prompted, never crash. */
    private static void garbageInputFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        capture("x\n9\n\n0\n", dir);
        Check.isTrue("garbage input returns normally", true);
    }

    /** When the scripted input runs out, run() saves and returns quietly. */
    private static void inputEndsMidMenu() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        capture("1\nadmin\nadmin123\n", dir);
        Check.isTrue("users.txt exists after input ends", Files.exists(dir.resolve("users.txt")));
    }

    /** Menu 12 imports every notification in inbox.txt: one known, one unreadable. */
    private static void importInboxFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        String inbox = "You have paid RM12.50 to RESTORAN AH SENG.\n\nhello\n";
        Files.write(dir.resolve("inbox.txt"), inbox.getBytes("UTF-8"));
        String input = "2\nali\npw123\n\n1\nali\npw123\n12\n2026-12-03\n0\n0\n";
        String out = capture(input, dir);
        Check.isTrue("import counts one imported one skipped", out.contains("Imported 1, skipped 1"));
        String transactions = new String(Files.readAllBytes(dir.resolve("transactions.txt")), "UTF-8");
        Check.isTrue("imported notification saved", transactions.contains("|ali|EXPENSE|2026-12-03|1250|FOOD|"));
        Check.isTrue("inbox emptied after import", new String(Files.readAllBytes(dir.resolve("inbox.txt")), "UTF-8").trim().isEmpty());
    }

    /** Registering with a monthly income stores it in profiles.txt in sen. */
    private static void registerIncomeFlow() throws Exception {
        Path dir = Files.createTempDirectory("belanjawise-test");
        String input = "2\nbob\npw123\n3000\n0\n";
        capture(input, dir);
        String profiles = new String(Files.readAllBytes(dir.resolve("profiles.txt")), "UTF-8");
        Check.isTrue("income saved in profiles.txt", profiles.contains("|300000"));
    }

    /** Runs one App against a temp directory, capturing System.out (restored afterwards). */
    private static String capture(String input, Path dir) throws Exception {
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        System.setOut(new PrintStream(captured, true, "UTF-8"));
        try {
            App app = new App(new Scanner(input), dir.toString(), dir.resolve("no-such-config.txt").toString());
            app.run();
        } finally {
            System.setOut(realOut);
        }
        return captured.toString("UTF-8");
    }
}
