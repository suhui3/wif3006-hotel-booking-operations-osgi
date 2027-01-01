package hotelbooking.rooms.test;

import hotelbooking.model.enums.RoomType;
import hotelbooking.rooms.ifce.IRoomNumbering;

import java.util.Set;
import java.util.function.Supplier;

/**
 * Test driver for the IRoomNumbering service. It knows only the interface.
 * Without the service, this component is not activated and prints nothing: scr:list then shows it as unsatisfied.
 */
public class TestRoomNumbering {

    private IRoomNumbering roomNumbering;

    public void setRoomNumbering(IRoomNumbering roomNumbering) {
        this.roomNumbering = roomNumbering;
    }

    public void activate() {
        if (roomNumbering != null) {
            System.out.println("SUCCESS - Got IRoomNumbering service");
        } else {
            System.out.println("FAIL - could not get IRoomNumbering service");
            return;
        }

        testCase(1, "nextNumbers(DOUBLE, 2, used 201 and 203)", "[202, 204]",
                () -> roomNumbering.nextNumbers(RoomType.DOUBLE, 2, Set.of("201", "203")));
        testCase(2, "nextNumbers(SUITE, 0, none used)", "[]",
                () -> roomNumbering.nextNumbers(RoomType.SUITE, 0, Set.of()));
        testCase(3, "normalise(\" 12a \")", "12A", () -> roomNumbering.normalise(" 12a "));
        testCase(4, "normalise(10 characters)", "1234567890", () -> roomNumbering.normalise("1234567890"));
        testCase(5, "normalise(11 characters)", "rejected", () -> roomNumbering.normalise("12345678901"));
        testCase(6, "normalise(\"\")", "rejected", () -> roomNumbering.normalise(""));
    }

    private void testCase(int number, String call, String expected, Supplier<Object> operation) {
        String actual;
        try {
            actual = String.valueOf(operation.get());
        } catch (IllegalArgumentException e) {
            actual = "rejected";
        }
        System.out.println("Test case " + number + ": " + call + " expected " + expected + ", returned " + actual
                + ": " + (actual.equals(expected) ? "PASS" : "FAIL"));
    }

}
