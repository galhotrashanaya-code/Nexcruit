package exceptions;


public class InvalidInputException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public InvalidInputException(String message) {
        super(message);
    }
}
