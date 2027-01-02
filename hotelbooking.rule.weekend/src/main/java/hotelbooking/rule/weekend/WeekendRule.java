package hotelbooking.rule.weekend;

import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.rooms.ifce.IPricingRule;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;

/**
 * Adds the weekend surcharge on Friday and Saturday nights, on top of a peak season.
 */
public class WeekendRule implements IPricingRule {

    @Override
    public int order() {
        return 2;
    }

    @Override
    public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
        boolean weekendNight = night.getDayOfWeek() == DayOfWeek.FRIDAY || night.getDayOfWeek() == DayOfWeek.SATURDAY;
        return weekendNight ? IPricingRule.changeByPercent(price, settings.getWeekendSurchargePercent()) : price;
    }

}
