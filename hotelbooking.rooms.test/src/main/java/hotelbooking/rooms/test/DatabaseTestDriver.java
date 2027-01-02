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

    private static class UndoTestData extends RuntimeException {
    }

}
