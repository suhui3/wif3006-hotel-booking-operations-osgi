package hotelbooking.rooms.ifce;

import hotelbooking.model.enums.RoomType;

import java.util.List;
import java.util.Set;

/**
 * Rules for room numbers.
 */
public interface IRoomNumbering {

    /**
     * Numbers for new rooms, counting up from rank x 100 + 1 (Single 101, Double 201, ...).
     * A number in usedNumbers is skipped, so a type with more than 100 rooms can run into the next hundred.
     */
    List<String> nextNumbers(RoomType roomType, int count, Set<String> usedNumbers);

    /**
     * Room number as it is stored: no spaces around it, and capital letters ("12a" and "12A" are the same room).
     *
     * @throws IllegalArgumentException if it is not 1 to 10 letters, digits or hyphens
     */
    String normalise(String roomNumber);

}
