package exceptions;

/**
 * Thrown when a user tries to register with an email address that is already in use.
 * Extends InvalidInputException for backward compatibility with existing callers.
 */
public class DuplicateEmailException extends InvalidInputException {
    private static final long serialVersionUID = 1L;

    public DuplicateEmailException(String message) {
        super(message);
    }
}
