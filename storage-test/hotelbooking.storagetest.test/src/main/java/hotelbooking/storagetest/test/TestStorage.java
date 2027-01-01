package hotelbooking.storagetest.test;

import hotelbooking.storagetest.ifce.IBookingStore;
import hotelbooking.storagetest.ifce.IHotelStore;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Test driver for the storage test. component.xml starts it once for each way to store data.
 */
public class TestStorage {

    private static final LocalDate NIGHT = LocalDate.of(2027, 1, 15);
    private static final List<LocalDate> TWO_NIGHTS = List.of(NIGHT, NIGHT.plusDays(1));
    private static final List<LocalDate> SAME_NIGHT_TWICE = List.of(NIGHT, NIGHT);

    private IHotelStore hotelStore;
    private IBookingStore bookingStore;
    private String storage;

    public void setHotelStore(IHotelStore hotelStore) {
        this.hotelStore = hotelStore;
    }

    public void setBookingStore(IBookingStore bookingStore) {
        this.bookingStore = bookingStore;
    }

    public void activate(Map<String, Object> properties) {
        storage = (String) properties.get("storage");
        System.out.println("SUCCESS - Got IHotelStore and IBookingStore (" + storage + ")");

        testCase(1, "booking and night prices are saved together", "1 booking, 2 prices", () -> {
            Long hotel = hotelStore.createHotel(1);
            bookingStore.confirmBooking(hotel, TWO_NIGHTS, false);
            return saved(hotel);
        });
        testCase(2, "the second bundle fails, so both writes are undone", "0 booking, 0 prices", () -> {
            Long hotel = hotelStore.createHotel(1);
            expectError(() -> bookingStore.confirmBooking(hotel, SAME_NIGHT_TWICE, false));
            return saved(hotel);
        });
        testCase(3, "a declined payment stays, the booking is undone", "0 booking, 0 prices, 1 declined", () -> {
            Long hotel = hotelStore.createHotel(1);
            expectError(() -> bookingStore.confirmBooking(hotel, TWO_NIGHTS, true));
            return saved(hotel) + ", " + bookingStore.countDeclinedPayments(hotel) + " declined";
        });
        testCase(4, "night prices without a running transaction are refused", "refused, 2 prices", () -> {
            Long hotel = hotelStore.createHotel(1);
            Long booking = bookingStore.confirmBooking(hotel, TWO_NIGHTS, false);
            expectError(() -> {
                hotelStore.saveNightPrices(booking, List.of(NIGHT.plusDays(5)));
                return null;
            });
            return "refused, " + hotelStore.countNightPrices(hotel) + " prices";
        });
        testCase(5, "8 customers book the last room at the same moment", "1 booking, 2 prices", () -> {
            Long hotel = hotelStore.createHotel(1);
            bookAtTheSameMoment(hotel, 8);
            return saved(hotel);
        });
        testCase(6, "the other bundle sees a change before it is committed", "CANCELLED", () -> {
            Long hotel = hotelStore.createHotel(1);
            return bookingStore.cancelAndAskOtherBundle(bookingStore.confirmBooking(hotel, TWO_NIGHTS, false));
        });
        testCase(7, "a separate transaction does not save unfinished changes", "CONFIRMED, 1 declined", () -> {
            Long hotel = hotelStore.createHotel(1);
            Long booking = bookingStore.confirmBooking(hotel, TWO_NIGHTS, false);
            expectError(() -> {
                bookingStore.checkInThenFail(booking);
                return null;
            });
            return hotelStore.findBookingStatus(booking) + ", " + bookingStore.countDeclinedPayments(hotel) + " declined";
        });
        testCase(8, "a separate transaction saves an update, not only an insert", "1 declined", () -> {
            Long hotel = hotelStore.createHotel(1);
            expectError(() -> {
                bookingStore.declineInTwoStepsThenFail(hotel);
                return null;
            });
            return bookingStore.countDeclinedPayments(hotel) + " declined";
        });
    }

    private String saved(Long hotel) {
        return bookingStore.countBookings(hotel) + " booking, " + hotelStore.countNightPrices(hotel) + " prices";
    }

    private void bookAtTheSameMoment(Long hotel, int customers) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(customers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < customers; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    bookingStore.confirmBooking(hotel, TWO_NIGHTS, false);
                    return true;
                } catch (IllegalStateException e) {
                    if ("The hotel is full".equals(e.getMessage())) {
                        return false;
                    }
                    throw e;
                }
            }));
        }
        start.countDown();
        try {
            // get() passes on any error other than "The hotel is full", such as a lock timeout
            for (Future<Boolean> result : results) {
                result.get();
            }
        } finally {
            pool.shutdown();
        }
    }

    private static void expectError(Callable<?> action) {
        try {
            action.call();
        } catch (Exception e) {
            return;
        }
        throw new AssertionError("no error");
    }

    private void testCase(int number, String name, String expected, Callable<String> test) {
        long start = System.currentTimeMillis();
        String actual;
        try {
            actual = test.call();
        } catch (Exception | AssertionError e) {
            actual = e.toString();
        }
        System.out.println("[" + storage + "] Test case " + number + ": " + name + ". Expected " + expected
                + ", got " + actual + ": " + (actual.equals(expected) ? "PASS" : "FAIL")
                + " (" + (System.currentTimeMillis() - start) + " ms)");
    }

}
