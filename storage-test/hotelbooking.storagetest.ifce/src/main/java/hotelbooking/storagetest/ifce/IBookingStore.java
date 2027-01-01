package hotelbooking.storagetest.ifce;

import java.time.LocalDate;
import java.util.List;

/**
 * Stands in for the services of Module 3.
 */
public interface IBookingStore {

    /**
     * Same steps as BookingServiceImpl.confirmBooking in the Spring Boot version: lock the hotel, save the booking,
     * charge the payment, save the night prices. Any error undoes all steps, but a declined payment stays saved.
     */
    Long confirmBooking(Long hotelId, List<LocalDate> nights, boolean paymentDeclined);

    /**
     * Cancels a booking and returns the status that IHotelStore, in the other bundle, sees in the same transaction.
     */
    String cancelAndAskOtherBundle(Long bookingId);

    /**
     * Changes the status of a booking, saves a declined payment in its own transaction, and then fails.
     * The change of the status must be undone.
     */
    void checkInThenFail(Long bookingId);

    /**
     * Saves a payment in its own transaction and changes it to declined there, and then fails outside it.
     */
    void declineInTwoStepsThenFail(Long hotelId);

    long countBookings(Long hotelId);

    long countDeclinedPayments(Long hotelId);

}
