package hotelbooking.model.dto;

import hotelbooking.model.enums.Currency;
import hotelbooking.model.enums.PaymentMethod;
import hotelbooking.model.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentDTO {
    private String transactionId;
    private PaymentMethod paymentMethod;
    private PaymentStatus paymentStatus;
    private Currency currency;
    private BigDecimal discountAmount;
    private BigDecimal refundAmount;
    private BigDecimal totalPrice;
    private LocalDateTime paymentDate;
}