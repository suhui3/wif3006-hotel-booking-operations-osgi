package hotelbooking.rooms.ifce;

public interface IHotelManagerService {

    /**
     * The id of the hotel manager with this user account. Services that check the owner of a hotel need it.
     *
     * @throws hotelbooking.model.exception.NotFoundException if the user is not a hotel manager
     */
    Long findManagerIdByUserId(Long userId);

}
