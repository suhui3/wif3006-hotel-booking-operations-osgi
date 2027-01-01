package hotelbooking.storagetest.hotels.impl;

import hotelbooking.storagetest.data.TestBooking;
import hotelbooking.storagetest.data.TestHotel;
import hotelbooking.storagetest.data.TestNightPrice;
import hotelbooking.storagetest.ifce.IHotelStore;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * The queries. The subclasses differ only in how they get the EntityManager and the transaction.
 */
abstract class HotelStore implements IHotelStore {

    /** Joins the running transaction, or starts one. */
    abstract <T> T required(Function<EntityManager, T> work);

    /** Joins the running transaction, or fails if there is none. */
    abstract <T> T mandatory(Function<EntityManager, T> work);

    @Override
    public Long createHotel(int rooms) {
        return required(em -> {
            TestHotel hotel = new TestHotel(rooms);
            em.persist(hotel);
            return hotel.getId();
        });
    }

    @Override
    public void requireAvailable(Long hotelId) {
        mandatory(em -> {
            TestHotel hotel = em.find(TestHotel.class, hotelId, LockModeType.PESSIMISTIC_WRITE);
            long booked = em.createQuery("SELECT COUNT(b) FROM TestBooking b WHERE b.hotel.id = :id AND b.status <> 'CANCELLED'",
                    Long.class).setParameter("id", hotelId).getSingleResult();
            if (booked >= hotel.getRooms()) {
                throw new IllegalStateException("The hotel is full");
            }
            return null;
        });
    }

    @Override
    public void saveNightPrices(Long bookingId, List<LocalDate> nights) {
        mandatory(em -> {
            TestBooking booking = em.getReference(TestBooking.class, bookingId);
            nights.forEach(night -> em.persist(new TestNightPrice(booking, night)));
            return null;
        });
    }

    @Override
    public long countNightPrices(Long hotelId) {
        return required(em -> em.createQuery("SELECT COUNT(p) FROM TestNightPrice p WHERE p.booking.hotel.id = :id", Long.class)
                .setParameter("id", hotelId).getSingleResult());
    }

    @Override
    public String findBookingStatus(Long bookingId) {
        return required(em -> em.find(TestBooking.class, bookingId).getStatus());
    }

}
