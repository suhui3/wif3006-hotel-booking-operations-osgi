package hotelbooking.rooms.impl;

import hotelbooking.model.dto.OutOfOrderBlockDTO;
import hotelbooking.model.enums.RoomType;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Queries for the out-of-order blocks. They run in the transaction of the caller. The "to" date of a query is not included,
 * like a check-out date.
 */
final class OutOfOrderQueries {

    private static final String SELECT_DTO = "SELECT new hotelbooking.model.dto.OutOfOrderBlockDTO(" +
            "b.id, u.id, u.roomNumber, u.roomType, b.startDate, b.endDate, b.reason) " +
            "FROM OutOfOrderBlock b JOIN b.roomUnit u ";

    private OutOfOrderQueries() {
    }

    static List<OutOfOrderBlockDTO> findOverlappingBlocks(EntityManager em, Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return em.createQuery(SELECT_DTO + "WHERE u.hotel.id = :hotelId AND u.roomType = :roomType " +
                        "AND b.startDate < :to AND b.endDate > :from", OutOfOrderBlockDTO.class)
                .setParameter("hotelId", hotelId)
                .setParameter("roomType", roomType)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

    static List<OutOfOrderBlockDTO> findBlocksOfUnit(EntityManager em, Long unitId) {
        return em.createQuery(SELECT_DTO + "WHERE u.id = :unitId", OutOfOrderBlockDTO.class)
                .setParameter("unitId", unitId)
                .getResultList();
    }

    static List<OutOfOrderBlockDTO> findCurrentAndLaterBlocks(EntityManager em, Long hotelId, LocalDate today) {
        return em.createQuery(SELECT_DTO + "WHERE u.hotel.id = :hotelId AND b.endDate > :today ORDER BY b.startDate, b.id",
                        OutOfOrderBlockDTO.class)
                .setParameter("hotelId", hotelId)
                .setParameter("today", today)
                .getResultList();
    }

    static Set<Long> findBlockedUnitIds(EntityManager em, Long hotelId, LocalDate from, LocalDate to) {
        return new HashSet<>(em.createQuery("SELECT b.roomUnit.id FROM OutOfOrderBlock b " +
                        "WHERE b.roomUnit.hotel.id = :hotelId AND b.startDate < :to AND b.endDate > :from", Long.class)
                .setParameter("hotelId", hotelId)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList());
    }

}
