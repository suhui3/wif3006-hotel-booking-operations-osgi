package hotelbooking.frontdesk.ifce;

import hotelbooking.model.dto.RoomBoardDTO;
import hotelbooking.model.enums.RoomStatus;
import hotelbooking.model.enums.RoomType;

/**
 * The room status board and room cleaning (UC-19 and UC-20). The hotel ID must be the hotel of the logged-in staff
 * member, from IStaffService.findHotelIdByUserId.
 */
public interface IHousekeepingService {

    /**
     * Today's status of every numbered room of the hotel.
     *
     * @param status   only show rooms with this status, or null for all
     * @param roomType only show rooms of this type, or null for all
     */
    RoomBoardDTO board(Long hotelId, RoomStatus status, RoomType roomType);

    /**
     * Changes a room from Dirty to Clean.
     *
     * @return the room number
     * @throws IllegalArgumentException if the room is not in this hotel, or the board does not show it as Dirty
     */
    String markClean(Long hotelId, Long unitId);

}
