package hotelbooking.reservation.ifce;

import hotelbooking.model.dto.PaymentDetailsDTO;
import hotelbooking.model.dto.PaymentResult;
import hotelbooking.model.enums.PaymentMethod;

import java.math.BigDecimal;

/**
 * One simulated way to pay (UC-12). No real money moves. IPaymentService uses every implementation it
 * finds in the service registry, so a new payment method only needs a new implementation.
 */
public interface IPaymentGateway {

    PaymentMethod getMethod();

    PaymentResult charge(PaymentDetailsDTO details, BigDecimal amount);

}
