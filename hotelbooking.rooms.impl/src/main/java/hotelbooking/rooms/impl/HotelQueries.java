package hotelbooking.rooms.impl;

import hotelbooking.model.Hotel;
import hotelbooking.model.exception.NotFoundException;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import java.util.List;

/**
 * Hotel queries that several services of this bundle need. They run in the transaction of the caller.
 */
final class HotelQueries {

    private HotelQueries() {
    }

    static Hotel requireHotel(EntityManager em, Long hotelId) {
        Hotel hotel = em.find(Hotel.class, hotelId);
        if (hotel == null) {
            throw new NotFoundException("Hotel not found");
        }
        return hotel;
    }

    /**
     * Gives the same error for another manager's hotel as for a hotel that does not exist.
     */
    static Hotel requireHotelOfManager(EntityManager em, Long hotelId, Long managerId) {
        Hotel hotel = requireHotel(em, hotelId);
        if (!hotel.getHotelManager().getId().equals(managerId)) {
            throw new NotFoundException("Hotel not found");
        }
        return hotel;
    }

    /**
     * Locks the hotel row until the transaction ends. Used for the final check when a booking is made.
     */
    static Hotel lockHotel(EntityManager em, Long hotelId) {
        List<Hotel> hotels = em.createQuery("SELECT h FROM Hotel h WHERE h.id = :id", Hotel.class)
                .setParameter("id", hotelId)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultList();
        if (hotels.isEmpty()) {
            throw new NotFoundException("Hotel not found");
        }
        return hotels.get(0);
    }

}
