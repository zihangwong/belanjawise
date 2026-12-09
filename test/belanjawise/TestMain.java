package belanjawise;

/**
 * Runs every test class in a fixed order and prints "PASSED n, FAILED m".
 * Exits with code 1 when anything failed, so scripts/test.sh can report it.
 */
public class TestMain {

    /** Entry point for scripts/test.sh and scripts/test.ps1. */
    public static void main(String[] args) {
        runSuite("ModelTest", ModelTest::run);
        runSuite("StoresTest", StoresTest::run);
        runSuite("FileManagerTest", FileManagerTest::run);
        runSuite("InputHelperTest", InputHelperTest::run);
        runSuite("ClassifierTest", ClassifierTest::run);
        runSuite("ParserTest", ParserTest::run);
        runSuite("ReportTest", ReportTest::run);
        runSuite("NotificationReaderTest", NotificationReaderTest::run);
        runSuite("NotificationCorpusTest", NotificationCorpusTest::run);
        runSuite("SecurityAndGoalsTest", SecurityAndGoalsTest::run);
        runSuite("AIHelperTest", AIHelperTest::run);
        runSuite("AIAdvisorTest", AIAdvisorTest::run);
        runSuite("AdviceRulesTest", AdviceRulesTest::run);
        runSuite("AppFlowTest", AppFlowTest::run);

        System.out.println("PASSED " + Check.passed + ", FAILED " + Check.failed);
        if (Check.failed > 0) {
            System.exit(1);
        }
    }

    /** Runs one test class; an exception it does not expect counts as one failure. */
    private static void runSuite(String name, Check.Block suite) {
        try {
            suite.run();
        } catch (Throwable t) {
            Check.fail(name, "stopped by unexpected " + t);
        }
    }
}
