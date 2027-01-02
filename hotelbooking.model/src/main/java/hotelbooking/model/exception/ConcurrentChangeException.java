package hotelbooking.model.exception;

/**
 * Thrown when a change is not saved, because someone else changed the same booking after it was read. To notice it, call
 * flush() on the EntityManager and catch the OptimisticLockException of JPA. Without flush() the error comes only when the
 * transaction ends, and then as another exception.
 */
public class ConcurrentChangeException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ConcurrentChangeException(String message, Throwable cause) {
        super(message, cause);
    }

}
