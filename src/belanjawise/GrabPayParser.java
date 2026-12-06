package belanjawise;

/** Reads payment notifications from GrabPay. (Person C) */
public class GrabPayParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.GRABPAY;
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
