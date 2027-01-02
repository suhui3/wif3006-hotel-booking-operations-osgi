package hotelbooking.rooms.impl;

import hotelbooking.bookingdata.ifce.IBookingQueryService;
import hotelbooking.model.OutOfOrderBlock;
import hotelbooking.model.RoomUnit;
import hotelbooking.model.dto.OutOfOrderBlockDTO;
import hotelbooking.model.exception.RoomNeededForBookingsException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import hotelbooking.rooms.ifce.IOutOfOrderService;
import org.apache.aries.jpa.template.JpaTemplate;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Provides the IOutOfOrderService service (UC-08), see META-INF/component.xml.
 */
public class OutOfOrderServiceImpl implements IOutOfOrderService {

    private final OutOfOrderRules outOfOrderRules = new OutOfOrderRules();

    private JpaTemplate jpaTemplate;
    private IAvailabilityService availabilityService;
    private IBookingQueryService bookingQueryService;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindAvailabilityService(IAvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    public void bindBookingQueryService(IBookingQueryService bookingQueryService) {
        this.bookingQueryService = bookingQueryService;
    }

    @Override
    public OutOfOrderBlockDTO blockRoom(Long hotelId, Long managerId, Long unitId, LocalDate startDate, LocalDate endDate, String reason) {
        return jpaTemplate.txExpr(em -> {
            // Must be the first query of the transaction (see IAvailabilityService.requireAvailable)
            HotelQueries.lockHotelOfManager(em, hotelId, managerId);

            RoomUnit unit = findUnit(em, unitId, hotelId);
            outOfOrderRules.checkNewBlock(startDate, endDate, reason, LocalDate.now(), OutOfOrderQueries.findBlocksOfUnit(em, unitId));
            if (bookingQueryService.isRoomOccupied(unitId)) {
                throw new IllegalArgumentException("Room " + unit.getRoomNumber() + " cannot be blocked. A guest is checked in to this room.");
            }
            requireSpareRoom(hotelId, unit, startDate, endDate);

            OutOfOrderBlock block = OutOfOrderBlock.builder()
                    .roomUnit(unit).startDate(startDate).endDate(endDate).reason(reason.strip()).build();
            em.persist(block);
            return new OutOfOrderBlockDTO(block.getId(), unit.getId(), unit.getRoomNumber(), unit.getRoomType(),
                    block.getStartDate(), block.getEndDate(), block.getReason());
        });
    }

    @Override
    public void removeBlock(Long hotelId, Long managerId, Long blockId) {
        jpaTemplate.tx(em -> {
            HotelQueries.lockHotelOfManager(em, hotelId, managerId);
            LocalDate today = LocalDate.now();

            OutOfOrderBlock block = em.createQuery("SELECT b FROM OutOfOrderBlock b " +
                            "WHERE b.id = :id AND b.roomUnit.hotel.id = :hotelId AND b.endDate > :today", OutOfOrderBlock.class)
                    .setParameter("id", blockId)
                    .setParameter("hotelId", hotelId)
                    .setParameter("today", today)
                    .getResultList().stream().findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("This block has already ended or was removed"));

            if (block.getStartDate().isBefore(today)) {
                block.setEndDate(today);
            } else {
                em.remove(block);
            }
        });
    }

    @Override
    public List<OutOfOrderBlockDTO> findCurrentAndLaterBlocks(Long hotelId, Long managerId) {
        return jpaTemplate.txExpr(em -> {
            HotelQueries.requireHotelOfManager(em, hotelId, managerId);
            return OutOfOrderQueries.findCurrentAndLaterBlocks(em, hotelId, LocalDate.now());
        });
    }

    @Override
    public Set<Long> blockedUnitIds(Long hotelId, LocalDate from, LocalDate to) {
        return jpaTemplate.txExpr(em -> OutOfOrderQueries.findBlockedUnitIds(em, hotelId, from, to));
    }

    private RoomUnit findUnit(EntityManager em, Long unitId, Long hotelId) {
        return em.createQuery("SELECT u FROM RoomUnit u WHERE u.id = :id AND u.hotel.id = :hotelId", RoomUnit.class)
                .setParameter("id", unitId)
                .setParameter("hotelId", hotelId)
                .getResultList().stream().findFirst()
                .orElseThrow(() -> new IllegalArgumentException("This room does not exist"));
    }

    // The room can only be blocked if a room of its type is free on every night
    private void requireSpareRoom(Long hotelId, RoomUnit unit, LocalDate startDate, LocalDate endDate) {
        Map<LocalDate, Integer> freeRooms = availabilityService.freeRoomsPerNight(hotelId, unit.getRoomType(), startDate, endDate);
        List<LocalDate> fullNights = freeRooms.keySet().stream().filter(night -> freeRooms.get(night) == 0).sorted().toList();
        if (fullNights.isEmpty()) {
            return;
        }
        throw new RoomNeededForBookingsException("Room " + unit.getRoomNumber() + " cannot be blocked. No "
                + unit.getRoomType().getDisplayName() + " room is free on " + fullNights.size() + " of these nights, the first is "
                + fullNights.get(0) + ".",
                outOfOrderRules.bookingsOnNights(
                        bookingQueryService.bookingsHoldingRooms(hotelId, unit.getRoomType(), startDate, endDate), fullNights));
    }

}
