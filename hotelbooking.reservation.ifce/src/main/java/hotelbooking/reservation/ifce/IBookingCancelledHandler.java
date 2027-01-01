package hotelbooking.reservation.ifce;

import java.math.BigDecimal;

/**
 * Called when a booking is cancelled (UC-13), in the transaction of the cancellation. An exception also undoes the
 * cancellation. The OSGi Event Admin cannot do this, because it catches the exceptions of its handlers.
 */
public interface IBookingCancelledHandler {

    /**
     * @param refund the amount the guest gets back, or zero if no refund applies
     */
    void bookingCancelled(Long bookingId, BigDecimal refund);

}
