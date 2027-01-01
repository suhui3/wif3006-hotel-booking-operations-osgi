package hotelbooking.model.exception;

public class InvalidRedemptionException extends IllegalArgumentException {
    public InvalidRedemptionException(String message) {
        super(message);
    }
}
