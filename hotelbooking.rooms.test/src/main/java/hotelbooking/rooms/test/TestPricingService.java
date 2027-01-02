package hotelbooking.rooms.test;

import hotelbooking.model.Customer;
import hotelbooking.model.HotelManager;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;
import hotelbooking.model.dto.NightPriceDTO;
import hotelbooking.model.dto.PeakSeasonDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.StayQuoteDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IPricingRule;
import hotelbooking.rooms.ifce.IPricingService;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import org.osgi.framework.ServiceRegistration;
import org.osgi.service.component.ComponentContext;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Test driver for the IPricingService service (UC-07). It knows only the interface. A single room costs 120, a double 250 and
 * a suite 400. The hotel has a weekend surcharge of 20%, a long-stay discount of 10% and two peak seasons of +30%.
 */
public class TestPricingService extends DatabaseTestDriver {

    private static final RoomSelectionDTO ONE_SINGLE = new RoomSelectionDTO(RoomType.SINGLE, 1);

    private IPricingService pricingService;
    private IPricingSettingsService pricingSettingsService;
    private IHotelService hotelService;
    private ComponentContext context;

    private HotelManager manager;

    public void setPricingService(IPricingService pricingService) {
        this.pricingService = pricingService;
    }

    public void setPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void activate(ComponentContext context) {
        if (pricingService != null) {
            System.out.println("SUCCESS - Got IPricingService service");
        } else {
            System.out.println("FAIL - could not get IPricingService service");
            return;
        }
        this.context = context;

        testCase(1, "quote, Fri 1 to Mon 4 January, hotel without rules", "[120.00, 120.00, 120.00] total 360.00", () ->
                quote(newHotel(), "2027-01-01", "2027-01-04", ONE_SINGLE));
        testCase(2, "quote, Thu 14 to Mon 18 January, weekend", "[120.00, 144.00, 144.00, 120.00] total 528.00", () ->
                quote(newHotelWithRules(), "2027-01-14", "2027-01-18", ONE_SINGLE));
        testCase(3, "quote, Fri 1 to Mon 4 January, peak season and weekend", "[187.20, 187.20, 156.00] total 530.40", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-04", ONE_SINGLE));
        testCase(4, "quote, the first and the last night of a season", "[144.00, 156.00] total 300.00 and [156.00, 120.00] total 276.00", () -> {
            Long hotelId = newHotelWithRules();
            return quote(hotelId, "2026-12-19", "2026-12-21", ONE_SINGLE) + " and " + quote(hotelId, "2027-01-03", "2027-01-05", ONE_SINGLE);
        });
        testCase(5, "quote, 6 nights, no long-stay discount", "[120.00, 120.00, 120.00, 120.00, 144.00, 144.00] total 768.00", () ->
                quote(newHotelWithRules(), "2027-01-11", "2027-01-17", ONE_SINGLE));
        testCase(6, "quote, 7 nights, long-stay discount on every night",
                "[108.00, 108.00, 108.00, 108.00, 129.60, 129.60, 108.00] total 799.20", () ->
                quote(newHotelWithRules(), "2027-01-11", "2027-01-18", ONE_SINGLE));
        testCase(7, "quote, suite, 7 nights, 3 peak, 2 peak weekend and 2 normal nights", "3247.20", () ->
                pricingService.quote(newHotelWithRules(), LocalDate.of(2027, 2, 17), LocalDate.of(2027, 2, 24),
                        List.of(new RoomSelectionDTO(RoomType.SUITE, 1))).getTotal());

        testCase(8, "quote, 2 singles in two selections, 1 double and 0 suites",
                "[374.40, 374.40, 312.00, 390.00, 390.00, 325.00] total 2165.80", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-04", new RoomSelectionDTO(RoomType.DOUBLE, 1), ONE_SINGLE,
                        new RoomSelectionDTO(RoomType.SUITE, 0), ONE_SINGLE));
        testCase(9, "quote, no rooms", "[] total 0.00", () -> quote(newHotelWithRules(), "2027-01-01", "2027-01-04"));
        testCase(10, "quote, -1 rooms", "The number of rooms cannot be negative", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-04", new RoomSelectionDTO(RoomType.SINGLE, -1)));
        testCase(11, "quote, no room type", "Room type is missing", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-04", new RoomSelectionDTO(null, 1)));
        testCase(12, "quote, room type without a price", "This hotel has no price for Deluxe rooms", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-04", new RoomSelectionDTO(RoomType.DELUXE, 1)));
        testCase(13, "quote, check-out on the check-in date", "Check-out date must be after check-in date", () ->
                quote(newHotelWithRules(), "2027-01-01", "2027-01-01", ONE_SINGLE));
        testCase(14, "quote, rules saved only for another hotel", "[120.00, 120.00, 120.00] total 360.00", () -> {
            Long hotelId = newHotel();
            newHotelWithRules();
            return quote(hotelId, "2027-01-01", "2027-01-04", ONE_SINGLE);
        });

        testCase(15, "findNightPrices, after the hotel removes its rules", "true, and a new quote has total 360.00", () -> {
            Long hotelId = newHotelWithRules();
            StayQuoteDTO quote = pricingService.quote(hotelId, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 4), List.of(ONE_SINGLE));
            Long bookingId = book(hotelId);
            pricingService.saveNightPrices(bookingId, quote);
            pricingSettingsService.saveSettings(hotelId, manager.getId(), new PricingSettingsDTO());
            flushAndClear();
            return pricingService.findNightPrices(bookingId).equals(quote.getLines()) + ", and a new quote has total "
                    + pricingService.quote(hotelId, quote.getCheckinDate(), quote.getCheckoutDate(), List.of(ONE_SINGLE)).getTotal();
        });
        testCase(16, "findNightPrices, booking without stored prices", "[]", () -> pricingService.findNightPrices(book(newHotel())));
        testCaseWithoutTransaction(17, "saveNightPrices, without a transaction", "refused", () -> {
            try {
                pricingService.saveNightPrices(-1L, new StayQuoteDTO(-1L, null, null, List.of(), BigDecimal.ZERO));
                return "saved";
            } catch (RuntimeException e) {
                return "refused";
            }
        });

        testCase(18, "quote before, while and after one more rule is running", "360.00, 390.00, 360.00", () -> {
            Long hotelId = newHotel();
            String before = total(hotelId);
            ServiceRegistration<IPricingRule> rule = this.context.getBundleContext()
                    .registerService(IPricingRule.class, new CityTaxRule(), null);
            String whileRunning;
            try {
                whileRunning = total(hotelId);
            } finally {
                rule.unregister();
            }
            return before + ", " + whileRunning + ", " + total(hotelId);
        });
        System.out.println("Pricing test: finished, the test data is undone");
    }

    private Long newHotel() {
        manager = newManager();
        HotelRegistrationDTO registration = registration(newName(), 1, 1, 0, 1);
        registration.getRoomDTOs().get(RoomType.SINGLE.ordinal()).setPricePerNight(120.0);
        registration.getRoomDTOs().get(RoomType.DOUBLE.ordinal()).setPricePerNight(250.0);
        registration.getRoomDTOs().get(RoomType.SUITE.ordinal()).setPricePerNight(400.0);
        HotelDTO hotel = hotelService.saveHotel(registration, manager.getId());
        flushAndClear();
        return hotel.getId();
    }

    private Long newHotelWithRules() {
        Long hotelId = newHotel();
        pricingSettingsService.saveSettings(hotelId, manager.getId(), PricingSettingsDTO.builder()
                .weekendSurchargePercent(new BigDecimal("20"))
                .longStayDiscountPercent(new BigDecimal("10"))
                .peakSeasons(List.of(
                        new PeakSeasonDTO("Christmas", LocalDate.of(2026, 12, 20), LocalDate.of(2027, 1, 3), new BigDecimal("30")),
                        new PeakSeasonDTO("Festival", LocalDate.of(2027, 2, 15), LocalDate.of(2027, 2, 21), new BigDecimal("30"))))
                .build());
        flushAndClear();
        return hotelId;
    }

    private String quote(Long hotelId, String checkin, String checkout, RoomSelectionDTO... selections) {
        StayQuoteDTO quote = pricingService.quote(hotelId, LocalDate.parse(checkin), LocalDate.parse(checkout), List.of(selections));
        return quote.getLines().stream().map(NightPriceDTO::getAmount).toList() + " total " + quote.getTotal();
    }

    private String total(Long hotelId) {
        return pricingService.quote(hotelId, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 4), List.of(ONE_SINGLE)).getTotal().toString();
    }

    private Long book(Long hotelId) {
        Customer customer = newCustomer();
        Long bookingId = book(em, hotelId, customer, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 4), BookingStatus.CONFIRMED,
                RoomType.SINGLE, 1).getId();
        flushAndClear();
        return bookingId;
    }

    /**
     * A rule that is not part of the system: 10 more for each night, after all other rules.
     */
    private static class CityTaxRule implements IPricingRule {

        @Override
        public int order() {
            return 100;
        }

        @Override
        public BigDecimal apply(BigDecimal price, LocalDate night, long stayNights, PricingSettingsDTO settings) {
            return price.add(BigDecimal.TEN);
        }

    }

}
