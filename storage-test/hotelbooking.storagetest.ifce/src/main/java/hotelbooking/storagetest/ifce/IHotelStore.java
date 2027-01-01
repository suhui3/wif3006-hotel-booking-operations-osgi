package hotelbooking.storagetest.ifce;

import java.time.LocalDate;
import java.util.List;

/**
 * Stands in for the services of Module 2.
 */
public interface IHotelStore {

    Long createHotel(int rooms);

    /**
     * Locks the hotel row until the transaction of the caller ends, then counts the bookings.
     *
     * @throws IllegalStateException if there is no running transaction, or the hotel is full
     */
    void requireAvailable(Long hotelId);

    /**
     * Saves one price per night. The same night twice is rejected by the database.
     *
     * @throws IllegalStateException if there is no running transaction
     */
    void saveNightPrices(Long bookingId, List<LocalDate> nights);

    long countNightPrices(Long hotelId);

    String findBookingStatus(Long bookingId);

}
