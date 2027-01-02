package hotelbooking.model;

import hotelbooking.model.enums.Currency;
import hotelbooking.model.enums.PaymentMethod;
import hotelbooking.model.enums.PaymentStatus;
import javax.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String transactionId;

    @CreationTimestamp
    private LocalDateTime paymentDate;

    // Null if the payment was declined, because no booking is made (UC-12 E5.1)
    @OneToOne
    @JoinColumn(nullable = true, unique = true)
    private Booking booking;

    @Column(nullable = false)
    private BigDecimal totalPrice;

    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 2)
    @ColumnDefault("0")
    private BigDecimal discountAmount = BigDecimal.ZERO;

    // The column default gives payments made before this column existed no refund
    @Builder.Default
    @Column(nullable = false, precision = 19, scale = 2)
    @ColumnDefault("0")
    private BigDecimal refundAmount = BigDecimal.ZERO;

    @Column(nullable = true)
    private LocalDateTime refundedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus paymentStatus;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Currency currency;

    // Without its booking, because the booking prints its payment, and that would never end
    @Override
    public String toString() {
        return "Payment{" +
                "id=" + id +
                ", transactionId=" + transactionId +
                ", paymentDate=" + paymentDate +
                ", totalPrice=" + totalPrice +
                ", paymentStatus=" + paymentStatus +
                ", paymentMethod=" + paymentMethod +
                ", currency=" + currency +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Payment payment = (Payment) o;
        return Objects.equals(id, payment.id) && Objects.equals(transactionId, payment.transactionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, transactionId);
    }

}
