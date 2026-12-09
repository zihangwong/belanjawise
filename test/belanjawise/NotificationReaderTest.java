package belanjawise;

/**
 * Tests for Person C: NotificationReader and the app parsers (TNG, ShopeePay, GrabPay, Boost, bank).
 * The samples live in docs/samples/inbox.txt (one notification per block); copy that file to
 * data/inbox.txt to try "Import notifications" in the demo.
 */
public class NotificationReaderTest {

    /** Expected app, type, amount in sen, merchant and fixed category for each sample, in file order. */
    private static final String[][] EXPECTED = {
        {"TNG", "EXPENSE", "1250", "RESTORAN AH SENG", null},
        {"TNG", "EXPENSE", "890", "TEALIVE SUNWAY PYRAMID", null},
        {"TNG", "INCOME", "5000", "TAN AH KOW", "TRANSFER_IN"},
        {"MAE", "TRANSFER", "10000", "", "INTERNAL"},
        {"SHOPEEPAY", "EXPENSE", "3000", "99 Speedmart", null},
        {"SHOPEEPAY", "INCOME", "1590", "Shopee Mall", "REFUND"},
        {"GRABPAY", "EXPENSE", "2340", "Grab Food", null},
        {"GRABPAY", "TRANSFER", "5000", "", "INTERNAL"},
        {"BOOST", "EXPENSE", "650", "Kedai Kopi Hainan", null},
        {"MAE", "EXPENSE", "4500", "KEDAI RUNCIT AH SENG", null},
        {"MAE", "TRANSFER", "10000", "Touch 'n Go eWallet", "INTERNAL"},
        {"CIMB", "INCOME", "20000", "LIM WEI JIE", "TRANSFER_IN"},
        {"OTHER_BANK", "EXPENSE", "12000", "TNB", null},
    };

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        samplesChecks();
        rejectChecks();
        amountAndMerchantChecks();
    }

    /** Every sample in docs/samples/inbox.txt reads as expected. */
    private static void samplesChecks() throws Exception {
        String[] samples = new FileManager("docs/samples").readInbox();
        Check.equal("sample count", EXPECTED.length, samples.length);
        NotificationReader reader = new NotificationReader();
        for (int i = 0; i < samples.length && i < EXPECTED.length; i++) {
            ParsedNotification n = reader.read(samples[i]);
            String name = "sample " + (i + 1) + " ";
            Check.equal(name + "app", EXPECTED[i][0], n.getApp());
            Check.equal(name + "type", EXPECTED[i][1], n.getType());
            Check.equal(name + "amount", Long.parseLong(EXPECTED[i][2]), n.getAmountSen());
            if (!EXPECTED[i][3].isEmpty()) {
                Check.equal(name + "merchant", EXPECTED[i][3], n.getMerchant());
            }
            Check.equal(name + "category", EXPECTED[i][4], n.getFixedCategory());
        }
    }

    /** Unknown text, empty text and failed payments are refused with a clear message. */
    private static void rejectChecks() {
        NotificationReader reader = new NotificationReader();
        try {
            reader.read("hello");
            Check.isTrue("unknown text throws", false);
        } catch (InvalidInputException e) {
            Check.isTrue("unknown text says Unknown app", e.getMessage().startsWith("Unknown app"));
        }
        Check.throwsType("empty throws", InvalidInputException.class, () -> reader.read("   "));
        Check.throwsType("bank text without amount throws", InvalidInputException.class,
                () -> reader.read("Maybank: your statement is ready"));
        Check.throwsType("failed payment throws", InvalidInputException.class,
                () -> reader.read("ShopeePay: Payment of RM30.00 to ABC unsuccessful"));
        Check.isTrue("Shopee shop alone is not the wallet",
                !new ShopeePayParser().canParse("Refund of RM5.00 from Shopee"));
        Check.isTrue("Boost Juice is not the Boost wallet",
                !new BoostParser().canParse("You have paid RM12.00 to Boost Juice"));
        Check.isTrue("TNG takes text that names no app", new TngNotificationParser().canParse("Paid RM5.00 to KFC"));
        Check.isTrue("TNG leaves bank text to the bank", !new TngNotificationParser().canParse("CIMB: RM5.00 to KFC"));
    }

    /** The two review fixes: earliest merchant marker, and RM only when no letter is before it. */
    private static void amountAndMerchantChecks() throws Exception {
        NotificationReader reader = new NotificationReader();
        Check.equal("earliest marker wins", "SHOP", reader.read("Payment to SHOP from wallet RM5.00").getMerchant());
        Check.equal("RM inside a word is skipped", 500L, reader.read("confirm 2 items RM5.00 to KFC").getAmountSen());
        Check.equal("RM12.5 is 1250", 1250L, reader.read("Paid RM12.5 to KFC").getAmountSen());
        Check.equal("RM 1,234.50", 123450L, reader.read("Paid RM 1,234.50 to IKEA").getAmountSen());
        Check.equal("merchant stops at via", "SHOP A", reader.read("Paid RM5.00 to SHOP A via DuitNow").getMerchant());
    }
}
