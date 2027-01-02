package hotelbooking.rooms.impl;

import hotelbooking.bookingdata.ifce.IBookingQueryService;
import hotelbooking.model.dto.MonthlyAvailabilityDTO;
import hotelbooking.model.dto.OutOfOrderBlockDTO;
import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.enums.RoomType;
import hotelbooking.model.exception.RoomsUnavailableException;
import hotelbooking.rooms.ifce.IAvailabilityService;
import org.apache.aries.jpa.template.JpaTemplate;
import org.apache.aries.jpa.template.TransactionType;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Provides the IAvailabilityService service (UC-06), see META-INF/component.xml.
 */
public class AvailabilityServiceImpl implements IAvailabilityService {

    private final AvailabilityCalculator availabilityCalculator = new AvailabilityCalculator();
    private final OutOfOrderRules outOfOrderRules = new OutOfOrderRules();

    private JpaTemplate jpaTemplate;
    private IBookingQueryService bookingQueryService;

    public void bindJpaTemplate(JpaTemplate jpaTemplate) {
        this.jpaTemplate = jpaTemplate;
    }

    public void bindBookingQueryService(IBookingQueryService bookingQueryService) {
        this.bookingQueryService = bookingQueryService;
    }

    @Override
    public int availableUnits(Long hotelId, RoomType roomType, LocalDate night) {
        return availableForStay(hotelId, roomType, night, night.plusDays(1));
    }

    @Override
    public int availableForStay(Long hotelId, RoomType roomType, LocalDate checkinDate, LocalDate checkoutDate) {
        if (!checkoutDate.isAfter(checkinDate)) {
            throw new IllegalArgumentException("Check-out date must be after check-in date");
        }
        return availabilityCalculator.freeRoomsForStay(freeRoomsPerNight(hotelId, roomType, checkinDate, checkoutDate));
    }

    @Override
    public Map<LocalDate, Integer> freeRoomsPerNight(Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return jpaTemplate.txExpr(em ->
                freeRoomsPerNight(em, hotelId, roomType, countNumberedRooms(em, hotelId, roomType), from, to));
    }

    @Override
    public MonthlyAvailabilityDTO monthlyAvailability(Long hotelId, Long managerId, YearMonth month) {
        return jpaTemplate.txExpr(em -> {
            HotelQueries.requireHotelOfManager(em, hotelId, managerId);

            LocalDate from = month.atDay(1);
            LocalDate to = month.plusMonths(1).atDay(1);
            List<MonthlyAvailabilityDTO.Row> rows = new ArrayList<>();
            for (RoomType roomType : RoomType.values()) {
                int numberedRooms = countNumberedRooms(em, hotelId, roomType);
                if (numberedRooms > 0) {
                    rows.add(new MonthlyAvailabilityDTO.Row(roomType, numberedRooms,
                            List.copyOf(freeRoomsPerNight(em, hotelId, roomType, numberedRooms, from, to).values())));
                }
            }
            return new MonthlyAvailabilityDTO(month, from.datesUntil(to).toList(), rows);
        });
    }

    // Mandatory: without a transaction of the caller, the lock would end before the booking is saved
    @Override
    public void requireAvailable(Long hotelId, LocalDate checkinDate, LocalDate checkoutDate, List<RoomSelectionDTO> roomSelections) {
        jpaTemplate.tx(TransactionType.Mandatory, em -> {
            HotelQueries.lockHotel(em, hotelId);

            // Add up the selections first, in case the same room type was sent twice
            Map<RoomType, Long> requestedRooms = roomSelections.stream()
                    .filter(selection -> selection.getCount() > 0)
                    .collect(Collectors.groupingBy(RoomSelectionDTO::getRoomType, TreeMap::new,
                            Collectors.summingLong(RoomSelectionDTO::getCount)));

            requestedRooms.forEach((roomType, requested) -> {
                int available = availableForStay(hotelId, roomType, checkinDate, checkoutDate);
                if (requested > available) {
                    throw new RoomsUnavailableException(available == 0
                            ? roomType.getDisplayName() + " rooms are sold out for these dates. Please choose another room type or other dates."
                            : "Only " + available + " " + roomType.getDisplayName() + " room(s) left for these dates. Please choose again.");
                }
            });
        });
    }

    private Map<LocalDate, Integer> freeRoomsPerNight(EntityManager em, Long hotelId, RoomType roomType, int numberedRooms,
                                                      LocalDate from, LocalDate to) {
        return availabilityCalculator.freeRoomsPerNight(numberedRooms,
                outOfOrderRules.outOfOrderPerNight(findOverlappingBlocks(em, hotelId, roomType, from, to), from, to),
                bookingQueryService.bookedRoomsPerNight(hotelId, roomType, from, to));
    }

    private int countNumberedRooms(EntityManager em, Long hotelId, RoomType roomType) {
        return em.createQuery("SELECT COUNT(u) FROM RoomUnit u WHERE u.hotel.id = :hotelId AND u.roomType = :roomType", Long.class)
                .setParameter("hotelId", hotelId)
                .setParameter("roomType", roomType)
                .getSingleResult().intValue();
    }

    // The "to" date is not included, like a check-out date
    private List<OutOfOrderBlockDTO> findOverlappingBlocks(EntityManager em, Long hotelId, RoomType roomType, LocalDate from, LocalDate to) {
        return em.createQuery("SELECT new hotelbooking.model.dto.OutOfOrderBlockDTO(" +
                        "b.id, u.id, u.roomNumber, u.roomType, b.startDate, b.endDate, b.reason) " +
                        "FROM OutOfOrderBlock b JOIN b.roomUnit u " +
                        "WHERE u.hotel.id = :hotelId AND u.roomType = :roomType AND b.startDate < :to AND b.endDate > :from",
                        OutOfOrderBlockDTO.class)
                .setParameter("hotelId", hotelId)
                .setParameter("roomType", roomType)
                .setParameter("from", from)
                .setParameter("to", to)
                .getResultList();
    }

}
