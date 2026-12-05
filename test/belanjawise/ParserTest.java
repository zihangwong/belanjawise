package belanjawise;

/** Tests for Task 4 (Person C): TngNotificationParser. */
public class ParserTest {

    private static final TngNotificationParser PARSER = new TngNotificationParser();

    /** Runs every check in this class. Called by TestMain. */
    static void run() throws Exception {
        ParsedNotification paid = PARSER.parse("You have paid RM12.50 to RESTORAN AH SENG.");
        Check.equal("paid: type", "EXPENSE", paid.getType());
        Check.equal("paid: amount", 1250L, paid.getAmountSen());
        Check.equal("paid: merchant", "RESTORAN AH SENG", paid.getMerchant());
        Check.equal("paid: category to classify", null, paid.getFixedCategory());

        ParsedNotification received = PARSER.parse("You have received RM50.00 from TAN AH KOW");
        Check.equal("received: type", "INCOME", received.getType());
        Check.equal("received: amount", 5000L, received.getAmountSen());
        Check.equal("received: merchant", "TAN AH KOW", received.getMerchant());
        Check.equal("received: category", "TRANSFER_IN", received.getFixedCategory());

        ParsedNotification reload = PARSER.parse("Reload of RM100.00 is successful");
        Check.equal("reload: type", "TRANSFER", reload.getType());
        Check.equal("reload: amount", 10000L, reload.getAmountSen());
        Check.equal("reload: category", "INTERNAL", reload.getFixedCategory());

        ParsedNotification refund = PARSER.parse("Refund of RM5.00 from Shopee");
        Check.equal("refund: type", "INCOME", refund.getType());
        Check.equal("refund: amount", 500L, refund.getAmountSen());
        Check.equal("refund: merchant", "Shopee", refund.getMerchant());
        Check.equal("refund: category", "REFUND", refund.getFixedCategory());

        Check.equal("comma amount", 123450L,
                PARSER.parse("RM1,234.50 paid to KEDAI X").getAmountSen());

        Check.throwsType("no amount throws", InvalidInputException.class,
                () -> PARSER.parse("Weekend deal! Grab your vouchers"));
    }
}
