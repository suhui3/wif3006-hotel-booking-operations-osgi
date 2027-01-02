package hotelbooking.reservation.ifce;

import hotelbooking.model.dto.BillDTO;

public interface IBillService {
    BillDTO generateBill(Long bookingId, String userName, Boolean isManager);

    /**
     * The bill for the front desk of this hotel (UC-18).
     *
     * @throws hotelbooking.model.exception.NotFoundException if the booking is not at this hotel
     */
    BillDTO generateBillForHotel(Long bookingId, Long hotelId);
}
