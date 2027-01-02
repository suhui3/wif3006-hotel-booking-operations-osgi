package hotelbooking.rooms.test;

import hotelbooking.model.Booking;
import hotelbooking.model.HotelManager;
import hotelbooking.model.OutOfOrderBlock;
import hotelbooking.model.RoomAssignment;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.dto.BookingSummaryDTO;
import hotelbooking.model.dto.OutOfOrderBlockDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.dto.RoomUnitDTO;
import hotelbooking.model.enums.BookingStatus;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.exception.RoomNeededForBookingsException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IHotelService;
import hotelbooking.rooms.ifce.IOutOfOrderService;
import hotelbooking.rooms.ifce.IRoomUnitService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

/**
 * Test driver for the IOutOfOrderService service (UC-08). It knows only the interface. Every hotel has the single room 101 and
 * the suites 401, 402 and 403.
 */
public class TestOutOfOrderService extends DatabaseTestDriver {

    private final LocalDate today = LocalDate.now();
    private final LocalDate start = today.plusDays(30);

    private IOutOfOrderService outOfOrderService;
    private IAvailabilityService availabilityService;
    private IHotelService hotelService;
    private IRoomUnitService roomUnitService;

    private HotelManager manager;

    public void setOutOfOrderService(IOutOfOrderService outOfOrderService) {
        this.outOfOrderService = outOfOrderService;
    }

    public void setAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public void setHotelService(IHotelService hotelService) {
        this.hotelService = hotelService;
    }

    public void setRoomUnitService(IRoomUnitService roomUnitService) {
        this.roomUnitService = roomUnitService;
    }

    public void activate() {
        if (outOfOrderService != null) {
            System.out.println("SUCCESS - Got IOutOfOrderService service");
        } else {
            System.out.println("FAIL - could not get IOutOfOrderService service");
            return;
        }

        testCase(1, "blockRoom, a suite for 2 nights, free rooms from the night before to the night after",
                "suites [3, 2, 2, 3], singles [1, 1, 1, 1]", () -> {
            Long hotelId = newHotel();
            block(hotelId, "401", start, start.plusDays(2));
            return "suites " + free(hotelId, RoomType.SUITE, start.minusDays(1), start.plusDays(3))
                    + ", singles " + free(hotelId, RoomType.SINGLE, start.minusDays(1), start.plusDays(3));
        });
        testCase(2, "blockRoom, the last free suite, and then a booking of it",
                "Suite rooms are sold out for these dates. Please choose another room type or other dates.", () -> {
            Long hotelId = newHotel();
            book(hotelId, start, start.plusDays(2), BookingStatus.CONFIRMED, 2);
            block(hotelId, "403", start, start.plusDays(2));
            availabilityService.requireAvailable(hotelId, start, start.plusDays(1), List.of(new RoomSelectionDTO(RoomType.SUITE, 1)));
            return "available";
        });
        testCase(3, "blockRoom, all suites booked on one of the nights", "Room 401 cannot be blocked. No Suite room is free on 1 of "
                + "these nights, the first is " + start.plusDays(5) + ". Affected: the 2nd and 3rd booking. 0 blocks", () -> {
            Long hotelId = newHotel();
            book(hotelId, start, start.plusDays(2), BookingStatus.CONFIRMED, 2);
            Booking second = book(hotelId, start.plusDays(4), start.plusDays(6), BookingStatus.CHECKED_IN, 2);
            Booking third = book(hotelId, start.plusDays(5), start.plusDays(7), BookingStatus.CONFIRMED, 1);
            book(hotelId, start.plusDays(5), start.plusDays(6), BookingStatus.CANCELLED, 1);
            try {
                return block(hotelId, "401", start, start.plusDays(10));
            } catch (RoomNeededForBookingsException e) {
                List<Long> affected = e.getAffectedBookings().stream().map(BookingSummaryDTO::getBookingId).toList();
                return e.getMessage() + " Affected: " + (affected.equals(List.of(second.getId(), third.getId()))
                        ? "the 2nd and 3rd booking" : affected) + ". " + countBlocks(hotelId) + " blocks";
            }
        });
        testCase(4, "blockRoom, 1 suite booked and the 2 others already blocked",
                "Room 403 cannot be blocked. No Suite room is free on 1 of these nights, the first is " + start + ".", () -> {
            Long hotelId = newHotel();
            book(hotelId, start, start.plusDays(1), BookingStatus.CONFIRMED, 1);
            block(hotelId, "401", start, start.plusDays(1));
            block(hotelId, "402", start, start.plusDays(1));
            return block(hotelId, "403", start, start.plusDays(1));
        });

        testCase(5, "blockRoom, a room that is already blocked on the last night",
                "Room 401 is already out of order from " + start + " until " + start.plusDays(3), () -> {
            Long hotelId = newHotel();
            block(hotelId, "401", start, start.plusDays(3));
            return block(hotelId, "401", start.plusDays(2), start.plusDays(5));
        });
        testCase(6, "blockRoom, from the day the room is back in service", "2 blocks", () -> {
            Long hotelId = newHotel();
            block(hotelId, "401", start, start.plusDays(3));
            block(hotelId, "401", start.plusDays(3), start.plusDays(5));
            return countBlocks(hotelId) + " blocks";
        });
        testCase(7, "blockRoom, from today for one night, with a reason of 200 characters", "1 blocks", () -> {
            Long hotelId = newHotel();
            blockWithReason(hotelId, "401", today, today.plusDays(1), "x".repeat(200));
            return countBlocks(hotelId) + " blocks";
        });
        testCase(8, "blockRoom, with a reason of 201 characters", "Use at most 200 characters for the reason", () ->
                blockWithReason(newHotel(), "401", today, today.plusDays(1), "x".repeat(201)));
        testCase(9, "blockRoom, without a reason", "Enter a reason", () ->
                blockWithReason(newHotel(), "401", start, start.plusDays(1), " "));
        testCase(10, "blockRoom, from yesterday", "The out-of-order date cannot be in the past", () ->
                block(newHotel(), "401", today.minusDays(1), start));
        testCase(11, "blockRoom, back in service on the start date", "The back-in-service date must be after the out-of-order date", () ->
                block(newHotel(), "401", start, start));

        testCase(12, "blockRoom, a room with a checked-in guest",
                "Room 401 cannot be blocked. A guest is checked in to this room.", () -> {
            Long hotelId = newHotel();
            checkIn(hotelId, "401");
            return block(hotelId, "401", today, today.plusDays(1));
        });
        testCase(13, "blockRoom, another room, and the room of the guest after check-out", "2 blocks", () -> {
            Long hotelId = newHotel();
            Booking booking = checkIn(hotelId, "401");
            block(hotelId, "402", today, today.plusDays(1));
            booking.setStatus(BookingStatus.CHECKED_OUT);
            block(hotelId, "401", today, today.plusDays(1));
            return countBlocks(hotelId) + " blocks";
        });

        testCase(14, "removeBlock, a block that starts later and one that starts today", "0 blocks, suites [3] and [3]", () -> {
            Long hotelId = newHotel();
            Long later = block(hotelId, "401", start, start.plusDays(3)).getId();
            Long fromToday = block(hotelId, "402", today, today.plusDays(3)).getId();
            remove(hotelId, later);
            remove(hotelId, fromToday);
            return countBlocks(hotelId) + " blocks, suites " + free(hotelId, RoomType.SUITE, today, today.plusDays(1))
                    + " and " + free(hotelId, RoomType.SUITE, start, start.plusDays(1));
        });
        testCase(15, "removeBlock, a block that started 2 days ago, free rooms from then to today", "1 blocks, suites [2, 2, 3], list []", () -> {
            Long hotelId = newHotel();
            remove(hotelId, saveBlock(hotelId, "401", today.minusDays(2), today.plusDays(5)));
            return countBlocks(hotelId) + " blocks, suites " + free(hotelId, RoomType.SUITE, today.minusDays(2), today.plusDays(1))
                    + ", list " + outOfOrderService.findCurrentAndLaterBlocks(hotelId, manager.getId());
        });
        testCase(16, "removeBlock, a block that has ended", "This block has already ended or was removed", () -> {
            Long hotelId = newHotel();
            remove(hotelId, saveBlock(hotelId, "401", today.minusDays(2), today));
            return "removed";
        });

        testCase(17, "findCurrentAndLaterBlocks, one that ended today, a later and a current one", "[402, 401]", () -> {
            Long hotelId = newHotel();
            saveBlock(hotelId, "403", today.minusDays(9), today);
            block(hotelId, "401", start, start.plusDays(1));
            saveBlock(hotelId, "402", today.minusDays(1), today.plusDays(1));
            return outOfOrderService.findCurrentAndLaterBlocks(hotelId, manager.getId()).stream()
                    .map(OutOfOrderBlockDTO::getRoomNumber).toList();
        });
        testCase(18, "blockedUnitIds, 401 for nights 1 and 2, 101 for nights 2 and 3", "night 1 [401], night 3 [101], all nights [101, 401]", () -> {
            Long hotelId = newHotel();
            block(hotelId, "401", start, start.plusDays(2));
            block(hotelId, "101", start.plusDays(1), start.plusDays(3));
            return "night 1 " + blockedRooms(hotelId, start, start.plusDays(1))
                    + ", night 3 " + blockedRooms(hotelId, start.plusDays(2), start.plusDays(3))
                    + ", all nights " + blockedRooms(hotelId, start, start.plusDays(9));
        });

        testCase(19, "blockRoom, removeBlock and findCurrentAndLaterBlocks, hotel of another manager",
                "[Hotel not found, Hotel not found, Hotel not found], 1 blocks", () -> {
            Long hotelId = newHotel();
            Long blockId = block(hotelId, "401", start, start.plusDays(1)).getId();
            Long otherManagerId = newManager().getId();
            List<String> messages = List.of(
                    messageOf(() -> outOfOrderService.blockRoom(hotelId, otherManagerId, unitId(hotelId, "402"), start, start.plusDays(1), "Paint")),
                    messageOf(() -> outOfOrderService.removeBlock(hotelId, otherManagerId, blockId)),
                    messageOf(() -> outOfOrderService.findCurrentAndLaterBlocks(hotelId, otherManagerId)));
            return messages + ", " + countBlocks(hotelId) + " blocks";
        });
        testCase(20, "blockRoom and removeBlock, a room and a block of another hotel, through the own hotel",
                "[This room does not exist, This block has already ended or was removed], 1 blocks", () -> {
            Long otherHotelId = newHotel();
            Long otherBlockId = block(otherHotelId, "401", start, start.plusDays(1)).getId();
            Long otherUnitId = unitId(otherHotelId, "402");
            Long hotelId = newHotel();
            List<String> messages = List.of(
                    messageOf(() -> outOfOrderService.blockRoom(hotelId, manager.getId(), otherUnitId, start, start.plusDays(1), "Paint")),
                    messageOf(() -> remove(hotelId, otherBlockId)));
            return messages + ", " + countBlocks(otherHotelId) + " blocks";
        });
        testCase(21, "deleteHotelById, hotel with a blocked room", "0 blocks", () -> {
            Long hotelId = newHotel();
            block(hotelId, "401", start, start.plusDays(1));
            hotelService.deleteHotelById(hotelId);
            return countBlocks(hotelId) + " blocks";
        });
        testCaseWithoutTransaction(22, "3 customers book a suite while the manager blocks all 3 suites",
                "3 booked or blocked, 3 rejected, 0 left", this::bookAndBlockAtTheSameTime);
        System.out.println("Out-of-order test: finished, the test data is undone");
    }

    private Long newHotel() {
        manager = newManager();
        Long hotelId = hotelService.saveHotel(registration(newName(), 1, 0, 0, 3), manager.getId()).getId();
        flushAndClear();
        return hotelId;
    }

    private Booking book(Long hotelId, LocalDate from, LocalDate to, BookingStatus status, int suites) {
        return book(em, hotelId, newCustomer(), from, to, status, RoomType.SUITE, suites);
    }

    private Booking checkIn(Long hotelId, String roomNumber) {
        Booking booking = book(hotelId, today, today.plusDays(2), BookingStatus.CHECKED_IN, 1);
        em.persist(RoomAssignment.builder().booking(booking).roomUnit(unit(hotelId, roomNumber)).build());
        return booking;
    }

    private OutOfOrderBlockDTO block(Long hotelId, String roomNumber, LocalDate from, LocalDate to) {
        return blockWithReason(hotelId, roomNumber, from, to, "Water leak");
    }

    private OutOfOrderBlockDTO blockWithReason(Long hotelId, String roomNumber, LocalDate from, LocalDate to, String reason) {
        return outOfOrderService.blockRoom(hotelId, manager.getId(), unitId(hotelId, roomNumber), from, to, reason);
    }

    // For a block that started in the past, which the service does not create
    private Long saveBlock(Long hotelId, String roomNumber, LocalDate from, LocalDate to) {
        OutOfOrderBlock block = OutOfOrderBlock.builder().roomUnit(unit(hotelId, roomNumber))
                .startDate(from).endDate(to).reason("Water leak").build();
        em.persist(block);
        return block.getId();
    }

    private void remove(Long hotelId, Long blockId) {
        outOfOrderService.removeBlock(hotelId, manager.getId(), blockId);
    }

    private RoomUnit unit(Long hotelId, String roomNumber) {
        return em.getReference(RoomUnit.class, unitId(hotelId, roomNumber));
    }

    private Long unitId(Long hotelId, String roomNumber) {
        return roomUnitService.findUnits(hotelId).stream()
                .filter(unit -> unit.getRoomNumber().equals(roomNumber)).map(RoomUnitDTO::getId).findFirst().orElseThrow();
    }

    private List<Integer> free(Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return List.copyOf(availabilityService.freeRoomsPerNight(hotelId, roomType, from, to).values());
    }

    private List<String> blockedRooms(Long hotelId, LocalDate from, LocalDate to) {
        var blockedIds = outOfOrderService.blockedUnitIds(hotelId, from, to);
        return roomUnitService.findUnits(hotelId).stream().filter(unit -> blockedIds.contains(unit.getId()))
                .map(RoomUnitDTO::getRoomNumber).toList();
    }

    private Long countBlocks(Long hotelId) {
        flushAndClear();
        return em.createQuery("SELECT COUNT(b) FROM OutOfOrderBlock b WHERE b.roomUnit.hotel.id = :hotelId", Long.class)
                .setParameter("hotelId", hotelId).getSingleResult();
    }

    private String messageOf(Runnable operation) {
        try {
            operation.run();
            return "no error";
        } catch (RuntimeException e) {
            return e.getMessage();
        }
    }

    private Object bookAndBlockAtTheSameTime() {
        return withSavedHotel(hotelService, registration(newName(), 0, 0, 0, 3), hotel -> {
            LocalDate end = start.plusDays(2);
            List<Callable<Boolean>> operations = new ArrayList<>();
            for (RoomUnitDTO suite : roomUnitService.findUnits(hotel.id())) {
                operations.add(() -> bookOneSuite(availabilityService, hotel, start, end));
                operations.add(() -> {
                    try {
                        outOfOrderService.blockRoom(hotel.id(), hotel.managerId(), suite.getId(), start, end, "Water leak");
                        return true;
                    } catch (RoomNeededForBookingsException e) {
                        return false;
                    }
                });
            }
            int succeeded = runAtTheSameTime(operations);
            return succeeded + " booked or blocked, " + (operations.size() - succeeded) + " rejected, "
                    + availabilityService.availableForStay(hotel.id(), RoomType.SUITE, start, end) + " left";
        });
    }

}
