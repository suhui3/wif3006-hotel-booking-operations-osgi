package hotelbooking.rooms.test;

import hotelbooking.model.Booking;
import hotelbooking.model.Customer;
import hotelbooking.model.HotelManager;
import hotelbooking.model.OutOfOrderBlock;
import hotelbooking.model.Role;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.dto.MonthlyAvailabilityDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.exception.RoomsUnavailableException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IRoomUnitService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Test driver for the IAvailabilityService service (UC-06). It knows only the interface. Except in the last case, every hotel
 * has 10 deluxe rooms and nothing else.
 */
public class TestAvailabilityService extends DatabaseTestDriver {

    private static final String SOLD_OUT =
            "Deluxe rooms are sold out for these dates. Please choose another room type or other dates.";
    private static final int CUSTOMERS = 8;

    private final LocalDate checkin = LocalDate.now().plusDays(30);
    private final LocalDate checkout = checkin.plusDays(3);

    private IAvailabilityService availabilityService;
    private IHotelService hotelService;
    private IRoomUnitService roomUnitService;

    private HotelManager manager;

    public void setAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void activate() {
        if (availabilityService != null) {
            System.out.println("SUCCESS - Got IAvailabilityService service");
        } else {
            System.out.println("FAIL - could not get IAvailabilityService service");
            return;
        }

        testCase(1, "availableForStay, 10 rooms, 3 booked, 1 out of order", "6", () -> {
            Long hotelId = newHotel();
            book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 3);
            block(hotelId, checkin, checkout);
            return freeForStay(hotelId, checkin, checkout);
        });
        testCase(2, "availableForStay, 2 rooms booked on all nights, 8 more on the 2nd night", "0", () -> {
            Long hotelId = newHotel();
            book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 2);
            book(hotelId, checkin.plusDays(1), checkin.plusDays(2), BookingStatus.CONFIRMED, 8);
            return freeForStay(hotelId, checkin, checkout);
        });
        testCase(3, "freeRoomsPerNight, for the bookings of case 2", "[8, 0, 8]", () -> {
            Long hotelId = newHotel();
            book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 2);
            book(hotelId, checkin.plusDays(1), checkin.plusDays(2), BookingStatus.CONFIRMED, 8);
            return List.copyOf(availabilityService.freeRoomsPerNight(hotelId, RoomType.DELUXE, checkin, checkout).values());
        });
        testCase(4, "availableForStay, before the check-in and from the check-out of another guest", "10 and 10", () -> {
            Long hotelId = newHotel();
            book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 10);
            return freeForStay(hotelId, checkin.minusDays(2), checkin) + " and " + freeForStay(hotelId, checkout, checkout.plusDays(2));
        });
        testCase(5, "availableForStay, from the day a blocked room is back in service", "9 and 10", () -> {
            Long hotelId = newHotel();
            block(hotelId, checkin, checkin.plusDays(1));
            return freeForStay(hotelId, checkin, checkout) + " and " + freeForStay(hotelId, checkin.plusDays(1), checkout);
        });
        testCase(6, "availableForStay, 10 rooms booked and then cancelled", "0 and 10", () -> {
            Long hotelId = newHotel();
            Booking booking = book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 10);
            int before = freeForStay(hotelId, checkin, checkout);
            booking.setStatus(BookingStatus.CANCELLED);
            return before + " and " + freeForStay(hotelId, checkin, checkout);
        });
        testCase(7, "availableForStay, after one room is added", "11", () -> {
            Long hotelId = newHotel();
            roomUnitService.addUnits(hotelId, manager.getId(), RoomType.DELUXE, List.of("311"));
            return freeForStay(hotelId, checkin, checkout);
        });
        testCase(8, "availableForStay, check-out on the check-in date", "Check-out date must be after check-in date", () ->
                freeForStay(newHotel(), checkin, checkin));

        testCase(9, "monthlyAvailability, February 2028, bookings over both ends", "29 nights, [DELUXE], [6, 10] to [10, 0]", () -> {
            Long hotelId = newHotel();
            book(hotelId, LocalDate.of(2028, 1, 30), LocalDate.of(2028, 2, 2), BookingStatus.CONFIRMED, 4);
            book(hotelId, LocalDate.of(2028, 2, 29), LocalDate.of(2028, 3, 3), BookingStatus.CONFIRMED, 10);
            MonthlyAvailabilityDTO month = availabilityService.monthlyAvailability(hotelId, manager.getId(), YearMonth.of(2028, 2));
            List<Integer> free = month.getRows().get(0).getFreeRooms();
            return month.getNights().size() + " nights, " + month.getRows().stream().map(MonthlyAvailabilityDTO.Row::getRoomType).toList()
                    + ", " + free.subList(0, 2) + " to " + free.subList(27, 29);
        });
        testCase(10, "monthlyAvailability, hotel of another manager", "Hotel not found", () ->
                availabilityService.monthlyAvailability(newHotel(), newManager().getId(), YearMonth.now()));

        testCase(11, "requireAvailable, the last 10 rooms", "available", () -> requireDeluxe(newHotel(), 10));
        testCase(12, "requireAvailable, 1 room of a sold out type", SOLD_OUT, () -> {
            Long hotelId = newHotel();
            book(hotelId, checkin, checkout, BookingStatus.CONFIRMED, 10);
            return requireDeluxe(hotelId, 1);
        });
        testCase(13, "requireAvailable, 6 rooms and 6 more of the same type",
                "Only 10 Deluxe room(s) left for these dates. Please choose again.", () -> requireDeluxe(newHotel(), 6, 6));
        testCase(14, "requireAvailable, a sum that is too large for an int",
                "Only 10 Deluxe room(s) left for these dates. Please choose again.",
                () -> requireDeluxe(newHotel(), Integer.MAX_VALUE, Integer.MAX_VALUE));
        testCaseWithoutTransaction(15, "requireAvailable, without a transaction", "refused", () -> {
            try {
                return requireDeluxe(-1L, 1);
            } catch (RuntimeException e) {
                return "Hotel not found".equals(e.getMessage()) ? "searched for the hotel" : "refused";
            }
        });
        testCaseWithoutTransaction(16, CUSTOMERS + " customers book one of the last 3 suites at the same moment",
                "3 booked, 5 rejected, 0 left", this::bookLastSuites);
        System.out.println("Availability test: finished, the test data is undone");
    }

    private Long newHotel() {
        manager = newManager();
        Long hotelId = hotelService.saveHotel(registration(newName(), 0, 0, 10, 0), manager.getId()).getId();
        flushAndClear();
        return hotelId;
    }

    private Booking book(Long hotelId, LocalDate from, LocalDate to, BookingStatus status, int rooms) {
        return book(em, hotelId, newCustomer(), from, to, status, RoomType.DELUXE, rooms);
    }

    // Puts the first room of the hotel out of order
    private void block(Long hotelId, LocalDate startDate, LocalDate endDate) {
        Long unitId = roomUnitService.findUnits(hotelId).get(0).getId();
        em.persist(OutOfOrderBlock.builder().roomUnit(em.getReference(RoomUnit.class, unitId))
                .startDate(startDate).endDate(endDate).reason("Test").build());
    }

    private int freeForStay(Long hotelId, LocalDate from, LocalDate to) {
        return availabilityService.availableForStay(hotelId, RoomType.DELUXE, from, to);
    }

    private String requireDeluxe(Long hotelId, int... counts) {
        List<RoomSelectionDTO> selections = new ArrayList<>();
        for (int count : counts) {
            selections.add(new RoomSelectionDTO(RoomType.DELUXE, count));
        }
        availabilityService.requireAvailable(hotelId, checkin, checkout, selections);
        return "available";
    }

    /**
     * Each customer has an own thread and transaction. Transactions see only saved data of each other, so this case saves its
     * hotel and bookings, and deletes them at the end.
     */
    private String bookLastSuites() {
        List<Long> ids = new ArrayList<>();
        List<Role> rolesBefore = jpaTemplate.txExpr(em -> em.createQuery("SELECT r FROM Role r", Role.class).getResultList());
        jpaTemplate.tx(em -> {
            this.em = em;
            manager = newManager();
            Customer customer = newCustomer();
            Long hotelId = hotelService.saveHotel(registration(newName(), 0, 0, 0, 3), manager.getId()).getId();
            ids.addAll(List.of(hotelId, customer.getId()));
        });
        Long hotelId = ids.get(0);
        ExecutorService customers = Executors.newFixedThreadPool(CUSTOMERS);
        try {
            List<Callable<Boolean>> attempts = new ArrayList<>();
            for (int i = 0; i < CUSTOMERS; i++) {
                attempts.add(() -> bookOneSuite(hotelId, ids.get(1)));
            }
            int booked = 0;
            for (Future<Boolean> attempt : customers.invokeAll(attempts)) {
                booked += attempt.get() ? 1 : 0;
            }
            return booked + " booked, " + (CUSTOMERS - booked) + " rejected, "
                    + availabilityService.availableForStay(hotelId, RoomType.SUITE, checkin, checkout) + " left";
        } catch (Exception e) {
            return "error: " + e;
        } finally {
            customers.shutdownNow();
            jpaTemplate.tx(em -> {
                em.createQuery("SELECT b FROM Booking b WHERE b.hotel.id = :hotelId", Booking.class)
                        .setParameter("hotelId", hotelId).getResultList().forEach(em::remove);
                em.flush();
                hotelService.deleteHotelById(hotelId);
                em.remove(em.find(Customer.class, ids.get(1)));
                em.remove(em.find(HotelManager.class, manager.getId()));
                em.flush();
                if (rolesBefore.isEmpty()) {
                    // The demo data is created only in a database without roles
                    em.createQuery("DELETE FROM Role").executeUpdate();
                }
            });
        }
    }

    // The same order as for a real booking: the check with its lock comes first
    private boolean bookOneSuite(Long hotelId, Long customerId) {
        try {
            jpaTemplate.tx(em -> {
                availabilityService.requireAvailable(hotelId, checkin, checkout, List.of(new RoomSelectionDTO(RoomType.SUITE, 1)));
                book(em, hotelId, em.getReference(Customer.class, customerId), checkin, checkout, BookingStatus.CONFIRMED,
                        RoomType.SUITE, 1);
            });
            return true;
        } catch (RoomsUnavailableException e) {
            return false;
        }
    }

}
