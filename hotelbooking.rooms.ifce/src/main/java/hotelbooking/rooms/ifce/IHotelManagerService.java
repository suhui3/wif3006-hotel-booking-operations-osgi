package hotelbooking.rooms.ifce;

import hotelbooking.model.HotelManager;
import hotelbooking.model.User;

public interface IHotelManagerService {

    HotelManager findByUser(User user);

}
