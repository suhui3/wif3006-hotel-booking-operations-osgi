package hotelbooking.frontdesk.ifce;

/**
 * Tells which hotel a Hotel Staff account works at. Modules 4 and 5 use it to limit staff to their own hotel.
 */
public interface IStaffService {

    /**
     * @param userId the id of the user account, not of the staff record
     * @throws hotelbooking.model.exception.NotFoundException if the user is not assigned to a hotel as staff
     */
    Long findHotelIdByUserId(Long userId);

    /**
     * The id of the staff record, for example to save who handled a service request (UC-24).
     *
     * @param userId the id of the user account
     * @throws hotelbooking.model.exception.NotFoundException if the user is not assigned to a hotel as staff
     */
    Long findStaffIdByUserId(Long userId);

}
