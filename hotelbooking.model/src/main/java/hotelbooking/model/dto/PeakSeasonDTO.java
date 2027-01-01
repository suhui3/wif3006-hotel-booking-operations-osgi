package hotelbooking.model.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PeakSeasonDTO {

    private String name;

    private LocalDate startDate;

    // The last peak night
    private LocalDate endDate;

    private BigDecimal increasePercent;

}
