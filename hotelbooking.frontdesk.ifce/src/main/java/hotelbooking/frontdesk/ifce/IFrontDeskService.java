package hotelbooking.frontdesk.ifce;

import hotelbooking.model.dto.CheckOutResultDTO;
import hotelbooking.model.dto.FrontDeskDTO;
import hotelbooking.model.dto.StaffBookingDTO;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Arrivals and departures, check-in and check-out (UC-16 to UC-18). The hotel ID must be the hotel of the logged-in
 * staff member, from IStaffService.findHotelIdByUserId. A booking of another hotel is treated as not found.
 */
public interface IFrontDeskService {

    /**
     * Arrivals are confirmed bookings with this check-in date, and for today also the late ones whose stay has not
     * ended. Departures are checked-in bookings with this check-out date, and for today also the overdue ones.
     */
    FrontDeskDTO arrivalsAndDepartures(Long hotelId, LocalDate date);

    /**
     * @throws hotelbooking.model.exception.NotFoundException if the booking is not at this hotel
     */
    StaffBookingDTO findBooking(Long hotelId, Long bookingId);

    /**
     * The assigned room numbers per booking ID. Bookings without a room are left out. Module 5 uses it to show staff
     * where a service request comes from (UC-24).
     */
    Map<Long, List<String>> findRoomNumbers(Collection<Long> bookingIds);

    /**
     * Assigns the rooms and changes the status to CHECKED_IN, or saves nothing at all. It locks the hotel, so that
     * two staff members cannot give away the same room. Do not run a query before it in the same transaction.
     *
     * @param staffUserId the id of the user account, not of the staff record
     * @param unitIds     one ready room for every booked room
     * @return the assigned room numbers
     * @throws hotelbooking.model.exception.NotFoundException if the booking is not at this hotel
     * @throws IllegalStateException if the booking cannot be checked in today
     * @throws IllegalArgumentException if the chosen rooms are not allowed or no longer available
     * @throws hotelbooking.model.exception.ConcurrentChangeException if someone else changed the booking meanwhile
     */
    List<String> checkIn(Long hotelId, Long bookingId, Long staffUserId, List<Long> unitIds);

    /**
     * Changes the status to CHECKED_OUT and the rooms to Dirty, or saves nothing at all. The loyalty points are
     * awarded after that is saved, so a problem with the points does not undo the check-out. Do not call it inside
     * a transaction.
     *
     * @param staffUserId the id of the user account, not of the staff record
     * @throws hotelbooking.model.exception.NotFoundException if the booking is not at this hotel
     * @throws IllegalStateException if the guest is not checked in, or has no room
     * @throws hotelbooking.model.exception.BillGenerationException if the bill cannot be generated
     * @throws hotelbooking.model.exception.ConcurrentChangeException if someone else changed the booking meanwhile
     */
    CheckOutResultDTO checkOut(Long hotelId, Long bookingId, Long staffUserId);

}
