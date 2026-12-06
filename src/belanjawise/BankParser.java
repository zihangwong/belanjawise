package belanjawise;

/** Reads payment notifications from bank apps (Maybank MAE, CIMB and other DuitNow banks). (Person C) */
public class BankParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.OTHER_BANK;
    }

    @Override
    public boolean canParse(String text) {
        throw new UnsupportedOperationException("TODO Multi-app (Person C)");
    }

    @Override
    public ParsedNotification parse(String text) throws InvalidInputException {
        throw new UnsupportedOperationException("TODO Multi-app (Person C)");
    }
}
