package belanjawise;

/**
 * Reads the payment notifications of one app. Abstract parent of TngNotificationParser,
 * ShopeePayParser, GrabPayParser and BankParser: each app words its notifications differently,
 * so each subclass decides how to recognise and read them (polymorphism).
 * NotificationReader asks each parser in turn whether it can read a notification.
 */
public abstract class NotificationParser {

    /** The PaymentApp code this parser reads, e.g. PaymentApp.SHOPEEPAY. */
    public abstract String getApp();

    /** True if the text looks like a notification from this parser's app. Never throws. */
    public abstract boolean canParse(String text);

    /**
     * Finds the amount, the type (expense, income, transfer) and the merchant.
     *
     * @throws InvalidInputException if the text has no amount or cannot be read
     */
    public abstract ParsedNotification parse(String text) throws InvalidInputException;
}
