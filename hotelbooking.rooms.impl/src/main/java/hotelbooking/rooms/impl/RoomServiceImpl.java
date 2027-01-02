package hotelbooking.rooms.impl;

import hotelbooking.model.Hotel;
import hotelbooking.model.Room;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.exception.NotFoundException;
import hotelbooking.rooms.ifce.IRoomService;
import org.apache.aries.jpa.template.JpaTemplate;

import java.util.List;
import java.util.Optional;

/**
 * Provides the IRoomService service, see META-INF/component.xml.
 */
public class RoomServiceImpl implements IRoomService {

    private JpaTemplate jpaTemplate;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    @Override
    public Room saveRoom(RoomDTO roomDTO, Hotel hotel) {
        return jpaTemplate.txExpr(em -> {
            Room room = mapRoomDtoToRoom(roomDTO, hotel);
            em.persist(room);
            return room;
        });
    }

    @Override
    public List<Room> saveRooms(List<RoomDTO> roomDTOs, Hotel hotel) {
        return jpaTemplate.txExpr(em -> roomDTOs.stream().map(roomDTO -> saveRoom(roomDTO, hotel)).toList());
    }

    @Override
    public Optional<Room> findRoomById(Long id) {
        return jpaTemplate.txExpr(em -> Optional.ofNullable(em.find(Room.class, id)));
    }

    @Override
    public Room updateRoom(RoomDTO roomDTO) {
        return jpaTemplate.txExpr(em -> {
            Room room = em.find(Room.class, roomDTO.getId());
            if (room == null) {
                throw new NotFoundException("Room not found");
            }
            // The type and the count belong to the numbered rooms, so only the price can change here
            if (room.getRoomCount() > 0 && roomDTO.getPricePerNight() <= 0) {
                throw new IllegalArgumentException("A room type with rooms needs a price above 0");
            }
            room.setPricePerNight(roomDTO.getPricePerNight());
            return room;
        });
    }

    @Override
    public Room mapRoomDtoToRoom(RoomDTO roomDTO, Hotel hotel) {
        return Room.builder()
                .hotel(hotel)
                .roomType(roomDTO.getRoomType())
                .roomCount(roomDTO.getRoomCount())
                .pricePerNight(roomDTO.getPricePerNight())
                .build();
    }

    @Override
    public RoomDTO mapRoomToRoomDto(Room room) {
        return RoomDTO.builder()
                .id(room.getId())
                .hotelId(room.getHotel().getId())
                .roomType(room.getRoomType())
                .roomCount(room.getRoomCount())
                .pricePerNight(room.getPricePerNight())
                .build();
    }

}
