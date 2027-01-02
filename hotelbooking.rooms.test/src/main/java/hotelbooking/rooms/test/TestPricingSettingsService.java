package hotelbooking.rooms.test;

import hotelbooking.model.HotelManager;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.exception.InvalidPricingException;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IPricingSettingsService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Test driver for the IPricingSettingsService service (UC-07). It knows only the interface.
 */
public class TestPricingSettingsService extends DatabaseTestDriver {

    private static final String EXAMPLE = "weekend 20, long stay 10 from 7 nights, [Festival 2027-01-18 to 2027-01-24 +30]";
    private static final int SAVES = 8;

    private IPricingSettingsService pricingSettingsService;
    private IHotelService hotelService;

    private HotelManager manager;

    public void setPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void activate() {
        if (pricingSettingsService != null) {
            System.out.println("SUCCESS - Got IPricingSettingsService service");
        } else {
            System.out.println("FAIL - could not get IPricingSettingsService service");
            return;
        }

        testCase(1, "findSettings, hotel without saved rules", "weekend 0, long stay 0 from 7 nights, []", () -> find(newHotel()));
        testCase(2, "saveSettings, two percentages and a peak season", EXAMPLE, () -> {
            Long hotelId = newHotel();
            save(hotelId, example());
            return find(hotelId);
        });
        testCase(3, "saveSettings again, other values and two seasons",
                "weekend 15, long stay 0 from 7 nights, [Easter 2027-03-26 to 2027-03-29 +30, Summer 2027-07-01 to 2027-08-31 +30]", () -> {
            Long hotelId = newHotel();
            save(hotelId, example());
            save(hotelId, settings("15", "0", season("Summer", "2027-07-01", "2027-08-31"), season("Easter", "2027-03-26", "2027-03-29")));
            return find(hotelId);
        });

        testCase(4, "saveSettings, 0% and 100%", "weekend 0, long stay 100 from 7 nights, []", () -> {
            Long hotelId = newHotel();
            save(hotelId, settings("0", "100"));
            return find(hotelId);
        });
        testCase(5, "saveSettings, -0.01% and 100.01%", "{weekendSurchargePercent=Enter a percentage from 0 to 100, "
                + "longStayDiscountPercent=Enter a percentage from 0 to 100}", () -> errorsOf(settings("-0.01", "100.01")));
        testCase(6, "saveSettings, a percentage with 3 decimals", "{weekendSurchargePercent=Use at most 2 decimals}", () ->
                errorsOf(settings("1.234", "0")));

        testCase(7, "saveSettings, a season from the day after another season, for one night",
                "weekend 20, long stay 10 from 7 nights, [Festival 2027-01-18 to 2027-01-24 +30, Extra 2027-01-25 to 2027-01-25 +30]", () -> {
            Long hotelId = newHotel();
            PricingSettingsDTO settings = example();
            settings.getPeakSeasons().add(season("Extra", "2027-01-25", "2027-01-25"));
            save(hotelId, settings);
            return find(hotelId);
        });
        testCase(8, "saveSettings, a season from the last night of another season",
                "{peakSeasons[1].startDate=These dates overlap with 2027-01-18 to 2027-01-24}", () -> {
            PricingSettingsDTO settings = example();
            settings.getPeakSeasons().add(season("Extra", "2027-01-24", "2027-01-26"));
            return errorsOf(settings);
        });
        testCase(9, "findSettings, after invalid values for a hotel with saved rules", EXAMPLE, () -> {
            Long hotelId = newHotel();
            save(hotelId, example());
            try {
                save(hotelId, settings("50", "0", season("A", "2027-07-01", "2027-07-10"), season("B", "2027-07-10", "2027-07-20")));
                return "saved";
            } catch (InvalidPricingException e) {
                flushAndClear();
                return find(hotelId);
            }
        });
        testCase(10, "saveSettings, season without a name and with the end before the start",
                "{peakSeasons[0].name=Enter a name, peakSeasons[0].endDate=The end date cannot be before the start date}", () ->
                errorsOf(settings("0", "0", season(" ", "2027-01-10", "2027-01-09"))));

        testCase(11, "saveSettings, hotel of another manager", "Hotel not found", () -> {
            pricingSettingsService.saveSettings(newHotel(), newManager().getId(), example());
            return "saved";
        });
        testCase(12, "deleteHotelById, hotel with pricing rules", "0 policies, 0 seasons", () -> {
            Long hotelId = newHotel();
            save(hotelId, example());
            hotelService.deleteHotelById(hotelId);
            flushAndClear();
            return count("PricingPolicy", hotelId) + " policies, " + count("PeakSeason", hotelId) + " seasons";
        });
        testCaseWithoutTransaction(13, SAVES + " first saves of the same season at the same moment", SAVES + " saved, 1 season",
                this::saveAtTheSameTime);
        System.out.println("Pricing settings test: finished, the test data is undone");
    }

    private Long newHotel() {
        manager = newManager();
        HotelDTO hotel = hotelService.saveHotel(registration(newName(), 1, 0, 0, 0), manager.getId());
        flushAndClear();
        return hotel.getId();
    }

    private void save(Long hotelId, PricingSettingsDTO settings) {
        pricingSettingsService.saveSettings(hotelId, manager.getId(), settings);
        flushAndClear();
    }

    private String errorsOf(PricingSettingsDTO settings) {
        try {
            save(newHotel(), settings);
            return "saved";
        } catch (InvalidPricingException e) {
            return e.getFieldErrors().toString();
        }
    }

    private String find(Long hotelId) {
        PricingSettingsDTO settings = pricingSettingsService.findSettings(hotelId);
        return "weekend " + number(settings.getWeekendSurchargePercent()) + ", long stay "
                + number(settings.getLongStayDiscountPercent()) + " from " + settings.getLongStayMinNights() + " nights, "
                + settings.getPeakSeasons().stream().map(season -> season.getName() + " " + season.getStartDate() + " to "
                        + season.getEndDate() + " +" + number(season.getIncreasePercent())).toList();
    }

    // The hotel must not have rules yet. Replacing saved rules makes the other saves wait even without the lock of the service.
    private Object saveAtTheSameTime() {
        return withSavedHotel(hotelService, registration(newName(), 1, 0, 0, 0), hotel -> {
            List<Callable<Boolean>> saves = new ArrayList<>();
            for (int i = 1; i <= SAVES; i++) {
                PricingSettingsDTO settings = settings("20", "10", season("Save " + i, "2027-02-01", "2027-02-10"));
                saves.add(() -> {
                    try {
                        pricingSettingsService.saveSettings(hotel.id(), hotel.managerId(), settings);
                        return true;
                    } catch (RuntimeException e) {
                        return false;
                    }
                });
            }
            int saved = runAtTheSameTime(saves);
            return saved + " saved, " + pricingSettingsService.findSettings(hotel.id()).getPeakSeasons().size() + " season";
        });
    }

    private Long count(String entity, Long hotelId) {
        return em.createQuery("SELECT COUNT(e) FROM " + entity + " e WHERE e.hotel.id = :hotelId", Long.class)
                .setParameter("hotelId", hotelId).getSingleResult();
    }

    private PricingSettingsDTO example() {
        return settings("20", "10", season("Festival", "2027-01-18", "2027-01-24"));
    }

    private PricingSettingsDTO settings(String weekend, String longStay, PeakSeasonDTO... seasons) {
        return PricingSettingsDTO.builder().weekendSurchargePercent(new BigDecimal(weekend))
                .longStayDiscountPercent(new BigDecimal(longStay)).peakSeasons(new ArrayList<>(List.of(seasons))).build();
    }

    private PeakSeasonDTO season(String name, String start, String end) {
        return new PeakSeasonDTO(name, LocalDate.parse(start), LocalDate.parse(end), new BigDecimal("30"));
    }

    private String number(BigDecimal number) {
        return number.stripTrailingZeros().toPlainString();
    }

}
