package hotelbooking.rule.longstay;

import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.rooms.ifce.IPricingRule;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Takes the long-stay discount off every night of a stay that is long enough.
 */
public class LongStayRule implements IPricingRule {

    @Override
    public int order() {
        return 3;
    }

    @Override
    public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
        return stayNights >= settings.getLongStayMinNights()
                ? IPricingRule.changeByPercent(price, settings.getLongStayDiscountPercent().negate())
                : price;
    }

}
