package hotelbooking.bookingdata.test;

import hotelbooking.bookingdata.ifce.IBookingQueryService;
import hotelbooking.model.BookedRoom;
import hotelbooking.model.Booking;
import hotelbooking.model.Customer;
import hotelbooking.model.Hotel;
import hotelbooking.model.HotelManager;
import hotelbooking.model.Role;
import hotelbooking.model.RoomAssignment;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.User;
import hotelbooking.model.dto.BookingSummaryDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Test driver for the IBookingQueryService service. It knows only the interface.
 * It creates its own hotels and bookings, and undoes them at the end.
 */
public class TestBookingQueryService {

    // A range of three nights
    private final LocalDate from = LocalDate.now().plusDays(30);
    private final LocalDate to = from.plusDays(3);

    private IBookingQueryService bookingQueryService;
    private JpaTemplate jpaTemplate;

    private EntityManager em;
    private Customer customer;
    private HotelManager manager;

    public void setBookingQueryService(IBookingQueryService bookingQueryService) {
        this.bookingQueryService = bookingQueryService;
    }

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void activate() {
        if (bookingQueryService != null) {
            System.out.println("SUCCESS - Got IBookingQueryService service");
        } else {
            System.out.println("FAIL - could not get IBookingQueryService service");
            return;
        }

        try {
            jpaTemplate.tx(em -> {
                this.em = em;
                runTestCases();
                throw new UndoTestData();
            });
        } catch (UndoTestData e) {
            System.out.println("Booking Data test: finished, the test data is undone");
        }
    }

    private void runTestCases() {
        customer = Customer.builder().user(newUser(RoleType.CUSTOMER)).build();
        manager = HotelManager.builder().user(newUser(RoleType.HOTEL_MANAGER)).build();
        em.persist(customer);
        em.persist(manager);

        testCase(1, "bookedRoomsPerNight, check-out on the 2nd night", "[2, 0, 0]", () -> {
            Hotel hotel = newHotel();
            book(hotel, from, from.plusDays(1), BookingStatus.CONFIRMED, RoomType.DELUXE, 2);
            return bookedDeluxe(hotel);
        });
        // CONFIRMED 1 + CHECKED_IN 10 + CHECKED_OUT 100, without CANCELLED 1000 and NO_SHOW 10000
        testCase(2, "bookedRoomsPerNight, one booking in each status", "[111, 111, 111]", () -> {
            Hotel hotel = newHotel();
            int rooms = 1;
            for (BookingStatus status : BookingStatus.values()) {
                book(hotel, from, to, status, RoomType.DELUXE, rooms);
                rooms *= 10;
            }
            return bookedDeluxe(hotel);
        });
        testCase(3, "bookedRoomsPerNight, bookings that overlap partly", "[1, 0, 3]", () -> {
            Hotel hotel = newHotel();
            book(hotel, from.minusDays(2), from.plusDays(1), BookingStatus.CONFIRMED, RoomType.DELUXE, 1);
            book(hotel, to.minusDays(1), to.plusDays(4), BookingStatus.CONFIRMED, RoomType.DELUXE, 3);
            return bookedDeluxe(hotel);
        });
        testCase(4, "bookedRoomsPerNight, other room type and other hotel", "[0, 0, 0]", () -> {
            Hotel hotel = newHotel();
            book(hotel, from, to, BookingStatus.CONFIRMED, RoomType.SINGLE, 5);
            book(newHotel(), from, to, BookingStatus.CONFIRMED, RoomType.DELUXE, 5);
            return bookedDeluxe(hotel);
        });
        testCase(5, "bookedRoomsPerNight, range ends before it starts", "rejected", () ->
                bookingQueryService.bookedRoomsPerNight(newHotel().getId(), RoomType.DELUXE, to, from));
        testCase(6, "bookingsHoldingRooms, bookings that end or start at the range", "[]", () -> {
            Hotel hotel = newHotel();
            book(hotel, from.minusDays(2), from, BookingStatus.CONFIRMED, RoomType.DELUXE, 1);
            book(hotel, to, to.plusDays(2), BookingStatus.CONFIRMED, RoomType.DELUXE, 1);
            return bookingQueryService.bookingsHoldingRooms(hotel.getId(), RoomType.DELUXE, from, to);
        });
        testCase(7, "bookingsHoldingRooms, earliest first and with all details", "true", () -> {
            Hotel hotel = newHotel();
            Booking later = book(hotel, from.plusDays(1), to, BookingStatus.CONFIRMED, RoomType.DELUXE, 2);
            Booking earlier = book(hotel, from, to, BookingStatus.CHECKED_IN, RoomType.DELUXE, 1);
            return List.of(summary(earlier, 1), summary(later, 2))
                    .equals(bookingQueryService.bookingsHoldingRooms(hotel.getId(), RoomType.DELUXE, from, to));
        });
        testCase(8, "isRoomOccupied, for each booking status", "[CHECKED_IN]", () -> {
            Hotel hotel = newHotel();
            Booking booking = book(hotel, from, to, BookingStatus.CONFIRMED, RoomType.DELUXE, 1);
            RoomUnit room = RoomUnit.builder().hotel(hotel).roomType(RoomType.DELUXE).roomNumber("901").build();
            em.persist(room);
            em.persist(RoomAssignment.builder().booking(booking).roomUnit(room).build());

            List<BookingStatus> occupied = new ArrayList<>();
            for (BookingStatus status : BookingStatus.values()) {
                booking.setStatus(status);
                if (bookingQueryService.isRoomOccupied(room.getId())) {
                    occupied.add(status);
                }
            }
            return occupied;
        });
        testCase(9, "isBookingInStatus, right status, wrong status, other customer", "[true, false, false]", () -> {
            Long bookingId = book(newHotel(), from, to, BookingStatus.CHECKED_OUT, RoomType.DELUXE, 1).getId();
            return List.of(bookingQueryService.isBookingInStatus(bookingId, customer.getId(), BookingStatus.CHECKED_OUT),
                    bookingQueryService.isBookingInStatus(bookingId, customer.getId(), BookingStatus.CONFIRMED),
                    bookingQueryService.isBookingInStatus(bookingId, customer.getId() + 1, BookingStatus.CHECKED_OUT));
        });
        testCase(10, "hasBookings, hotel without bookings and with a cancelled one", "[false, true]", () -> {
            Hotel hotel = newHotel();
            book(hotel, from, to, BookingStatus.CANCELLED, RoomType.DELUXE, 1);
            return List.of(bookingQueryService.hasBookings(newHotel().getId()), bookingQueryService.hasBookings(hotel.getId()));
        });
    }

    // Booked deluxe rooms on each night of the range
    private List<Integer> bookedDeluxe(Hotel hotel) {
        return List.copyOf(bookingQueryService.bookedRoomsPerNight(hotel.getId(), RoomType.DELUXE, from, to).values());
    }

    private User newUser(RoleType roleType) {
        Role role = em.createQuery("SELECT r FROM Role r WHERE r.roleType = :roleType", Role.class)
                .setParameter("roleType", roleType).getResultStream().findFirst().orElseGet(() -> new Role(roleType));
        em.persist(role);
        return User.builder().username("test-" + UUID.randomUUID()).password("-").name("Test").lastName("Guest").role(role).build();
    }

    private Hotel newHotel() {
        Hotel hotel = Hotel.builder().name("Test " + UUID.randomUUID()).hotelManager(manager).build();
        em.persist(hotel);
        return hotel;
    }

    private Booking book(Hotel hotel, LocalDate checkin, LocalDate checkout, BookingStatus status, RoomType roomType, int rooms) {
        Booking booking = Booking.builder().hotel(hotel).customer(customer)
                .checkinDate(checkin).checkoutDate(checkout).status(status).build();
        booking.getBookedRooms().add(BookedRoom.builder().booking(booking).roomType(roomType).count(rooms).build());
        em.persist(booking);
        return booking;
    }

    private BookingSummaryDTO summary(Booking booking, int rooms) {
        return new BookingSummaryDTO(booking.getId(), booking.getConfirmationNumber(), "Test Guest",
                booking.getCheckinDate(), booking.getCheckoutDate(), booking.getStatus(), rooms);
    }

    private void testCase(int number, String call, String expected, Supplier<Object> operation) {
        String actual;
        try {
            actual = String.valueOf(operation.get());
        } catch (IllegalArgumentException e) {
            actual = "rejected";
        }
        System.out.println("Test case " + number + ": " + call + ": expected " + expected + ", returned " + actual
                + ": " + (actual.equals(expected) ? "PASS" : "FAIL"));
    }

    private static class UndoTestData extends RuntimeException {
    }

}
