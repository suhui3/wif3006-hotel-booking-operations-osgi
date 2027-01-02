package hotelbooking.bookingdata.impl;

import hotelbooking.bookingdata.ifce.IBookingQueryService;
import hotelbooking.model.dto.BookingSummaryDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import org.apache.aries.jpa.template.JpaTemplate;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Provides the IBookingQueryService service, see META-INF/component.xml. It only reads. Module 3 writes the bookings.
 */
public class BookingQueryServiceImpl implements IBookingQueryService {

    private static final List<BookingStatus> STATUSES_HOLDING_ROOMS = Arrays.stream(BookingStatus.values())
            .filter(BookingStatus::holdsRooms)
            .toList();

    private final BookedNightsCounter bookedNightsCounter = new BookedNightsCounter();

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    public Map<LocalDate, Integer> bookedRoomsPerNight(Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return bookedNightsCounter.count(bookingsHoldingRooms(hotelId, roomType, from, to), from, to);
    }

    @Override
    public List<BookingSummaryDTO> bookingsHoldingRooms(Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return jpaTemplate.txExpr(em -> em.createQuery("SELECT new hotelbooking.model.dto.BookingSummaryDTO(" +
                        "b.id, b.confirmationNumber, CONCAT(u.name, ' ', u.lastName), b.checkinDate, b.checkoutDate, b.status, br.count) " +
                        "FROM BookedRoom br " +
                        "JOIN br.booking b " +
                        "JOIN b.customer.user u " +
                        "WHERE b.hotel.id = :hotelId " +
                        "AND br.roomType = :roomType " +
                        "AND b.status IN :statuses " +
                        "AND b.checkinDate < :to AND b.checkoutDate > :from " +
                        "ORDER BY b.checkinDate, b.id", BookingSummaryDTO.class)
                .setParameter("hotelId", hotelId)
                .setParameter("roomType", roomType)
                .setParameter("statuses", STATUSES_HOLDING_ROOMS)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList());
    }

    // Module 4 writes the room assignments at check-in, and they stay after check-out, so the status decides
    @Override
    public boolean isRoomOccupied(Long roomUnitId) {
        return exists("FROM RoomAssignment a WHERE a.roomUnit.id = :roomUnitId AND a.booking.status = :status",
                Map.of("roomUnitId", roomUnitId, "status", BookingStatus.CHECKED_IN));
    }

    @Override
    public boolean isBookingInStatus(Long bookingId, Long customerId, BookingStatus status) {
        return exists("FROM Booking b WHERE b.id = :bookingId AND b.customer.id = :customerId AND b.status = :status",
                Map.of("bookingId", bookingId, "customerId", customerId, "status", status));
    }

    @Override
    public boolean hasBookings(Long hotelId) {
        return exists("FROM Booking b WHERE b.hotel.id = :hotelId", Map.of("hotelId", hotelId));
    }

    private boolean exists(String condition, Map<String, Object> parameters) {
        return jpaTemplate.txExpr(em -> {
            var query = em.createQuery("SELECT COUNT(*) " + condition, Long.class);
            parameters.forEach(query::setParameter);
            return query.getSingleResult() > 0;
        });
    }

}
