package hotelbooking.rooms.test;

import hotelbooking.model.HotelManager;
import hotelbooking.model.OutOfOrderBlock;
import hotelbooking.model.Room;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.dto.HotelRegistrationDTO;
import hotelbooking.model.dto.NightPriceDTO;
import hotelbooking.model.dto.PricingSettingsDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.UpgradeSuggestionDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IPricingSettingsService;
import hotelbooking.rooms.ifce.IRoomUnitService;
import hotelbooking.rooms.ifce.IUpgradeService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Test driver for the IUpgradeService service (UC-09). It knows only the interface. Every hotel has 2 singles for 100, 2 doubles
 * for 160, 2 deluxe rooms for 240 and 1 suite for 400. The stay is from Sunday 10 to Wednesday 13 January 2027.
 */
public class TestUpgradeService extends DatabaseTestDriver {

    private static final double[] PRICES = {100, 160, 240, 400};

    private final LocalDate checkin = LocalDate.of(2027, 1, 10);
    private final LocalDate checkout = LocalDate.of(2027, 1, 13);

    private IUpgradeService upgradeService;
    private IAvailabilityService availabilityService;
    private IPricingSettingsService pricingSettingsService;
    private IHotelService hotelService;
    private IRoomUnitService roomUnitService;

    private HotelManager manager;

    public void setUpgradeService(IUpgradeService upgradeService) {
        this.upgradeService = upgradeService;
    }

    public void setAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public void setPricingSettingsService(IPricingSettingsService pricingSettingsService) {
        this.pricingSettingsService = pricingSettingsService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void activate() {
        if (upgradeService != null) {
            System.out.println("SUCCESS - Got IUpgradeService service");
        } else {
            System.out.println("FAIL - could not get IUpgradeService service");
            return;
        }

        testCase(1, "suggest, 2 singles, sold out, 2 doubles are free", "2 x DOUBLE, 600.00 to 960.00, difference 360.00", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            return suggest(hotelId, RoomType.SINGLE, 2);
        });
        testCase(2, "suggest, Thu 14 to Sun 17 January, weekend surcharge of 20%",
                "1 x DOUBLE, 340.00 to 544.00, difference 204.00, nights [160.00, 192.00, 192.00]", () -> {
            LocalDate thursday = LocalDate.of(2027, 1, 14);
            Long hotelId = newHotel();
            pricingSettingsService.saveSettings(hotelId, manager.getId(),
                    PricingSettingsDTO.builder().weekendSurchargePercent(new BigDecimal("20")).build());
            book(hotelId, RoomType.SINGLE, 2, thursday, thursday.plusDays(3));
            UpgradeSuggestionDTO suggestion = upgradeService.suggest(hotelId, RoomType.SINGLE, 1, thursday, thursday.plusDays(3)).orElseThrow();
            return text(suggestion) + ", nights " + suggestion.getUpgradeNightPrices().stream().map(NightPriceDTO::getAmount).toList();
        });
        testCase(3, "suggest, singles sold out on the 2nd night only", "1 x DOUBLE, 300.00 to 480.00, difference 180.00", () -> {
            Long hotelId = newHotel();
            book(hotelId, RoomType.SINGLE, 2, checkin.plusDays(1), checkin.plusDays(2));
            return suggest(hotelId, RoomType.SINGLE, 1);
        });

        testCase(4, "suggest, doubles sold out on the last night only", "1 x DELUXE, 300.00 to 720.00, difference 420.00", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            book(hotelId, RoomType.DOUBLE, 2, checkout.minusDays(1), checkout);
            return suggest(hotelId, RoomType.SINGLE, 1);
        });
        testCase(5, "suggest, 1 double left, for 1 single and for 2 singles", "1 x DOUBLE, 300.00 to 480.00, difference 180.00 and "
                + "2 x DELUXE, 600.00 to 1440.00, difference 840.00", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            book(hotelId, RoomType.DOUBLE, 1, checkin, checkout);
            return suggest(hotelId, RoomType.SINGLE, 1) + " and " + suggest(hotelId, RoomType.SINGLE, 2);
        });
        testCase(6, "suggest, 3 singles, no higher type has 3 rooms", "no upgrade", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            return suggest(hotelId, RoomType.SINGLE, 3);
        });
        testCase(7, "suggest, suite, the highest type", "no upgrade", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SUITE);
            return suggest(hotelId, RoomType.SUITE, 1);
        });
        testCase(8, "suggest, deluxe room, before and after the only suite is out of order for one night",
                "1 x SUITE, 720.00 to 1200.00, difference 480.00 and no upgrade", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.DELUXE);
            String before = suggest(hotelId, RoomType.DELUXE, 1);
            blockSuite(hotelId, checkin.plusDays(1), checkin.plusDays(2));
            return before + " and " + suggest(hotelId, RoomType.DELUXE, 1);
        });

        testCase(9, "suggest, doubles without a price", "1 x DELUXE, 300.00 to 720.00, difference 420.00", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            setPrice(hotelId, RoomType.DOUBLE, 0);
            return suggest(hotelId, RoomType.SINGLE, 1);
        });
        testCase(10, "suggest, doubles cheaper than singles", "1 x DOUBLE, 300.00 to 240.00, difference -60.00", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            setPrice(hotelId, RoomType.DOUBLE, 80);
            return suggest(hotelId, RoomType.SINGLE, 1);
        });

        testCase(11, "suggest, 2 singles when 1 is still free", "Single rooms are not sold out for these dates", () -> {
            Long hotelId = newHotel();
            book(hotelId, RoomType.SINGLE, 1, checkin, checkout);
            return suggest(hotelId, RoomType.SINGLE, 2);
        });
        testCase(12, "suggest, 0 rooms", "Select at least one room", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            return suggest(hotelId, RoomType.SINGLE, 0);
        });
        testCase(13, "suggest, check-out on the check-in date", "Check-out date must be after check-in date", () ->
                upgradeService.suggest(newHotel(), RoomType.SINGLE, 1, checkin, checkin));
        testCase(14, "suggest, hotel that does not exist", "This hotel has no Single rooms", () -> suggest(-1L, RoomType.SINGLE, 1));

        testCase(15, "availableForStay, after a suggestion of 2 doubles", "2, because nothing is reserved", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            suggest(hotelId, RoomType.SINGLE, 2);
            return availabilityService.availableForStay(hotelId, RoomType.DOUBLE, checkin, checkout) + ", because nothing is reserved";
        });
        testCase(16, "requireAvailable, for an upgrade that sells out after the suggestion",
                "Double rooms are sold out for these dates. Please choose another room type or other dates.", () -> {
            Long hotelId = newHotel();
            sellOut(hotelId, RoomType.SINGLE);
            RoomType upgradeType = upgradeService.suggest(hotelId, RoomType.SINGLE, 1, checkin, checkout).orElseThrow().getUpgradeType();
            sellOut(hotelId, RoomType.DOUBLE);
            availabilityService.requireAvailable(hotelId, checkin, checkout, List.of(new RoomSelectionDTO(upgradeType, 1)));
            return "available";
        });
        System.out.println("Upgrade test: finished, the test data is undone");
    }

    private Long newHotel() {
        manager = newManager();
        HotelRegistrationDTO registration = registration(newName(), 2, 2, 2, 1);
        for (int i = 0; i < PRICES.length; i++) {
            registration.getRoomDTOs().get(i).setPricePerNight(PRICES[i]);
        }
        Long hotelId = hotelService.saveHotel(registration, manager.getId()).getId();
        flushAndClear();
        return hotelId;
    }

    // Books all rooms of the type for the whole stay
    private void sellOut(Long hotelId, RoomType roomType) {
        book(hotelId, roomType, availabilityService.availableForStay(hotelId, roomType, checkin, checkout), checkin, checkout);
    }

    private void book(Long hotelId, RoomType roomType, int rooms, LocalDate from, LocalDate to) {
        book(em, hotelId, newCustomer(), from, to, BookingStatus.CONFIRMED, roomType, rooms);
    }

    // Not through the service, because the dates of this test will be in the past
    private void blockSuite(Long hotelId, LocalDate startDate, LocalDate endDate) {
        Long unitId = roomUnitService.findUnits(hotelId).stream()
                .filter(unit -> unit.getRoomType() == RoomType.SUITE).findFirst().orElseThrow().getId();
        em.persist(OutOfOrderBlock.builder().roomUnit(em.getReference(RoomUnit.class, unitId))
                .startDate(startDate).endDate(endDate).reason("Test").build());
    }

    private void setPrice(Long hotelId, RoomType roomType, double price) {
        em.createQuery("SELECT r FROM Room r WHERE r.hotel.id = :hotelId AND r.roomType = :roomType", Room.class)
                .setParameter("hotelId", hotelId).setParameter("roomType", roomType).getSingleResult().setPricePerNight(price);
    }

    private String suggest(Long hotelId, RoomType roomType, int quantity) {
        return upgradeService.suggest(hotelId, roomType, quantity, checkin, checkout).map(this::text).orElse("no upgrade");
    }

    private String text(UpgradeSuggestionDTO suggestion) {
        return suggestion.getQuantity() + " x " + suggestion.getUpgradeType() + ", " + suggestion.getRequestedPrice() + " to "
                + suggestion.getUpgradePrice() + ", difference " + suggestion.getPriceDifference();
    }

}
