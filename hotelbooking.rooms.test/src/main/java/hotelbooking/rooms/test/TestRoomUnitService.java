package hotelbooking.rooms.test;

import hotelbooking.model.HotelManager;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.HousekeepingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IRoomUnitService;

import java.util.List;

/**
 * Test driver for the IRoomUnitService service. It knows only the interface.
 */
public class TestRoomUnitService extends DatabaseTestDriver {

    private IRoomUnitService roomUnitService;
    private IHotelService hotelService;

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void activate() {
        if (roomUnitService != null) {
            System.out.println("SUCCESS - Got IRoomUnitService service");
        } else {
            System.out.println("FAIL - could not get IRoomUnitService service");
            return;
        }

        testCase(1, "addUnits, two deluxe rooms, one typed with spaces and a small letter", "[302, 12A]", () ->
                addRooms(RoomType.DELUXE, "302", " 12a "));
        testCase(2, "addUnits, number of another room type in the hotel", "Room number 101 is already used in this hotel", () ->
                addRooms(RoomType.DELUXE, "302", "101"));
        testCase(3, "addUnits, the same number twice", "Room number 12A is already used in this hotel", () ->
                addRooms(RoomType.DELUXE, "12a", "12A"));
        testCase(4, "addUnits, 11 characters", "Room number '12345678901' must be 1 to 10 letters, digits or hyphens", () ->
                addRooms(RoomType.DELUXE, "12345678901"));
        testCase(5, "addUnits, room type without a price", "Set a price for Suite rooms before adding them", () ->
                addRooms(RoomType.SUITE, "401"));
        testCase(6, "addUnits, no number", "Enter at least one room number", () -> addRooms(RoomType.DELUXE));
        testCase(7, "addUnits, hotel of another manager", "Hotel not found", () ->
                roomUnitService.addUnits(newHotel(newManager()), newManager().getId(), RoomType.DELUXE, List.of("302")));
        testCase(8, "findUnits, number 1001 comes after 110", "[101, 110, 1001, 301]", () -> {
            HotelManager manager = newManager();
            Long hotelId = newHotel(manager);
            roomUnitService.addUnits(hotelId, manager.getId(), RoomType.SINGLE, List.of("1001", "110"));
            return roomUnitService.findUnits(hotelId).stream().map(RoomUnitDTO::getRoomNumber).toList();
        });
        testCase(9, "updateHousekeepingStatus, one of two rooms to dirty", "[DIRTY, CLEAN]", () -> {
            Long hotelId = newHotel(newManager());
            roomUnitService.updateHousekeepingStatus(roomUnitService.findUnits(hotelId).get(0).getId(), HousekeepingStatus.DIRTY);
            flushAndClear();
            return roomUnitService.findUnits(hotelId).stream().map(RoomUnitDTO::getHousekeepingStatus).toList();
        });
        testCase(10, "lockRooms, hotel that does not exist", "Hotel not found", () -> {
            roomUnitService.lockRooms(-1L);
            return "locked";
        });
        System.out.println("Room units test: finished, the test data is undone");
    }

    // Adds rooms to a hotel that has room 101 (Single) and 301 (Deluxe)
    private List<String> addRooms(RoomType roomType, String... numbers) {
        HotelManager manager = newManager();
        return roomUnitService.addUnits(newHotel(manager), manager.getId(), roomType, List.of(numbers)).stream()
                .map(RoomUnitDTO::getRoomNumber).toList();
    }

    private Long newHotel(HotelManager manager) {
        Long hotelId = hotelService.saveHotel(registration(newName(), 1, 0, 1, 0), manager.getId()).getId();
        flushAndClear();
        return hotelId;
    }

}
