package belanjawise;

/**
 * Thrown by AIHelper when the AI cannot answer: no config.txt, no key, no internet,
 * an HTTP error or a reply we cannot read. Callers catch it and show a fallback message.
 */
public class AIServiceException extends Exception {

    /** @param message a short reason, shown inside the fallback message */
    public AIServiceException(String message) {
        super(message);
    }
}
