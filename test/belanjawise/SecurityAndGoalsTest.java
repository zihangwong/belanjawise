package belanjawise;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;

/**
 * Tests for salted password hashes (with the upgrade from the older SHA-256 ones) and for savings
 * goals: the monthly amount needed by a deadline, money put aside this month, the store's checks and
 * goals.txt. No internet.
 */
public class SecurityAndGoalsTest {

    /** Runs every check. */
    public static void run() throws Exception {
        passwords();
        goalMath();
        goalStore();
        goalsFile();
    }

    private static void passwords() {
        String a = PasswordUtil.hashSecure("hunter22");
        String b = PasswordUtil.hashSecure("hunter22");
        Check.isTrue("secure hash has the pbkdf2 format", a.startsWith("pbkdf2$") && a.split("\\$").length == 4);
        Check.isTrue("two hashes of one password differ (random salt)", !a.equals(b));
        Check.isTrue("right password verifies", PasswordUtil.verify("hunter22", a));
        Check.isTrue("wrong password fails", !PasswordUtil.verify("hunter23", a));
        Check.isTrue("empty password fails", !PasswordUtil.verify("", a));
        Check.isTrue("old SHA-256 hash still verifies", PasswordUtil.verify("admin123", PasswordUtil.hash("admin123")));
        Check.isTrue("old SHA-256 hash rejects a wrong password", !PasswordUtil.verify("admin124", PasswordUtil.hash("admin123")));
        Check.isTrue("old hash needs an upgrade", PasswordUtil.needsUpgrade(PasswordUtil.hash("x")));
        Check.isTrue("new hash needs no upgrade", !PasswordUtil.needsUpgrade(a));
        Check.isTrue("damaged hash fails safely", !PasswordUtil.verify("hunter22", "pbkdf2$abc$zz$11"));
        Check.isTrue("hash with missing parts fails", !PasswordUtil.verify("hunter22", "pbkdf2$100000$00"));
        Check.isTrue("null stored hash fails", !PasswordUtil.verify("hunter22", null));
        Check.isTrue("no plain password inside the hash", !a.contains("hunter22"));

        MemberUser user = new MemberUser("amir", PasswordUtil.hash("pass1234"));
        Check.isTrue("user with an old hash can log in", user.checkPassword("pass1234"));
        user.setPasswordHash(PasswordUtil.hashSecure("pass1234"));
        Check.isTrue("user with a new hash can log in", user.checkPassword("pass1234"));
        Check.isTrue("user with a new hash rejects a wrong password", !user.checkPassword("pass12345"));
    }

    private static void goalMath() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        Goal laptop = new Goal(1, "amir", "Laptop", 300000, 60000, "2027-05-31", "", 0);
        Check.equal("months left Dec to May counts both", 6, laptop.monthsLeft(today));
        Check.equal("monthly needed rounds up", 40000L, laptop.monthlyNeeded(today));
        Check.equal("remaining", 240000L, laptop.remainingSen());
        Check.equal("percent", 20, laptop.percent());

        Goal odd = new Goal(2, "amir", "Trip", 100000, 0, "2027-02-15", "", 0);
        Check.equal("3 months, rounded up to the sen", 33334L, odd.monthlyNeeded(today));

        Goal late = new Goal(3, "amir", "Late", 50000, 10000, "2026-11-30", "", 0);
        Check.equal("deadline passed: everything now", 40000L, late.monthlyNeeded(today));

        Goal open = new Goal(4, "amir", "Rainy day", 100000, 0, "", "", 0);
        Check.equal("no deadline: no monthly amount", 0L, open.monthlyNeeded(today));

        Goal done = new Goal(5, "amir", "Done", 10000, 12000, "2027-01-31", "", 0);
        Check.isTrue("reached", done.isReached());
        Check.equal("reached needs nothing", 0L, done.monthlyNeeded(today));
        Check.equal("percent caps at 100", 100, done.percent());

        Goal g = new Goal(6, "amir", "Phone", 200000, 0, "2027-06-30", "", 0);
        g.addSaved(5000, "2026-12");
        g.addSaved(2500, "2026-12");
        Check.equal("saved total", 7500L, g.getSavedSen());
        Check.equal("saved this month", 7500L, g.savedIn("2026-12"));
        Check.equal("nothing for another month", 0L, g.savedIn("2027-01"));
        g.addSaved(-10000, "2026-12");
        Check.equal("taking out never goes below 0", 0L, g.getSavedSen());
        Check.equal("this month follows the real change", 0L, g.savedIn("2026-12"));
        g.addSaved(3000, "2027-01");
        Check.equal("a new month starts again", 3000L, g.savedIn("2027-01"));
        Check.equal("old month forgotten", 0L, g.savedIn("2026-12"));
    }

    private static void goalStore() throws Exception {
        GoalStore store = new GoalStore();
        Goal a = store.create("amir", "  Laptop ", 300000, "2027-05-31");
        Check.equal("name trimmed", "Laptop", a.getName());
        Check.equal("first id", 1, a.getId());
        Check.equal("second id", 2, store.create("amir", "Trip", 100000, "").getId());
        Check.throwsType("blank name", InvalidInputException.class, () -> store.create("amir", " ", 100, ""));
        Check.throwsType("zero target", InvalidInputException.class, () -> store.create("amir", "X", 0, ""));
        Check.throwsType("long name", InvalidInputException.class,
                () -> store.create("amir", "x".repeat(41), 100, ""));
        Check.equal("for user", 2, store.forUser("amir").length);
        Check.equal("other user has none", 0, store.forUser("siti").length);
        Check.isTrue("find own goal", store.find(1, "amir") == a);
        Check.isTrue("cannot find another user's goal", store.find(1, "siti") == null);
        Check.isTrue("delete own goal", store.delete(2, "amir"));
        Check.isTrue("cannot delete twice", !store.delete(2, "amir"));
        for (int i = 0; i < GoalStore.MAX_PER_USER - 1; i++) {
            store.create("amir", "Goal " + i, 1000, "");
        }
        Check.throwsType("at most 10 goals", InvalidInputException.class, () -> store.create("amir", "One more", 100, ""));
        Check.equal("delete all for user", GoalStore.MAX_PER_USER, store.deleteAllForUser("amir"));
        Check.equal("store empty", 0, store.size());
    }

    private static void goalsFile() throws Exception {
        File dir = Files.createTempDirectory("bw-goals").toFile();
        try {
            FileManager files = new FileManager(dir.getPath());
            GoalStore store = new GoalStore();
            Goal g = store.create("amir", "New|line laptop", 300000, "2027-05-31");
            g.addSaved(12345, "2026-12");
            files.saveGoals(store);
            GoalStore loaded = new GoalStore();
            Check.equal("no lines skipped", 0, files.loadGoals(loaded));
            Goal back = loaded.find(1, "amir");
            Check.isTrue("goal came back", back != null);
            Check.equal("bar in the name made safe", "New/line laptop", back.getName());
            Check.equal("saved came back", 12345L, back.getSavedSen());
            Check.equal("this month came back", 12345L, back.savedIn("2026-12"));
            Check.equal("deadline came back", "2027-05-31", back.getDeadline());
            Check.equal("next id continues", 2, loaded.create("amir", "Next", 100, "").getId());
            Files.writeString(new File(dir, "goals.txt").toPath(), "bad line\n1|amir|X|0|0|||0\n");
            Check.equal("bad lines skipped", 2, files.loadGoals(new GoalStore()));
            Check.equal("missing file means no goals", 0, new FileManager(new File(dir, "none").getPath())
                    .loadGoals(new GoalStore()));
        } finally {
            File[] all = dir.listFiles();
            for (int i = 0; all != null && i < all.length; i++) {
                all[i].delete();
            }
            dir.delete();
        }
    }
}
