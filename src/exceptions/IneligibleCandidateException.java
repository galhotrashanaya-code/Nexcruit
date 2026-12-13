package exceptions;


public class IneligibleCandidateException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public IneligibleCandidateException(String message) {
        super(message);
    }
}
