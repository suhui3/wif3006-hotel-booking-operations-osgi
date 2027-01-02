package hotelbooking.reservation.ifce;

import hotelbooking.model.Booking;
import hotelbooking.model.Payment;
import hotelbooking.model.dto.BookingInitiationDTO;
import hotelbooking.model.dto.PaymentDetailsDTO;
import hotelbooking.model.dto.PaymentResult;
import hotelbooking.model.dto.PaymentDTO;

import java.math.BigDecimal;
import java.util.Optional;

public interface IPaymentService {

    /**
     * Charges the total minus the discount with the chosen payment method (UC-12). A declined payment is saved without
     * a booking, and stays saved when the caller's transaction is rolled back.
     *
     * @throws hotelbooking.model.exception.PaymentDeclinedException if declined. The message can be shown to the user.
     */
    PaymentResult charge(PaymentDetailsDTO details, BigDecimal total, BigDecimal discount);

    /**
     * Saves the completed payment of a booking.
     */
    Payment savePayment(Booking booking, BigDecimal total, BigDecimal discount, PaymentResult result);

    /**
     * Records a simulated refund on the payment (UC-13).
     */
    void refund(Payment payment, BigDecimal amount);

    /**
     * Saves a completed card payment without a discount, for demo data.
     */
    Payment savePayment(BookingInitiationDTO bookingInitiationDTO, Booking booking);

    Optional<PaymentDTO> findPaymentByBookingId(Long bookingId);
}
