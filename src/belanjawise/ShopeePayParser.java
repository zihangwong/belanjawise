package belanjawise;

/** Reads payment notifications from ShopeePay. (Person C) */
public class ShopeePayParser extends NotificationParser {

    @Override
    public String getApp() {
        return PaymentApp.SHOPEEPAY;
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
