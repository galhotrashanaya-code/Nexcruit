package exceptions;


public class DuplicateApplicationException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public DuplicateApplicationException(String message) {
        super(message);
    }
}
