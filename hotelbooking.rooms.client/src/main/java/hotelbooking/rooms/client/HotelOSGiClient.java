package hotelbooking.rooms.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.AddressDTO;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.HotelRegistrationDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.dto.UserDTO;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.validation.InputValidator;
import hotelbooking.rooms.ifce.IHotelManagerService;
import hotelbooking.rooms.ifce.IHotelService;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Uses the IHotelService service and offers it as shell commands. A hotel manager works with their own hotels, and the admin
 * with all hotels. It does not know the implementation bundle.
 */
public class HotelOSGiClient {

    private ComponentContext context;
    private ServiceReference<IHotelService> reference;
    private IHotelService hotelService;
    private IHotelManagerService hotelManagerService;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        hotelService = context.locateService("HotelService", reference);
        System.out.println("Hotels client: activated, type rooms:hotels, hotel, addHotel, editHotel or deleteHotel");
    }

    public synchronized void gotService(ServiceReference<IHotelService> reference) {
        System.out.println("Hotels client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            hotelService = context.locateService("HotelService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IHotelService> reference) {
        System.out.println("Hotels client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            hotelService = null;
        }
    }

    public void bindHotelManagerService(IHotelManagerService hotelManagerService) {
        this.hotelManagerService = hotelManagerService;
    }

    public void bindLoginService(ILoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * Shell command: rooms:hotels
     */
    public synchronized void hotels() {
        UserDTO user = requireManagerOrAdmin();
        List<HotelDTO> hotels = isAdmin(user) ? hotelService.findAllHotels()
                : hotelService.findAllHotelDtosByManagerId(managerId(user));

        System.out.printf("%4s  %-36s %-12s %-22s %s%n", "ID", "Hotel", "City", "Manager", "Rooms");
        for (HotelDTO hotel : hotels) {
            System.out.printf("%4d  %-36s %-12s %-22s %5d%n", hotel.getId(), hotel.getName(), hotel.getAddressDTO().getCity(),
                    hotel.getManagerUsername(), hotel.getRoomDTOs().stream().mapToInt(RoomDTO::getRoomCount).sum());
        }
    }

    /**
     * Shell command, for example: rooms:hotel 7
     */
    public synchronized void hotel(Long hotelId) {
        print(find(requireManagerOrAdmin(), hotelId));
    }

    /**
     * Shell command, for example: rooms:addHotel "Hotel Example" "Main Street 1" Berlin Germany SINGLE:5:100 DOUBLE:3:150
     *
     * @param rooms the room types of the hotel, each as type:rooms:price. Other types get no rooms.
     */
    public synchronized void addHotel(String name, String addressLine, String city, String country, String... rooms) {
        UserDTO user = loginService.requireRole(RoleType.HOTEL_MANAGER);
        HotelRegistrationDTO hotel = HotelRegistrationDTO.builder()
                .name(name)
                .addressDTO(AddressDTO.builder().addressLine(addressLine).city(city).country(country).build())
                .roomDTOs(readRooms(rooms))
                .build();
        InputValidator.requireValid(hotel);

        print(hotelService.saveHotel(hotel, managerId(user)));
    }

    /**
     * Shell command, for example: rooms:editHotel 7 name "New Name", or rooms:editHotel 7 double 180
     *
     * @param what name, address, city, country, or a room type to change its price
     */
    public synchronized void editHotel(Long hotelId, String what, String newValue) {
        UserDTO user = requireManagerOrAdmin();
        HotelDTO hotel = find(user, hotelId);
        switch (what.toLowerCase()) {
            case "name" -> hotel.setName(newValue);
            case "address" -> hotel.getAddressDTO().setAddressLine(newValue);
            case "city" -> hotel.getAddressDTO().setCity(newValue);
            case "country" -> hotel.getAddressDTO().setCountry(newValue);
            default -> hotel.getRoomDTOs().stream().filter(room -> room.getRoomType().name().equalsIgnoreCase(what)).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "You can change name, address, city, country, single, double, deluxe or suite"))
                    .setPricePerNight(CommandInput.price(newValue));
        }
        InputValidator.requireValid(hotel);

        print(isAdmin(user) ? hotelService.updateHotel(hotel) : hotelService.updateHotelByManagerId(hotel, managerId(user)));
    }

    /**
     * Shell command, for example: rooms:deleteHotel 7
     */
    public synchronized void deleteHotel(Long hotelId) {
        UserDTO user = requireManagerOrAdmin();
        if (isAdmin(user)) {
            hotelService.deleteHotelById(hotelId);
        } else {
            hotelService.deleteHotelByIdAndManagerId(hotelId, managerId(user));
        }
        System.out.println("Hotel (ID: " + hotelId + ") deleted");
    }

    private UserDTO requireManagerOrAdmin() {
        return loginService.requireRole(RoleType.HOTEL_MANAGER, RoleType.ADMIN);
    }

    private boolean isAdmin(UserDTO user) {
        return user.getRole().getRoleType() == RoleType.ADMIN;
    }

    private Long managerId(UserDTO user) {
        return hotelManagerService.findManagerIdByUserId(user.getId());
    }

    private HotelDTO find(UserDTO user, Long hotelId) {
        return isAdmin(user) ? hotelService.findHotelDtoById(hotelId)
                : hotelService.findHotelByIdAndManagerId(hotelId, managerId(user));
    }

    // One entry per room type. A type the hotel does not offer keeps 0 rooms.
    private List<RoomDTO> readRooms(String... rooms) {
        Map<RoomType, RoomDTO> roomDTOs = new TreeMap<>();
        for (String room : rooms) {
            String[] parts = room.split(":");
            if (parts.length != 3) {
                throw new IllegalArgumentException("Enter each room type as type:rooms:price, for example DOUBLE:3:150");
            }
            RoomType roomType = CommandInput.roomType(parts[0]);
            RoomDTO roomDTO = new RoomDTO(null, null, roomType, CommandInput.count(parts[1]), CommandInput.price(parts[2]));
            if (roomDTOs.put(roomType, roomDTO) != null) {
                throw new IllegalArgumentException("Enter " + roomType + " only once");
            }
        }
        for (RoomType roomType : RoomType.values()) {
            roomDTOs.putIfAbsent(roomType, new RoomDTO(null, null, roomType, 0, 0.0));
        }
        return new ArrayList<>(roomDTOs.values());
    }

    private void print(HotelDTO hotel) {
        AddressDTO address = hotel.getAddressDTO();
        System.out.println("Hotel " + hotel.getId() + ": " + hotel.getName());
        System.out.println(address.getAddressLine() + ", " + address.getCity() + ", " + address.getCountry());
        System.out.println("Manager: " + hotel.getManagerUsername());
        System.out.printf("%-10s %5s %12s%n", "Type", "Rooms", "Base price");
        for (RoomDTO room : hotel.getRoomDTOs()) {
            System.out.printf("%-10s %5d %12s%n", room.getRoomType().getDisplayName(), room.getRoomCount(),
                    room.getPricePerNight() > 0 ? String.format(Locale.ENGLISH, "$%,.2f", room.getPricePerNight()) : "No price");
        }
    }

}
