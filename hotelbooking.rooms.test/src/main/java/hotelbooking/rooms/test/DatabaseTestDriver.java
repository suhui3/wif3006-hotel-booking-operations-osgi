package hotelbooking.rooms.test;

import hotelbooking.model.BookedRoom;
import hotelbooking.model.Booking;
import hotelbooking.model.Customer;
import hotelbooking.model.Hotel;
import hotelbooking.model.HotelManager;
import hotelbooking.model.Role;
import hotelbooking.model.User;
import hotelbooking.model.dto.AddressDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.exception.RoomsUnavailableException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Supplier;

/**
 * For test drivers that need hotels and bookings. Each test case creates its own in one transaction, which is undone at the
 * end of the case.
 */
abstract class DatabaseTestDriver {

    protected JpaTemplate jpaTemplate;
    protected EntityManager em;

    public void setJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    /**
     * Passes if the operation returns the expected text, or throws an exception with this message.
     */
    protected void testCase(int number, String call, String expected, Supplier<Object> operation) {
        testCaseWithoutTransaction(number, call, expected, () -> {
            List<Object> result = new ArrayList<>();
            try {
                jpaTemplate.tx(em -> {
                    this.em = em;
                    result.add(operation.get());
                    throw new UndoTestData();
                });
            } catch (UndoTestData e) {
                // The result is known, and the test data is gone
            }
            return result.get(0);
        });
    }

    protected void testCaseWithoutTransaction(int number, String call, String expected, Supplier<Object> operation) {
        String actual;
        try {
            actual = String.valueOf(operation.get());
        } catch (RuntimeException e) {
            actual = e.getMessage();
        }
        System.out.println("Test case " + number + ": " + call + ": expected " + expected + ", returned " + actual
                + ": " + (expected.equals(actual) ? "PASS" : "FAIL"));
    }

    /**
     * For a case with several transactions, which see only the saved data of each other. It saves a hotel, a manager and a
     * customer, and deletes them and the bookings of the hotel at the end.
     */
    protected Object withSavedHotel(IHotelService hotelService, HotelRegistrationDTO registration, SavedHotelCase operation) {
        List<Role> rolesBefore = jpaTemplate.txExpr(em -> em.createQuery("SELECT r FROM Role r", Role.class).getResultList());
        SavedHotel hotel = jpaTemplate.txExpr(em -> {
            this.em = em;
            HotelManager manager = newManager();
            return new SavedHotel(hotelService.saveHotel(registration, manager.getId()).getId(), manager.getId(), newCustomer().getId());
        });
        try {
            return operation.run(hotel);
        } catch (Exception e) {
            return "error: " + e;
        } finally {
            jpaTemplate.tx(em -> {
                em.createQuery("SELECT b FROM Booking b WHERE b.hotel.id = :hotelId", Booking.class)
                        .setParameter("hotelId", hotel.id()).getResultList().forEach(em::remove);
                em.flush();
                hotelService.deleteHotelById(hotel.id());
                em.remove(em.find(Customer.class, hotel.customerId()));
                em.remove(em.find(HotelManager.class, hotel.managerId()));
                em.flush();
                if (rolesBefore.isEmpty()) {
                    // The demo data is created only in a database without roles
                    em.createQuery("DELETE FROM Role").executeUpdate();
                }
            });
        }
    }

    /**
     * Runs all operations at the same moment, each in an own thread.
     *
     * @return how many of them returned true
     */
    protected int runAtTheSameTime(List<Callable<Boolean>> operations) throws Exception {
        ExecutorService threads = Executors.newFixedThreadPool(operations.size());
        try {
            int succeeded = 0;
            for (Future<Boolean> result : threads.invokeAll(operations)) {
                succeeded += result.get() ? 1 : 0;
            }
            return succeeded;
        } finally {
            threads.shutdownNow();
        }
    }

    protected HotelManager newManager() {
        HotelManager manager = HotelManager.builder().user(newUser(RoleType.HOTEL_MANAGER)).build();
        em.persist(manager);
        return manager;
    }

    protected Customer newCustomer() {
        Customer customer = Customer.builder().user(newUser(RoleType.CUSTOMER)).build();
        em.persist(customer);
        return customer;
    }

    /**
     * @param roomCounts the number of rooms in the order Single, Double, Deluxe, Suite. A room costs 100.
     */
    protected HotelRegistrationDTO registration(String name, int... roomCounts) {
        List<RoomDTO> rooms = new ArrayList<>();
        for (RoomType roomType : RoomType.values()) {
            int count = roomCounts[roomType.ordinal()];
            rooms.add(new RoomDTO(null, null, roomType, count, count > 0 ? 100.0 : 0.0));
        }
        return HotelRegistrationDTO.builder().name(name).roomDTOs(rooms)
                .addressDTO(AddressDTO.builder().addressLine("Main Street 1").city("Munich").country("Germany").build()).build();
    }

    protected String newName() {
        return "Test " + UUID.randomUUID();
    }

    protected Booking book(EntityManager em, Long hotelId, Customer customer, LocalDate checkin, LocalDate checkout,
                           BookingStatus status, RoomType roomType, int rooms) {
        Booking booking = Booking.builder().hotel(em.getReference(Hotel.class, hotelId)).customer(customer)
                .checkinDate(checkin).checkoutDate(checkout).status(status).build();
        booking.getBookedRooms().add(BookedRoom.builder().booking(booking).roomType(roomType).count(rooms).build());
        em.persist(booking);
        return booking;
    }

    /**
     * Books one suite of a saved hotel in an own transaction, for a case in which others want it at the same moment. The same
     * order as for a real booking: the check with its lock comes first.
     *
     * @return false if no suite is free
     */
    protected boolean bookOneSuite(IAvailabilityService availabilityService, SavedHotel hotel, LocalDate checkin, LocalDate checkout) {
        try {
            jpaTemplate.tx(em -> {
                availabilityService.requireAvailable(hotel.id(), checkin, checkout, List.of(new RoomSelectionDTO(RoomType.SUITE, 1)));
                book(em, hotel.id(), em.getReference(Customer.class, hotel.customerId()), checkin, checkout, BookingStatus.CONFIRMED,
                        RoomType.SUITE, 1);
            });
            return true;
        } catch (RoomsUnavailableException e) {
            return false;
        }
    }

    /**
     * Saves all changes and forgets the objects, so that the next query reads from the database.
     */
    protected void flushAndClear() {
        em.flush();
        em.clear();
    }

    private User newUser(RoleType roleType) {
        Role role = em.createQuery("SELECT r FROM Role r WHERE r.roleType = :roleType", Role.class)
                .setParameter("roleType", roleType).getResultList().stream().findFirst().orElseGet(() -> new Role(roleType));
        em.persist(role);
        return User.builder().username("test-" + UUID.randomUUID()).password("-").name("Test").lastName("User").role(role).build();
    }

    protected record SavedHotel(Long id, Long managerId, Long customerId) {
    }

    protected interface SavedHotelCase {

        Object run(SavedHotel hotel) throws Exception;

    }

    private static class UndoTestData extends RuntimeException {
    }

}
