package hotelbooking.rooms.impl;

import hotelbooking.model.Hotel;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.HousekeepingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.exception.NotFoundException;
import hotelbooking.rooms.ifce.IRoomNumbering;
import hotelbooking.rooms.ifce.IRoomUnitService;
import org.apache.aries.jpa.template.JpaTemplate;
import org.apache.aries.jpa.template.TransactionType;

import javax.persistence.EntityManager;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Provides the IRoomUnitService service, see META-INF/component.xml.
 */
public class RoomUnitServiceImpl implements IRoomUnitService {

    private JpaTemplate jpaTemplate;
    private IRoomNumbering roomNumbering;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindRoomNumbering(IRoomNumbering roomNumbering) {
        this.roomNumbering = roomNumbering;
    }

    @Override
    public void createInitialUnits(Long hotelId, Map<RoomType, Integer> roomCounts) {
        jpaTemplate.tx(em -> {
            Hotel hotel = HotelQueries.requireHotel(em, hotelId);
            Set<String> usedNumbers = findUsedNumbers(em, hotelId);

            for (RoomType roomType : RoomType.values()) {
                List<String> numbers = roomNumbering.nextNumbers(roomType, roomCounts.getOrDefault(roomType, 0), usedNumbers);
                saveUnits(em, hotel, roomType, numbers);
                usedNumbers.addAll(numbers);
            }
        });
    }

    @Override
    public List<RoomUnitDTO> addUnits(Long hotelId, Long managerId, RoomType roomType, List<String> roomNumbers) {
        return jpaTemplate.txExpr(em -> {
            Hotel hotel = HotelQueries.requireHotelOfManager(em, hotelId, managerId);

            boolean hasPrice = hotel.getRooms().stream()
                    .anyMatch(room -> room.getRoomType() == roomType && room.getPricePerNight() > 0);
            if (!hasPrice) {
                throw new IllegalArgumentException("Set a price for " + roomType.getDisplayName() + " rooms before adding them");
            }
            if (roomNumbers.isEmpty()) {
                throw new IllegalArgumentException("Enter at least one room number");
            }

            // Check every number before saving, so a rejected number leaves nothing saved
            List<String> numbers = roomNumbers.stream().map(roomNumbering::normalise).toList();
            Set<String> usedNumbers = findUsedNumbers(em, hotelId);
            for (String number : numbers) {
                if (!usedNumbers.add(number)) {
                    throw new IllegalArgumentException("Room number " + number + " is already used in this hotel");
                }
            }
            return saveUnits(em, hotel, roomType, numbers).stream().map(this::mapRoomUnitToDto).toList();
        });
    }

    @Override
    public List<RoomUnitDTO> findUnits(Long hotelId) {
        return jpaTemplate.txExpr(em -> em.createQuery("SELECT u FROM RoomUnit u WHERE u.hotel.id = :hotelId", RoomUnit.class)
                .setParameter("hotelId", hotelId)
                .getResultList().stream()
                .map(this::mapRoomUnitToDto)
                // Shorter numbers first, because as text "1001" comes before "101"
                .sorted(Comparator.comparing(RoomUnitDTO::getRoomType)
                        .thenComparing(unit -> unit.getRoomNumber().length())
                        .thenComparing(RoomUnitDTO::getRoomNumber))
                .toList());
    }

    @Override
    public void updateHousekeepingStatus(Long unitId, HousekeepingStatus status) {
        jpaTemplate.tx(em -> {
            RoomUnit unit = em.find(RoomUnit.class, unitId);
            if (unit == null) {
                throw new NotFoundException("Room not found");
            }
            unit.setHousekeepingStatus(status);
        });
    }

    // The same lock as for a new booking or room block. Without a transaction of the caller the lock would end at once,
    // so that is an error (Mandatory).
    @Override
    public void lockRooms(Long hotelId) {
        jpaTemplate.tx(TransactionType.Mandatory, em -> HotelQueries.lockHotel(em, hotelId));
    }

    private Set<String> findUsedNumbers(EntityManager em, Long hotelId) {
        return new HashSet<>(em.createQuery("SELECT u.roomNumber FROM RoomUnit u WHERE u.hotel.id = :hotelId", String.class)
                .setParameter("hotelId", hotelId)
                .getResultList());
    }

    private List<RoomUnit> saveUnits(EntityManager em, Hotel hotel, RoomType roomType, List<String> numbers) {
        List<RoomUnit> units = numbers.stream()
                .map(number -> RoomUnit.builder().hotel(hotel).roomType(roomType).roomNumber(number).build())
                .toList();
        units.forEach(em::persist);
        return units;
    }

    private RoomUnitDTO mapRoomUnitToDto(RoomUnit unit) {
        return RoomUnitDTO.builder()
                .id(unit.getId())
                .hotelId(unit.getHotel().getId())
                .roomType(unit.getRoomType())
                .roomNumber(unit.getRoomNumber())
                .housekeepingStatus(unit.getHousekeepingStatus())
                .build();
    }

}
