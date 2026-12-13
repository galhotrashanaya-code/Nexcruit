package exceptions;

/**
 * Thrown when attempting to schedule a duplicate interview slot for a candidate.
 * Concept used: Custom Exception Handling and Inheritance.
 */
public class DuplicateSlotException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public DuplicateSlotException(String message) {
        super(message);
    }
}
