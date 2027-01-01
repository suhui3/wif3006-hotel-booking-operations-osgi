package hotelbooking.rooms.impl;

import hotelbooking.model.enums.RoomType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * White-box test with boundary values: count 0 and 1, and room numbers of 0, 1, 10 and 11 characters.
 */
class RoomNumberingImplTest {

    private final RoomNumberingImpl numbering = new RoomNumberingImpl();

    @Test
    void numbersStartAtRankTimesHundredPlusOne() {
        assertEquals(List.of("101", "102", "103"), numbering.nextNumbers(RoomType.SINGLE, 3, Set.of()));
        assertEquals(List.of("401"), numbering.nextNumbers(RoomType.SUITE, 1, Set.of()));
        assertEquals(List.of(), numbering.nextNumbers(RoomType.DELUXE, 0, Set.of()));
    }

    @Test
    void usedNumbersAreSkipped() {
        assertEquals(List.of("202", "204"), numbering.nextNumbers(RoomType.DOUBLE, 2, Set.of("201", "203")));
    }

    @Test
    void numbersNeverCollideWhenATypeHasMoreThanAHundredRooms() {
        Set<String> used = new HashSet<>();
        for (RoomType type : RoomType.values()) {
            used.addAll(numbering.nextNumbers(type, 250, used));
        }
        assertEquals(1000, used.size());
    }

    @Test
    void validRoomNumbersAreCleanedUp() {
        assertEquals("12A", numbering.normalise(" 12a "));
        assertEquals("1", numbering.normalise("1"));
        assertEquals("1234567890", numbering.normalise("1234567890"));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  ", "1/2", "12345678901"})
    void invalidRoomNumbersAreRejected(String roomNumber) {
        assertThrows(IllegalArgumentException.class, () -> numbering.normalise(roomNumber));
    }

}
