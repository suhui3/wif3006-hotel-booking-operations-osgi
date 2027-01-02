package hotelbooking.rooms.ifce;

import hotelbooking.model.dto.PricingSettingsDTO;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * One rule that changes the price of a room for one night. Each rule is a service in a bundle of its own, so a rule can
 * be added, started or stopped without changing another bundle.
 */
public interface IPricingRule {

    /**
     * The rule with the lowest number is applied first.
     */
    int order();

    /**
     * Returns the new price, or the same price when the rule does not apply. Do not round here:
     * the calculator rounds once, after the last rule.
     */
    BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings);

    /**
     * Changes a price by a percentage, for example 20 for +20% or -10 for -10%.
     */
    static BigDecimal changeByPercent(BigDecimal price, BigDecimal percent) {
        return price.multiply(BigDecimal.valueOf(100).add(percent)).movePointLeft(2);
    }

}
