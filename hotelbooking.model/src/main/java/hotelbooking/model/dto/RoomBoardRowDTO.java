package hotelbooking.model.dto;

import hotelbooking.model.enums.RoomStatus;
import hotelbooking.model.enums.RoomType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * One numbered room on the room status board.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoomBoardRowDTO {

    private Long unitId;

    private String roomNumber;

    private RoomType roomType;

    private RoomStatus status;

}
