package hotelbooking.rooms.client;

import hotelbooking.model.dto.NightPriceDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Shows dates, amounts and prices per night in the same way in every command.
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

    /**
     * An amount that is added or taken off, for example + $32.00 or - $32.00.
     */
    static String signedMoney(BigDecimal amount) {
        String sign = switch (amount.signum()) {
            case 0 -> "";
            case 1 -> "+ ";
            default -> "- ";
        };
        return sign + money(amount.abs());
    }

    static void printNightPrices(List<NightPriceDTO> lines, BigDecimal total) {
        System.out.printf("%-16s %-12s %12s %22s %14s%n", "Night", "Rooms", "Base price", "Surcharge or discount", "Amount");
        for (NightPriceDTO line : lines) {
            System.out.printf("%-16s %-12s %12s %22s %14s%n", day(line.getNight()),
                    line.getQuantity() + " x " + line.getRoomType().getDisplayName(), money(line.getBaseRate()),
                    line.getAdjustment().signum() == 0 ? "-" : signedMoney(line.getAdjustment()), money(line.getAmount()));
        }
        System.out.printf("%-65s %14s%n", "Total", money(total));
    }

}
