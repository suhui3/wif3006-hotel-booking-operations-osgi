package hotelbooking.rooms.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.MonthlyAvailabilityDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelManagerService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IRoomUnitService;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Uses the IAvailabilityService service and offers it as shell commands (UC-06): free rooms for a customer, and free rooms
 * per night and the numbered rooms for a hotel manager. It does not know the implementation bundle.
 */
public class AvailabilityOSGiClient {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    private ComponentContext context;
    private ServiceReference<IAvailabilityService> reference;
    private IAvailabilityService availabilityService;
    private IRoomUnitService roomUnitService;
    private IHotelService hotelService;
    private IHotelManagerService hotelManagerService;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        availabilityService = context.locateService("AvailabilityService", reference);
        System.out.println("Availability client: activated, type rooms:free, availability, units or addRooms");
    }

    public synchronized void gotService(ServiceReference<IAvailabilityService> reference) {
        System.out.println("Availability client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            availabilityService = context.locateService("AvailabilityService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IAvailabilityService> reference) {
        System.out.println("Availability client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            availabilityService = null;
        }
    }

    public void bindRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void bindHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void bindHotelManagerService(IHotelManagerService hotelManagerService) {
        this.hotelManagerService = hotelManagerService;
    }

    public void bindLoginService(ILoginService loginService) {
        this.loginService = loginService;
    }

    /**
     * Shell command, for example: rooms:free 7 2027-01-15 2027-01-17
     */
    public synchronized void free(Long hotelId, String checkin, String checkout) {
        loginService.requireRole(RoleType.CUSTOMER, RoleType.HOTEL_MANAGER);
        LocalDate checkinDate = CommandInput.date(checkin);
        LocalDate checkoutDate = CommandInput.date(checkout);
        if (checkinDate.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
        HotelDTO hotel = hotelService.findHotelDtoById(hotelId);

        // The service checks the dates, so ask it before anything is printed
        Map<RoomType, Integer> freeRooms = new EnumMap<>(RoomType.class);
        for (RoomType roomType : RoomType.values()) {
            freeRooms.put(roomType, availabilityService.availableForStay(hotelId, roomType, checkinDate, checkoutDate));
        }
        System.out.println(hotel.getName() + ", " + DAY.format(checkinDate) + " to " + DAY.format(checkoutDate));
        for (RoomDTO room : hotel.getRoomDTOs()) {
            if (room.getRoomCount() > 0) {
                int free = freeRooms.get(room.getRoomType());
                System.out.printf("%-10s %s%n", room.getRoomType().getDisplayName(), free > 0 ? free + " available" : "Sold out");
            }
        }
    }

    /**
     * Shell command for the current month, for example: rooms:availability 7
     */
    public synchronized void availability(Long hotelId) {
        printAvailability(hotelId, YearMonth.now());
    }

    /**
     * Shell command, for example: rooms:availability 7 2027-02
     */
    public synchronized void availability(Long hotelId, String month) {
        printAvailability(hotelId, CommandInput.month(month));
    }

    /**
     * Shell command, for example: rooms:units 7
     */
    public synchronized void units(Long hotelId) {
        HotelDTO hotel = hotelService.findHotelByIdAndManagerId(hotelId, requireManagerId());
        List<RoomUnitDTO> units = roomUnitService.findUnits(hotelId);

        System.out.println(hotel.getName() + ", numbered rooms");
        for (RoomType roomType : RoomType.values()) {
            List<String> numbers = units.stream().filter(unit -> unit.getRoomType() == roomType)
                    .map(RoomUnitDTO::getRoomNumber).toList();
            if (!numbers.isEmpty()) {
                System.out.printf("%-12s %s%n", roomType.getDisplayName() + " (" + numbers.size() + ")", String.join(" ", numbers));
            }
        }
    }

    /**
     * Shell command, for example: rooms:addRooms 7 SUITE 402 403
     */
    public synchronized void addRooms(Long hotelId, String roomType, String... roomNumbers) {
        Long managerId = requireManagerId();
        RoomType type = CommandInput.roomType(roomType);
        List<RoomUnitDTO> added = roomUnitService.addUnits(hotelId, managerId, type, Arrays.asList(roomNumbers));
        System.out.println(added.size() + " " + type.getDisplayName() + " room(s) added: "
                + added.stream().map(RoomUnitDTO::getRoomNumber).collect(Collectors.joining(" ")));
    }

    private Long requireManagerId() {
        return hotelManagerService.findManagerIdByUserId(loginService.requireRole(RoleType.HOTEL_MANAGER).getId());
    }

    private void printAvailability(Long hotelId, YearMonth month) {
        Long managerId = requireManagerId();
        MonthlyAvailabilityDTO availability = availabilityService.monthlyAvailability(hotelId, managerId, month);

        System.out.println(hotelService.findHotelDtoById(hotelId).getName() + ", free rooms in " + MONTH.format(month));
        System.out.printf("%-16s", "Night");
        for (MonthlyAvailabilityDTO.Row row : availability.getRows()) {
            System.out.printf("%14s", row.getRoomType().getDisplayName() + " (" + row.getNumberedRooms() + ")");
        }
        System.out.println();
        for (int i = 0; i < availability.getNights().size(); i++) {
            System.out.printf("%-16s", DAY.format(availability.getNights().get(i)));
            for (MonthlyAvailabilityDTO.Row row : availability.getRows()) {
                System.out.printf("%14d", row.getFreeRooms().get(i));
            }
            System.out.println();
        }
    }

}
