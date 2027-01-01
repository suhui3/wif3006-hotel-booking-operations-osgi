package hotelbooking.storagetest.bookings.impl;

import hotelbooking.storagetest.data.TestBooking;
import hotelbooking.storagetest.data.TestHotel;
import hotelbooking.storagetest.data.TestPayment;
import hotelbooking.storagetest.ifce.IBookingStore;
import hotelbooking.storagetest.ifce.IHotelStore;

import javax.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;
import java.util.function.Function;

/**
 * The steps and queries. The subclasses differ only in how they get the EntityManager and the transaction.
 */
abstract class BookingStore implements IBookingStore {

    private IHotelStore hotelStore;

    public void bindHotelStore(IHotelStore hotelStore) {
        this.hotelStore = hotelStore;
    }

    /** Joins the running transaction, or starts one. */
    abstract <T> T required(Function<EntityManager, T> work);

    /** Pauses the running transaction and uses its own. */
    abstract <T> T requiresNew(Function<EntityManager, T> work);

    @Override
    public Long confirmBooking(Long hotelId, List<LocalDate> nights, boolean paymentDeclined) {
        return required(em -> {
            hotelStore.requireAvailable(hotelId);
            TestBooking booking = new TestBooking(em.getReference(TestHotel.class, hotelId), "CONFIRMED");
            em.persist(booking);
            if (paymentDeclined) {
                saveDeclinedPayment(hotelId);
                throw new IllegalStateException("The payment was declined");
            }
            hotelStore.saveNightPrices(booking.getId(), nights);
            return booking.getId();
        });
    }

    @Override
    public String cancelAndAskOtherBundle(Long bookingId) {
        return required(em -> {
            em.find(TestBooking.class, bookingId).setStatus("CANCELLED");
            return hotelStore.findBookingStatus(bookingId);
        });
    }

    @Override
    public void checkInThenFail(Long bookingId) {
        required(em -> {
            TestBooking booking = em.find(TestBooking.class, bookingId);
            booking.setStatus("CHECKED_IN");
            saveDeclinedPayment(booking.getHotel().getId());
            throw new IllegalStateException("The payment was declined");
        });
    }

    @Override
    public void declineInTwoStepsThenFail(Long hotelId) {
        required(outer -> {
            requiresNew(em -> {
                TestPayment payment = new TestPayment(hotelId, "STARTED");
                em.persist(payment);
                payment.setStatus("DECLINED");
                return null;
            });
            throw new IllegalStateException("The payment was declined");
        });
    }

    @Override
    public long countBookings(Long hotelId) {
        return count("SELECT COUNT(b) FROM TestBooking b WHERE b.hotel.id = :id", hotelId);
    }

    @Override
    public long countDeclinedPayments(Long hotelId) {
        return count("SELECT COUNT(p) FROM TestPayment p WHERE p.hotelId = :id AND p.status = 'DECLINED'", hotelId);
    }

    private void saveDeclinedPayment(Long hotelId) {
        requiresNew(em -> {
            em.persist(new TestPayment(hotelId, "DECLINED"));
            return null;
        });
    }

    private long count(String query, Long hotelId) {
        return required(em -> em.createQuery(query, Long.class).setParameter("id", hotelId).getSingleResult());
    }

}
