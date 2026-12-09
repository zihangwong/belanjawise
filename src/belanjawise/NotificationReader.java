package belanjawise;

/**
 * Reads a notification from any supported app: keeps one parser per app in a plain
 * NotificationParser[] array and uses the first one whose canParse() says yes. (Person C)
 * Touch 'n Go is last, because it also takes notifications that name no app at all.
 */
public class NotificationReader {

    private final NotificationParser[] parsers;
    private final int parserCount;

    /** Creates the parsers for every supported app. */
    public NotificationReader() {
        parsers = new NotificationParser[5];
        int n = 0;
        parsers[n++] = new ShopeePayParser();
        parsers[n++] = new GrabPayParser();
        parsers[n++] = new BoostParser();
        parsers[n++] = new BankParser();
        parsers[n++] = new TngNotificationParser();
        parserCount = n;
    }

    /**
     * Reads a completed bank alert from a bank app identified by the Android listener.
     *
     * @throws InvalidInputException when the notification does not describe a completed payment
     */
    public ParsedNotification readBankAlert(String app, String text) throws InvalidInputException {
        if (!PaymentApp.isBank(app) || !BankNotification.looksCompleted(text)) {
            throw new InvalidInputException("This notification is not a completed bank payment.");
        }
        return NotificationParser.read(app, text);
    }

    /**
     * Reads one notification from any supported app.
     *
     * @throws InvalidInputException if no parser recognises the text, or the parser cannot read it
     */
    /**
     * The sender part of a notification: its first line when it has several, or the words before a
     * colon near the start ("Maybank MAE: You have ..."). Null when there is none.
     */
    static String headerOf(String text) {
        String t = text.trim();
        int newline = t.indexOf('\n');
        if (newline > 0) {
            return t.substring(0, newline).trim();
        }
        int colon = t.indexOf(':');
        return colon > 0 && colon <= 30 ? t.substring(0, colon).trim() : null;
    }

    public ParsedNotification read(String text) throws InvalidInputException {
        if (text == null || text.trim().isEmpty()) {
            throw new InvalidInputException("The notification text is empty.");
        }
        // the sender line ("Touch 'n Go eWallet: ..." or a first line of its own) names the app most reliably
        String header = headerOf(text);
        if (header != null) {
            for (int i = 0; i < parserCount; i++) {
                if (parsers[i].namedIn(header)) {
                    return parsers[i].parse(text);
                }
            }
        }
        for (int i = 0; i < parserCount; i++) {
            if (parsers[i].canParse(text)) {
                return parsers[i].parse(text);
            }
        }
        throw new InvalidInputException("Unknown app: paste a notification from Touch 'n Go, ShopeePay, GrabPay, "
                + "Boost or a bank that shows an amount like RM12.50.");
    }
}
