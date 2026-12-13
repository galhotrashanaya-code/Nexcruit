package exceptions;

/**
 * Thrown during password updates, login checks, or authentication failures.
 * Concept used: Custom Exception Handling and Inheritance.
 */
public class AuthenticationException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public AuthenticationException(String message) {
        super(message);
    }
}
