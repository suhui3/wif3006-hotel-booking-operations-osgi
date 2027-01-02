package hotelbooking.rooms.impl;

import hotelbooking.bookingdata.ifce.IBookingQueryService;
import hotelbooking.model.Address;
import hotelbooking.model.Hotel;
import hotelbooking.model.HotelManager;
import hotelbooking.model.Room;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.exception.HotelAlreadyExistsException;
import hotelbooking.model.exception.NotFoundException;
import hotelbooking.rooms.ifce.IAddressService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IRoomService;
import hotelbooking.rooms.ifce.IRoomUnitService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Provides the IHotelService service, see META-INF/component.xml. The other services it calls join its transaction, so an
 * error in one of them undoes everything.
 */
public class HotelServiceImpl implements IHotelService {

    private JpaTemplate jpaTemplate;
    private IAddressService addressService;
    private IRoomService roomService;
    private IRoomUnitService roomUnitService;
    private IBookingQueryService bookingQueryService;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindAddressService(IAddressService addressService) {
        this.addressService = addressService;
    }

    public void bindRoomService(IRoomService roomService) {
        this.roomService = roomService;
    }

    public void bindRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void bindBookingQueryService(IBookingQueryService bookingQueryService) {
        this.bookingQueryService = bookingQueryService;
    }

    @Override
    public HotelDTO saveHotel(HotelRegistrationDTO hotelRegistrationDTO, Long managerId) {
        return jpaTemplate.txExpr(em -> {
            HotelManager manager = em.find(HotelManager.class, managerId);
            if (manager == null) {
                throw new NotFoundException("Hotel manager not found");
            }
            String name = TextFormat.capitalise(hotelRegistrationDTO.getName());
            requireUnusedName(em, name, null);

            Address address = addressService.saveAddress(hotelRegistrationDTO.getAddressDTO());
            Hotel hotel = Hotel.builder().name(name).address(address).hotelManager(manager).build();
            // Saved first, because the rooms need the hotel id
            em.persist(hotel);
            hotel.getRooms().addAll(roomService.saveRooms(hotelRegistrationDTO.getRoomDTOs(), hotel));

            // The room counts of the registration are the starting number of rooms
            roomUnitService.createInitialUnits(hotel.getId(), hotelRegistrationDTO.getRoomDTOs().stream()
                    .collect(Collectors.toMap(RoomDTO::getRoomType, RoomDTO::getRoomCount)));
            return mapHotelToHotelDto(hotel);
        });
    }

    @Override
    public HotelDTO findHotelDtoByName(String name) {
        return jpaTemplate.txExpr(em -> findByName(em, name).map(this::mapHotelToHotelDto)
                .orElseThrow(() -> new NotFoundException("Hotel not found")));
    }

    @Override
    public HotelDTO findHotelDtoById(Long id) {
        return jpaTemplate.txExpr(em -> mapHotelToHotelDto(HotelQueries.requireHotel(em, id)));
    }

    @Override
    public Optional<Hotel> findHotelById(Long id) {
        return jpaTemplate.txExpr(em -> Optional.ofNullable(em.find(Hotel.class, id)));
    }

    @Override
    public List<HotelDTO> findAllHotels() {
        return jpaTemplate.txExpr(em -> em.createQuery("SELECT h FROM Hotel h ORDER BY h.id", Hotel.class)
                .getResultList().stream().map(this::mapHotelToHotelDto).toList());
    }

    @Override
    public HotelDTO updateHotel(HotelDTO hotelDTO) {
        return jpaTemplate.txExpr(em -> updateHotel(em, HotelQueries.requireHotel(em, hotelDTO.getId()), hotelDTO));
    }

    @Override
    public void deleteHotelById(Long id) {
        jpaTemplate.tx(em -> deleteHotel(em, HotelQueries.lockHotel(em, id)));
    }

    @Override
    public List<Hotel> findAllHotelsByManagerId(Long managerId) {
        return jpaTemplate.txExpr(em -> em.createQuery(
                        "SELECT h FROM Hotel h WHERE h.hotelManager.id = :managerId ORDER BY h.id", Hotel.class)
                .setParameter("managerId", managerId)
                .getResultList());
    }

    @Override
    public List<HotelDTO> findAllHotelDtosByManagerId(Long managerId) {
        return jpaTemplate.txExpr(em -> findAllHotelsByManagerId(managerId).stream().map(this::mapHotelToHotelDto).toList());
    }

    @Override
    public HotelDTO findHotelByIdAndManagerId(Long hotelId, Long managerId) {
        return jpaTemplate.txExpr(em -> mapHotelToHotelDto(HotelQueries.requireHotelOfManager(em, hotelId, managerId)));
    }

    @Override
    public HotelDTO updateHotelByManagerId(HotelDTO hotelDTO, Long managerId) {
        return jpaTemplate.txExpr(em ->
                updateHotel(em, HotelQueries.requireHotelOfManager(em, hotelDTO.getId(), managerId), hotelDTO));
    }

    @Override
    public void deleteHotelByIdAndManagerId(Long hotelId, Long managerId) {
        jpaTemplate.tx(em -> {
            HotelQueries.lockHotel(em, hotelId);
            deleteHotel(em, HotelQueries.requireHotelOfManager(em, hotelId, managerId));
        });
    }

    @Override
    public HotelDTO mapHotelToHotelDto(Hotel hotel) {
        return HotelDTO.builder()
                .id(hotel.getId())
                .name(hotel.getName())
                .addressDTO(addressService.mapAddressToAddressDto(hotel.getAddress()))
                .roomDTOs(hotel.getRooms().stream()
                        .map(roomService::mapRoomToRoomDto)
                        .sorted(Comparator.comparing(RoomDTO::getRoomType))  // the same order everywhere
                        .collect(Collectors.toList()))
                .managerUsername(hotel.getHotelManager().getUser().getUsername())
                .build();
    }

    private HotelDTO updateHotel(EntityManager em, Hotel hotel, HotelDTO hotelDTO) {
        String name = TextFormat.capitalise(hotelDTO.getName());
        requireUnusedName(em, name, hotel.getId());
        hotel.setName(name);

        // The ids come from the client, so they could belong to another hotel
        hotelDTO.getAddressDTO().setId(hotel.getAddress().getId());
        addressService.updateAddress(hotelDTO.getAddressDTO());

        Set<Long> roomIds = hotel.getRooms().stream().map(Room::getId).collect(Collectors.toSet());
        for (RoomDTO roomDTO : hotelDTO.getRoomDTOs()) {
            if (!roomIds.contains(roomDTO.getId())) {
                throw new NotFoundException("Room not found");
            }
            roomService.updateRoom(roomDTO);
        }
        return mapHotelToHotelDto(hotel);
    }

    // The hotel row is locked, the same lock as for a new booking, so no booking can be made after the check
    private void deleteHotel(EntityManager em, Hotel lockedHotel) {
        if (bookingQueryService.hasBookings(lockedHotel.getId())) {
            throw new IllegalStateException(lockedHotel.getName() + " cannot be deleted, because it has bookings");
        }
        em.remove(lockedHotel);
    }

    private void requireUnusedName(EntityManager em, String name, Long ownHotelId) {
        findByName(em, name).filter(other -> !other.getId().equals(ownHotelId)).ifPresent(other -> {
            throw new HotelAlreadyExistsException("This hotel name is already registered!");
        });
    }

    private Optional<Hotel> findByName(EntityManager em, String name) {
        return em.createQuery("SELECT h FROM Hotel h WHERE h.name = :name", Hotel.class)
                .setParameter("name", name)
                .getResultList().stream().findFirst();
    }

}
