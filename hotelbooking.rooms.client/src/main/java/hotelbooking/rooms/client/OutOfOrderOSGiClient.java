package hotelbooking.rooms.client;

import hotelbooking.login.ifce.ILoginService;
import hotelbooking.model.dto.BookingSummaryDTO;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.OutOfOrderBlockDTO;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.RoleType;
import hotelbooking.model.exception.RoomNeededForBookingsException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelManagerService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IOutOfOrderService;
import hotelbooking.rooms.ifce.IRoomUnitService;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.time.LocalDate;
import java.util.List;

/**
 * Uses the IOutOfOrderService service and offers it as shell commands for a hotel manager (UC-08): block a room, list the
 * blocked rooms and put a room back in service. It does not know the implementation bundle.
 */
public class OutOfOrderOSGiClient {

    private ComponentContext context;
    private ServiceReference<IOutOfOrderService> reference;
    private IOutOfOrderService outOfOrderService;
    private IAvailabilityService availabilityService;
    private IRoomUnitService roomUnitService;
    private IHotelService hotelService;
    private IHotelManagerService hotelManagerService;
    private ILoginService loginService;

    public synchronized void activate(ComponentContext context) {
        this.context = context;
        outOfOrderService = context.locateService("OutOfOrderService", reference);
        System.out.println("Out-of-order client: activated, type rooms:blocks, block or unblock");
    }

    public synchronized void gotService(ServiceReference<IOutOfOrderService> reference) {
        System.out.println("Out-of-order client: got the service from " + reference.getBundle().getSymbolicName());
        this.reference = reference;
        // Before the first activation there is no context yet, and activate() locates the service
        if (context != null) {
            outOfOrderService = context.locateService("OutOfOrderService", reference);
        }
    }

    public synchronized void lostService(ServiceReference<IOutOfOrderService> reference) {
        System.out.println("Out-of-order client: lost the service");
        // A replacement is bound before the old service is unbound, so keep the replacement
        if (reference.equals(this.reference)) {
            this.reference = null;
            outOfOrderService = null;
        }
    }

    public void bindAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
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
     * Shell command, for example: rooms:blocks 7
     */
    public synchronized void blocks(Long hotelId) {
        Long managerId = requireManagerId();
        HotelDTO hotel = hotelService.findHotelByIdAndManagerId(hotelId, managerId);
        List<OutOfOrderBlockDTO> blocks = outOfOrderService.findCurrentAndLaterBlocks(hotelId, managerId);

        System.out.println(hotel.getName() + ", out-of-order rooms");
        if (blocks.isEmpty()) {
            System.out.println("No rooms are out of order");
            return;
        }
        System.out.printf("%4s  %-20s %-18s %-18s %s%n", "ID", "Room", "Out of order from", "Back in service on", "Reason");
        for (OutOfOrderBlockDTO block : blocks) {
            System.out.printf("%4d  %-20s %-18s %-18s %s%n", block.getId(),
                    block.getRoomNumber() + " (" + block.getRoomType().getDisplayName() + ")",
                    CommandOutput.day(block.getStartDate()), CommandOutput.day(block.getEndDate()), block.getReason());
        }
    }

    /**
     * Shell command, for example: rooms:block 7 202 2027-03-01 2027-03-03 "Water leak"
     *
     * @param startDate the first night out of order
     * @param endDate   the day the room is back in service, so its first free night
     */
    public synchronized void block(Long hotelId, String roomNumber, String startDate, String endDate, String reason) {
        Long managerId = requireManagerId();
        LocalDate start = CommandInput.date(startDate);
        LocalDate end = CommandInput.date(endDate);
        // Before the search for the room, because findUnits does not check the manager
        hotelService.findHotelByIdAndManagerId(hotelId, managerId);
        Long unitId = findUnitId(hotelId, roomNumber);

        OutOfOrderBlockDTO block;
        try {
            block = outOfOrderService.blockRoom(hotelId, managerId, unitId, start, end, reason);
        } catch (RoomNeededForBookingsException e) {
            print(e.getAffectedBookings());
            throw e;
        }
        String roomType = block.getRoomType().getDisplayName();
        System.out.println("Room " + block.getRoomNumber() + " (" + roomType + ") is out of order from "
                + CommandOutput.day(block.getStartDate()) + " and back in service on " + CommandOutput.day(block.getEndDate()));
        System.out.println("Free " + roomType + " rooms for a stay on all of these nights: "
                + availabilityService.availableForStay(hotelId, block.getRoomType(), block.getStartDate(), block.getEndDate()));
    }

    /**
     * Shell command, for example: rooms:unblock 7 1
     *
     * @param blockId the ID that rooms:blocks shows
     */
    public synchronized void unblock(Long hotelId, Long blockId) {
        outOfOrderService.removeBlock(hotelId, requireManagerId(), blockId);
        System.out.println("The room is back in service");
    }

    private Long requireManagerId() {
        return hotelManagerService.findManagerIdByUserId(loginService.requireRole(RoleType.HOTEL_MANAGER).getId());
    }

    // "12a" and "12A" are the same room
    private Long findUnitId(Long hotelId, String roomNumber) {
        return roomUnitService.findUnits(hotelId).stream()
                .filter(unit -> unit.getRoomNumber().equalsIgnoreCase(roomNumber.strip()))
                .map(RoomUnitDTO::getId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("This hotel has no room " + roomNumber));
    }

    private void print(List<BookingSummaryDTO> affectedBookings) {
        System.out.println("Nothing was saved. Bookings on those nights:");
        System.out.printf("%-13s %-20s %-16s %-16s %5s%n", "Confirmation", "Guest", "Check-in", "Check-out", "Rooms");
        for (BookingSummaryDTO booking : affectedBookings) {
            System.out.printf("%-13s %-20s %-16s %-16s %5d%n", booking.getConfirmationNumber(), booking.getCustomerName(),
                    CommandOutput.day(booking.getCheckinDate()), CommandOutput.day(booking.getCheckoutDate()), booking.getRoomCount());
        }
    }

}
