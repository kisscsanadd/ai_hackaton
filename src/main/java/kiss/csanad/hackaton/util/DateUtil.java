package kiss.csanad.hackaton.util;

import java.time.DayOfWeek;
import java.time.LocalDate;

public class DateUtil {

    private DateUtil() {
        // Utility class
    }

    public static boolean isWeekend(LocalDate date) {
        DayOfWeek day = date.getDayOfWeek();
        return day == DayOfWeek.SATURDAY || day == DayOfWeek.SUNDAY;
    }

    public static int getQuarter(LocalDate date) {
        return (date.getMonthValue() - 1) / 3 + 1;
    }

    public static double getProRatingMultiplier(int quarter) {
        return switch (quarter) {
            case 1 -> 1.0;
            case 2 -> 0.75;
            case 3 -> 0.5;
            case 4 -> 0.25;
            default -> throw new IllegalArgumentException("Invalid quarter: " + quarter);
        };
    }
}
