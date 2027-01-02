package hotelbooking.rooms.test;

import hotelbooking.model.HotelManager;
import hotelbooking.model.dto.HotelDTO;
import hotelbooking.model.dto.RoomDTO;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IHotelManagerService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IRoomUnitService;

import java.time.LocalDate;
import java.util.List;

/**
 * Test driver for the IHotelService and IHotelManagerService services. It knows only the interfaces.
 */
public class TestHotelService extends DatabaseTestDriver {

    private IHotelService hotelService;
    private IHotelManagerService hotelManagerService;
    private IRoomUnitService roomUnitService;

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void setHotelManagerService(IHotelManagerService hotelManagerService) {
        this.hotelManagerService = hotelManagerService;
    }

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void activate() {
        if (hotelService != null && hotelManagerService != null && roomUnitService != null) {
            System.out.println("SUCCESS - Got IHotelService, IHotelManagerService and IRoomUnitService services");
        } else {
            System.out.println("FAIL - could not get IHotelService, IHotelManagerService or IRoomUnitService service");
            return;
        }

        testCase(1, "saveHotel, 2 single rooms and 1 suite", "[2, 0, 0, 1] [101, 102, 401]", () -> {
            HotelDTO hotel = newHotel(newManager(), 2, 0, 0, 1);
            return roomCounts(hotel.getId()) + " "
                    + roomUnitService.findUnits(hotel.getId()).stream().map(RoomUnitDTO::getRoomNumber).toList();
        });
        testCase(2, "saveHotel, name of another hotel", "This hotel name is already registered!", () -> {
            HotelDTO hotel = newHotel(newManager(), 1, 0, 0, 0);
            return hotelService.saveHotel(registration(" " + hotel.getName() + " ", 1, 0, 0, 0), newManager().getId());
        });
        testCase(3, "findAllHotelDtosByManagerId, hotels of two managers", "true", () -> {
            HotelManager manager = newManager();
            HotelDTO first = newHotel(manager, 1, 0, 0, 0);
            newHotel(newManager(), 1, 0, 0, 0);
            HotelDTO second = newHotel(manager, 1, 0, 0, 0);
            return hotelService.findAllHotelDtosByManagerId(manager.getId()).stream().map(HotelDTO::getId).toList()
                    .equals(List.of(first.getId(), second.getId()));
        });
        testCase(4, "findHotelByIdAndManagerId, hotel of another manager", "Hotel not found", () ->
                hotelService.findHotelByIdAndManagerId(newHotel(newManager(), 1, 0, 0, 0).getId(), newManager().getId()));

        testCase(5, "updateHotelByManagerId, new name, city and price", "Renamed Hotel, Bonn, 150.0", () -> {
            HotelManager manager = newManager();
            HotelDTO hotel = newHotel(manager, 1, 0, 0, 0);
            hotel.setName("renamed Hotel");
            hotel.getAddressDTO().setCity("Bonn");
            hotel.getRoomDTOs().get(0).setPricePerNight(150.0);
            hotelService.updateHotelByManagerId(hotel, manager.getId());

            HotelDTO saved = reload(hotel);
            return saved.getName() + ", " + saved.getAddressDTO().getCity() + ", " + saved.getRoomDTOs().get(0).getPricePerNight();
        });
        testCase(6, "updateHotelByManagerId, address id of another hotel", "Munich and Bonn", () -> {
            HotelManager manager = newManager();
            HotelDTO hotel = newHotel(manager, 1, 0, 0, 0);
            HotelDTO otherHotel = newHotel(newManager(), 1, 0, 0, 0);
            hotel.getAddressDTO().setId(otherHotel.getAddressDTO().getId());
            hotel.getAddressDTO().setCity("Bonn");
            hotelService.updateHotelByManagerId(hotel, manager.getId());
            return reload(otherHotel).getAddressDTO().getCity() + " and " + reload(hotel).getAddressDTO().getCity();
        });
        testCase(7, "updateHotelByManagerId, room id of another hotel", "Room not found", () -> {
            HotelManager manager = newManager();
            HotelDTO hotel = newHotel(manager, 1, 0, 0, 0);
            hotel.getRoomDTOs().get(0).setId(newHotel(newManager(), 1, 0, 0, 0).getRoomDTOs().get(0).getId());
            return hotelService.updateHotelByManagerId(hotel, manager.getId());
        });
        testCase(8, "updateHotelByManagerId, hotel of another manager", "Hotel not found", () ->
                hotelService.updateHotelByManagerId(newHotel(newManager(), 1, 0, 0, 0), newManager().getId()));
        testCase(9, "updateHotel, price 0 for a type with rooms", "A room type with rooms needs a price above 0", () -> {
            HotelDTO hotel = newHotel(newManager(), 1, 0, 0, 0);
            hotel.getRoomDTOs().get(0).setPricePerNight(0.0);
            return hotelService.updateHotel(hotel);
        });
        testCase(10, "updateHotel, name of another hotel", "This hotel name is already registered!", () -> {
            HotelDTO hotel = newHotel(newManager(), 1, 0, 0, 0);
            hotel.setName(newHotel(newManager(), 1, 0, 0, 0).getName());
            return hotelService.updateHotel(hotel);
        });

        testCase(11, "deleteHotelByIdAndManagerId, hotel without bookings", "0 hotels, 0 rooms", () -> {
            HotelManager manager = newManager();
            HotelDTO hotel = newHotel(manager, 2, 0, 0, 1);
            hotelService.deleteHotelByIdAndManagerId(hotel.getId(), manager.getId());
            flushAndClear();
            return hotelService.findAllHotelDtosByManagerId(manager.getId()).size() + " hotels, "
                    + roomUnitService.findUnits(hotel.getId()).size() + " rooms";
        });
        testCase(12, "deleteHotelByIdAndManagerId, hotel of another manager", "Hotel not found", () -> {
            hotelService.deleteHotelByIdAndManagerId(newHotel(newManager(), 1, 0, 0, 0).getId(), newManager().getId());
            return "deleted";
        });
        testCase(13, "deleteHotelById, hotel with a cancelled booking", "cannot be deleted, because it has bookings", () -> {
            HotelDTO hotel = newHotel(newManager(), 1, 0, 0, 0);
            LocalDate today = LocalDate.now();
            book(em, hotel.getId(), newCustomer(), today, today.plusDays(1), BookingStatus.CANCELLED, RoomType.SINGLE, 1);
            try {
                hotelService.deleteHotelById(hotel.getId());
                return "deleted";
            } catch (IllegalStateException e) {
                return e.getMessage().replace(hotel.getName() + " ", "");
            }
        });

        testCase(14, "findManagerIdByUserId, user of a manager", "true", () -> {
            HotelManager manager = newManager();
            return hotelManagerService.findManagerIdByUserId(manager.getUser().getId()).equals(manager.getId());
        });
        testCase(15, "findManagerIdByUserId, user of a customer", "Hotel manager not found", () ->
                hotelManagerService.findManagerIdByUserId(newCustomer().getUser().getId()));
        System.out.println("Hotels test: finished, the test data is undone");
    }

    private HotelDTO newHotel(HotelManager manager, int... roomCounts) {
        HotelDTO hotel = hotelService.saveHotel(registration(newName(), roomCounts), manager.getId());
        flushAndClear();
        return hotel;
    }

    private HotelDTO reload(HotelDTO hotel) {
        flushAndClear();
        return hotelService.findHotelDtoById(hotel.getId());
    }

    private List<Integer> roomCounts(Long hotelId) {
        return hotelService.findHotelDtoById(hotelId).getRoomDTOs().stream().map(RoomDTO::getRoomCount).toList();
    }

}
