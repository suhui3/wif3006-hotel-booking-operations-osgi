package hotelbooking.rooms.client;

import hotelbooking.model.dto.RoomSelectionDTO;
import hotelbooking.model.enums.RoomType;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Reads the values that are typed after a command. The messages can be shown to the user.
 */
final class CommandInput {

    private CommandInput() {
    }

    static RoomType roomType(String text) {
        try {
            return RoomType.valueOf(text.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("There is no room type " + text + ". Use SINGLE, DOUBLE, DELUXE or SUITE");
        }
    }

    static LocalDate date(String text) {
        try {
            return LocalDate.parse(text);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Enter a date as YYYY-MM-DD, for example 2027-01-15");
        }
    }

    static LocalDate checkinDate(String text) {
        LocalDate date = date(text);
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Check-in date cannot be in the past");
        }
        return date;
    }

    static YearMonth month(String text) {
        try {
            return YearMonth.parse(text);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Enter the month as YYYY-MM, for example 2027-01");
        }
    }

    static int count(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(text + " is not a number of rooms");
        }
    }

    /**
     * @param text type:rooms, for example DOUBLE:2
     */
    static RoomSelectionDTO selection(String text) {
        String[] parts = text.split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Enter each room type as type:rooms, for example DOUBLE:2");
        }
        return new RoomSelectionDTO(roomType(parts[0]), count(parts[1]));
    }

    static double price(String text) {
        try {
            double price = Double.parseDouble(text);
            if (Double.isFinite(price)) {
                return price;
            }
        } catch (NumberFormatException e) {
            // The message below
        }
        throw new IllegalArgumentException(text + " is not a price");
    }

    static BigDecimal percent(String text) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(text + " is not a percentage. Enter for example 20 or 12.5");
        }
    }

}
