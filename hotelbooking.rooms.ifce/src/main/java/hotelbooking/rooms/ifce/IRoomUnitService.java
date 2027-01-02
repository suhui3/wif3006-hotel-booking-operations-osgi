package hotelbooking.rooms.ifce;

import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.HousekeepingStatus;
import hotelbooking.model.enums.RoomType;

import java.util.List;
import java.util.Map;

public interface IRoomUnitService {

    /**
     * Creates the numbered rooms of a new hotel.
     */
    void createInitialUnits(Long hotelId, Map<RoomType, Integer> roomCounts);

    /**
     * Adds rooms with the given numbers. If one number is rejected, no room is added.
     *
     * @throws hotelbooking.model.exception.NotFoundException if the manager does not own the hotel
     * @throws IllegalArgumentException if a number is invalid or already used, or the room type has no price
     */
    List<RoomUnitDTO> addUnits(Long hotelId, Long managerId, RoomType roomType, List<String> roomNumbers);

    /**
     * All rooms of a hotel, by room type and then room number.
     */
    List<RoomUnitDTO> findUnits(Long hotelId);

    /**
     * The caller must check that the user may change this room.
     */
    void updateHousekeepingStatus(Long unitId, HousekeepingStatus status);

    /**
     * Locks the rooms of a hotel until the transaction of the caller ends, so that a room cannot be blocked or given
     * to another guest meanwhile. Must be the first query of that transaction (see IAvailabilityService.requireAvailable).
     *
     * @throws hotelbooking.model.exception.NotFoundException if the hotel does not exist
     */
    void lockRooms(Long hotelId);

}
