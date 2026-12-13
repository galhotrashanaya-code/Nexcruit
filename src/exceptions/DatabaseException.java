package exceptions;

/**
 * Wraps JDBC / MySQL database exceptions for clean error reporting.
 * Concept used: Custom Exception Handling and Exception Chaining.
 */
public class DatabaseException extends NexcruitException {
    private static final long serialVersionUID = 1L;

    public DatabaseException(String message) {
        super(message);
    }

    public DatabaseException(String message, Throwable cause) {
        super(message);
        initCause(cause);
    }
}
