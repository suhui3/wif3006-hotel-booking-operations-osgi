package hotelbooking.model.exception;

/**
 * Thrown when something does not exist, or is not the user's. Used instead of the EntityNotFoundException of JPA, so that
 * client bundles do not need to import JPA.
 */
public class NotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public NotFoundException(String message) {
        super(message);
    }

}
