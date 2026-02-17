package kiss.csanad.hackaton.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class DateUtilTest {

    @Test
    void testIsWeekend() {
        assertTrue(DateUtil.isWeekend(LocalDate.of(2026, 2, 7))); // Saturday
        assertTrue(DateUtil.isWeekend(LocalDate.of(2026, 2, 8))); // Sunday
        assertFalse(DateUtil.isWeekend(LocalDate.of(2026, 2, 6))); // Friday
        assertFalse(DateUtil.isWeekend(LocalDate.of(2026, 2, 9))); // Monday
    }

    @ParameterizedTest
    @CsvSource({
        "2026-01-01, 1",
        "2026-03-31, 1",
        "2026-04-01, 2",
        "2026-06-30, 2",
        "2026-07-01, 3",
        "2026-09-30, 3",
        "2026-10-01, 4",
        "2026-12-31, 4"
    })
    void testGetQuarter(String dateStr, int expectedQuarter) {
        assertEquals(expectedQuarter, DateUtil.getQuarter(LocalDate.parse(dateStr)));
    }

    @ParameterizedTest
    @CsvSource({
        "1, 1.0",
        "2, 0.75",
        "3, 0.5",
        "4, 0.25"
    })
    void testGetProRatingMultiplier(int quarter, double expectedMultiplier) {
        assertEquals(expectedMultiplier, DateUtil.getProRatingMultiplier(quarter));
    }

    @Test
    void testGetProRatingMultiplierInvalid() {
        assertThrows(IllegalArgumentException.class, () -> DateUtil.getProRatingMultiplier(0));
        assertThrows(IllegalArgumentException.class, () -> DateUtil.getProRatingMultiplier(5));
    }
}
