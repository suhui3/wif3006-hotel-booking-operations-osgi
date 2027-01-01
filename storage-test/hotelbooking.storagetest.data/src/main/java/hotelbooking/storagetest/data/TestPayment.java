package hotelbooking.storagetest.data;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

// A declined payment has no booking, as in the Spring Boot version
@Entity
@Getter
@NoArgsConstructor
public class TestPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long hotelId;

    @Setter
    private String status;

    public TestPayment(Long hotelId, String status) {
        this.hotelId = hotelId;
        this.status = status;
    }

}
