package hotelbooking.rule.peakseason;

import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.rooms.ifce.IPricingRule;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Raises the base price on every night of a peak season. The end date is the last peak night.
 */
public class PeakSeasonRule implements IPricingRule {

    @Override
    public int order() {
        return 1;
    }

    @Override
    public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
        return settings.getPeakSeasons().stream()
                .filter(season -> !night.isBefore(season.getStartDate()) && !night.isAfter(season.getEndDate()))
                .findFirst()  // seasons never overlap, see IPricingSettingsService
                .map(season -> IPricingRule.changeByPercent(price, season.getIncreasePercent()))
                .orElse(price);
    }

}
