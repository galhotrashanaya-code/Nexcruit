package exceptions;

/**
 * Thrown when a deactivated/inactive user attempts to log in or perform account actions.
 */
public class AccountInactiveException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public AccountInactiveException(String message) {
        super(message);
    }
}
