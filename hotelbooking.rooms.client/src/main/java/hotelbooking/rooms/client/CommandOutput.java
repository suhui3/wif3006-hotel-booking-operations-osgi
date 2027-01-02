package hotelbooking.rooms.client;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Shows dates and amounts in the same way in every command.
 */
final class CommandOutput {

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.ENGLISH);

    private CommandOutput() {
    }

    static String day(LocalDate date) {
        return DAY.format(date);
    }

    /**
     * @param amount a double or a BigDecimal
     */
    static String money(Number amount) {
        return String.format(Locale.ENGLISH, "$%,.2f", amount);
    }

}
