package hotelbooking.rooms.ifce;

import hotelbooking.model.Hotel;
import hotelbooking.model.Room;
import hotelbooking.model.dto.RoomDTO;

import java.util.List;
import java.util.Optional;

public interface IRoomService {

    Room saveRoom(RoomDTO roomDTO, Hotel hotel);

    List<Room> saveRooms(List<RoomDTO> roomDTOs, Hotel hotel);

    Optional<Room> findRoomById(Long id);

    Room updateRoom(RoomDTO roomDTO);

    Room mapRoomDtoToRoom(RoomDTO roomDTO, Hotel hotel);

    RoomDTO mapRoomToRoomDto(Room room);

}
