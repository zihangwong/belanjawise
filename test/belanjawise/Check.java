package belanjawise;

/**
 * A tiny assertion helper for our hand-written test runner (no JUnit needed).
 * Every check prints a line only when it fails, and counts passes and failures.
 */
public final class Check {

    /** A piece of test code that may throw. */
    public interface Block {
        void run() throws Exception;
    }

    static int passed = 0;
    static int failed = 0;

    private Check() {
    }

    /**
     * Passes when expected equals actual. Two numbers are equal when they have
     * the same value, so 1200 and 1200L count as equal.
     */
    public static void equal(String name, Object expected, Object actual) {
        boolean same;
        if (expected instanceof Number && actual instanceof Number) {
            same = expected.toString().equals(actual.toString());
        } else if (expected == null) {
            same = actual == null;
        } else {
            same = expected.equals(actual);
        }
        if (same) {
            passed++;
        } else {
            fail(name, "expected <" + expected + "> but got <" + actual + ">");
        }
    }

    /** Passes when the condition is true. */
    public static void isTrue(String name, boolean condition) {
        if (condition) {
            passed++;
        } else {
            fail(name, "condition was false");
        }
    }

    /** Passes when the block throws an exception of the given type (or a subclass). */
    public static void throwsType(String name, Class<? extends Throwable> type, Block block) {
        try {
            block.run();
            fail(name, "expected " + type.getSimpleName() + " but nothing was thrown");
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                passed++;
            } else {
                fail(name, "expected " + type.getSimpleName() + " but got " + t);
            }
        }
    }

    /** Records one failure and prints why. */
    static void fail(String name, String why) {
        failed++;
        System.out.println("FAIL  " + name + ": " + why);
    }
}
