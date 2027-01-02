package hotelbooking.rule.longstay;

import hotelbooking.model.dto.PricingSettingsDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LongStayRuleTest {

    private final LongStayRule rule = new LongStayRule();

    private final PricingSettingsDTO settings = PricingSettingsDTO.builder().longStayDiscountPercent(new BigDecimal("10")).build();

    @Test
    void discountStartsAtSevenNights() {
        assertPrice("100", 6);
        assertPrice("90", 7);
        assertPrice("90", 8);
    }

    @Test
    void theMinimumOfTheHotelIsUsed() {
        settings.setLongStayMinNights(3);

        assertPrice("100", 2);
        assertPrice("90", 3);
    }

    private void assertPrice(String expected, long stayNights) {
        BigDecimal price = rule.apply(new BigDecimal("100"), LocalDate.of(2027, 1, 11), stayNights, settings);
        assertEquals(0, new BigDecimal(expected).compareTo(price), stayNights + " nights cost " + price + " each");
    }

}
