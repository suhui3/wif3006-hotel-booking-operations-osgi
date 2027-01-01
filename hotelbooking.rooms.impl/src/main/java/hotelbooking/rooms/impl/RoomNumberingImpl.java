package hotelbooking.rooms.impl;

import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IRoomNumbering;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Provides the IRoomNumbering service, see META-INF/component.xml.
 */
public class RoomNumberingImpl implements IRoomNumbering {

    private static final String VALID_NUMBER = "[A-Z0-9-]{1,10}";

    @Override
    public List<String> nextNumbers(RoomType roomType, int count, Set<String> usedNumbers) {
        List<String> numbers = new ArrayList<>();
        for (int next = roomType.getRank() * 100 + 1; numbers.size() < count; next++) {
            String number = String.valueOf(next);
            if (!usedNumbers.contains(number)) {
                numbers.add(number);
            }
        }
        return numbers;
    }

    @Override
    public String normalise(String roomNumber) {
        String number = roomNumber == null ? "" : roomNumber.trim().toUpperCase();
        if (!number.matches(VALID_NUMBER)) {
            throw new IllegalArgumentException("Room number '" + number + "' must be 1 to 10 letters, digits or hyphens");
        }
        return number;
    }

}
