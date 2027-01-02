package hotelbooking.rooms.impl;

import hotelbooking.model.dto.NightPriceDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IPricingRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.function.UnaryOperator;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Uses its own simple rules, because the real ones are in other bundles and have their own tests.
 */
class PricingCalculatorTest {

    private static final LocalDate FRI = LocalDate.of(2027, 1, 15);

    @Test
    void withoutRulesEveryNightCostsTheBasePrice() {
        assertEquals(List.of("120.00", "120.00", "120.00"), amounts(3));
    }

    @Test
    void rulesAreAppliedInTheirOrder() {
        // (100 + 10) x 2, and not 100 x 2 + 10, whatever the order in which the rules are found
        IPricingRule plusTen = rule(1, price -> price.add(BigDecimal.TEN));
        IPricingRule timesTwo = rule(2, price -> price.multiply(BigDecimal.valueOf(2)));

        assertEquals("220.00", priceOneNight("100", 1, plusTen, timesTwo).getAmount().toString());
        assertEquals("220.00", priceOneNight("100", 1, timesTwo, plusTen).getAmount().toString());
    }

    @Test
    void everyRuleGetsTheNightAndTheLengthOfTheStay() {
        IPricingRule rule = new IPricingRule() {
            @Override
            public int order() {
                return 1;
            }

            @Override
            public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
                return BigDecimal.valueOf(night.getDayOfMonth() * 10L + stayNights);
            }
        };

        assertEquals(List.of("153.00", "163.00", "173.00"), amounts(3, rule));
    }

    @Test
    void thePriceOfOneRoomIsRoundedBeforeTheQuantity() {
        // 33.33 + 20% = 39.996 for one room, so 3 rooms cost 3 x 40.00 and not 119.99
        IPricingRule plusTwentyPercent = rule(1, price -> IPricingRule.changeByPercent(price, new BigDecimal("20")));

        assertEquals(new NightPriceDTO(FRI, RoomType.DOUBLE, 3, new BigDecimal("33.33"), new BigDecimal("6.67"), new BigDecimal("120.00")),
                priceOneNight("33.33", 3, plusTwentyPercent));
    }

    @Test
    void priceIsRoundedOnlyAfterTheLastRule() {
        // 0.05 + 10% + 10% = 0.0605. Rounding after the first rule would give 0.07
        IPricingRule plusTenPercent = rule(1, price -> IPricingRule.changeByPercent(price, BigDecimal.TEN));

        assertEquals("0.06", priceOneNight("0.05", 1, plusTenPercent, plusTenPercent).getAmount().toString());
    }

    @Test
    void discountGivesANegativeAdjustment() {
        IPricingRule minusTenPercent = rule(1, price -> IPricingRule.changeByPercent(price, new BigDecimal("-10")));

        assertEquals(new BigDecimal("-12.00"), priceOneNight("120", 1, minusTenPercent).getAdjustment());
    }

    private List<String> amounts(int nights, IPricingRule... rules) {
        return new PricingCalculator(List.of(rules)).priceNights(RoomType.SINGLE, 1, new BigDecimal("120"),
                FRI, FRI.plusDays(nights), new PricingSettingsDTO()).stream().map(line -> line.getAmount().toString()).toList();
    }

    private NightPriceDTO priceOneNight(String basePrice, int quantity, IPricingRule... rules) {
        return new PricingCalculator(List.of(rules)).priceNights(RoomType.DOUBLE, quantity, new BigDecimal(basePrice),
                FRI, FRI.plusDays(1), new PricingSettingsDTO()).get(0);
    }

    private IPricingRule rule(int order, UnaryOperator<BigDecimal> change) {
        return new IPricingRule() {
            @Override
            public int order() {
                return order;
            }

            @Override
            public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
                return change.apply(price);
            }
        };
    }

}
