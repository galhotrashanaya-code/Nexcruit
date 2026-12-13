package exceptions;

/**
 * Thrown when a deactivated user account attempts to log in.
 * Concept used: Custom Exception Handling and Inheritance.
 */
public class AccountDeactivatedException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public AccountDeactivatedException(String message) {
        super(message);
    }
}
