package hotelbooking.rule.peakseason;

import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Two seasons: +30% from 20 December to 3 January, and +50% on 10 January only.
 */
class PeakSeasonRuleTest {

    private final PeakSeasonRule rule = new PeakSeasonRule();

    private final PricingSettingsDTO settings = PricingSettingsDTO.builder().peakSeasons(List.of(
            new PeakSeasonDTO("Christmas", LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 3), new BigDecimal("30")),
            new PeakSeasonDTO("Festival", LocalDate.of(2027, 1, 10), LocalDate.of(2027, 1, 10), new BigDecimal("50")))).build();

    @Test
    void firstAndLastNightOfASeasonCostMore() {
        assertPrice("100", "2026-12-19");
        assertPrice("130", "2026-12-20");
        assertPrice("130", "2027-01-03");
        assertPrice("100", "2027-01-04");
    }

    @Test
    void aSeasonCanBeOneNight() {
        assertPrice("100", "2027-01-09");
        assertPrice("150", "2027-01-10");
        assertPrice("100", "2027-01-11");
    }

    @Test
    void hotelWithoutSeasonsKeepsThePrice() {
        assertEquals(new BigDecimal("100"),
                rule.apply(new BigDecimal("100"), LocalDate.of(2026, 12, 20), 1, new PricingSettingsDTO()));
    }

    private void assertPrice(String expected, String night) {
        BigDecimal price = rule.apply(new BigDecimal("100"), LocalDate.parse(night), 1, settings);
        assertEquals(0, new BigDecimal(expected).compareTo(price), night + " costs " + price);
    }

}
