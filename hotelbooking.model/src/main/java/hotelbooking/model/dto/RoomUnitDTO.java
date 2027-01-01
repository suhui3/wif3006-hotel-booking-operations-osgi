package hotelbooking.model.dto;

import hotelbooking.model.enums.HousekeepingStatus;
import hotelbooking.model.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomUnitDTO {

    private Long id;

    private Long hotelId;

    private RoomType roomType;

    private String roomNumber;

    private HousekeepingStatus housekeepingStatus;

}
