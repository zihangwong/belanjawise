package belanjawise;

/**
 * Thrown when text from the user or from a data file cannot be understood:
 * a bad amount, date, notification or file line. The message is shown to the user.
 */
public class InvalidInputException extends Exception {

    /** @param message a clear explanation the user can act on */
    public InvalidInputException(String message) {
        super(message);
    }
}
