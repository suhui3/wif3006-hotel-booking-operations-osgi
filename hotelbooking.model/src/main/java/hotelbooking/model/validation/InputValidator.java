package hotelbooking.model.validation;

import hotelbooking.model.exception.InvalidInputException;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.hibernate.validator.HibernateValidator;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Checks the rules that are written on a DTO, such as @NotBlank. Spring did this for a parameter with @Valid. Here the
 * client calls it before it passes the DTO to a service.
 */
public final class InputValidator {

    // The provider is named here, because the usual search for it does not look into other bundles
    private static final Validator VALIDATOR = Validation.byProvider(HibernateValidator.class)
            .providerResolver(() -> List.of(new HibernateValidator()))
            .configure()
            .ignoreXmlConfiguration()
            .messageInterpolator(new ParameterMessageInterpolator())
            .buildValidatorFactory()
            .getValidator();

    private InputValidator() {
    }

    /**
     * @throws InvalidInputException if a value breaks a rule
     */
    public static void requireValid(Object input) {
        Map<String, String> fieldErrors = new TreeMap<>();
        VALIDATOR.validate(input).stream()
                .sorted(Comparator.comparing(ConstraintViolation::getMessage))
                .forEach(violation -> fieldErrors.merge(violation.getPropertyPath().toString(), violation.getMessage(),
                        (first, next) -> first + "; " + next));
        if (!fieldErrors.isEmpty()) {
            throw new InvalidInputException(fieldErrors);
        }
    }

}
