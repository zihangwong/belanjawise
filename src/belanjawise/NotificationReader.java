package belanjawise;

/**
 * Reads a notification from any supported app: keeps one parser per app in a plain
 * NotificationParser[] array and uses the first one whose canParse() says yes. (Person C)
 */
public class NotificationReader {

    /** Creates the parsers for every supported app. */
    public NotificationReader() {
    }

    /**
     * Reads one notification from any supported app.
     *
     * @throws InvalidInputException if no parser recognises the text, or the parser cannot read it
     */
    public ParsedNotification read(String text) throws InvalidInputException {
        throw new UnsupportedOperationException("TODO Multi-app (Person C)");
    }
}
