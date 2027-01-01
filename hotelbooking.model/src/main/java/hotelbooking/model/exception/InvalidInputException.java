package hotelbooking.model.exception;

import lombok.Getter;

import java.util.Map;

/**
 * Thrown when the input of a user breaks the rules of its DTO. The message can be shown to the user.
 */
@Getter
public class InvalidInputException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    // Field, for example "addressDTO.city", and its error message
    private final Map<String, String> fieldErrors;

    public InvalidInputException(Map<String, String> fieldErrors) {
        super(String.join("; ", fieldErrors.values()));
        this.fieldErrors = fieldErrors;
    }

}
