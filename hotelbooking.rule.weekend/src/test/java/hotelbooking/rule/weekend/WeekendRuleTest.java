package hotelbooking.rule.weekend;

import hotelbooking.model.dto.PricingSettingsDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeekendRuleTest {

    private final WeekendRule rule = new WeekendRule();

    private final PricingSettingsDTO settings = PricingSettingsDTO.builder().weekendSurchargePercent(new BigDecimal("20")).build();

    @Test
    void onlyFridayAndSaturdayNightsCostMore() {
        assertPrice("100", "2027-01-14");  // Thursday
        assertPrice("120", "2027-01-15");
        assertPrice("120", "2027-01-16");
        assertPrice("100", "2027-01-17");  // Sunday
    }

    @Test
    void surchargeIsAddedToThePriceOfTheRulesBefore() {
        // 130 is the price after a peak season of +30%
        assertEquals(0, new BigDecimal("156").compareTo(
                rule.apply(new BigDecimal("130"), LocalDate.of(2027, 1, 15), 1, settings)));
    }

    private void assertPrice(String expected, String night) {
        BigDecimal price = rule.apply(new BigDecimal("100"), LocalDate.parse(night), 1, settings);
        assertEquals(0, new BigDecimal(expected).compareTo(price), night + " costs " + price);
    }

}
