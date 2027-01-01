package hotelbooking.model.exception;

public class RoomsUnavailableException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public RoomsUnavailableException(String message) {
        super(message);
    }

}
