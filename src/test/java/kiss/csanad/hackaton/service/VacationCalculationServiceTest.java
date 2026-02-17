package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.entity.MovedWorkDay;
import kiss.csanad.hackaton.entity.PublicHoliday;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.repository.MovedWorkDayRepository;
import kiss.csanad.hackaton.repository.PublicHolidayRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VacationCalculationServiceTest {

    @Mock
    private PublicHolidayRepository publicHolidayRepository;

    @Mock
    private MovedWorkDayRepository movedWorkDayRepository;

    @InjectMocks
    private VacationCalculationService service;

    private UserProfile createProfile(int birthYear, LocalDate startDate, int children, int disabledChildren) {
        UserProfile profile = new UserProfile();
        profile.setBirthYear(birthYear);
        profile.setStartDate(startDate);
        profile.setChildrenCount(children);
        profile.setDisabledChildrenCount(disabledChildren);
        return profile;
    }

    @ParameterizedTest
    @CsvSource({
            "2005, 2026, 20", // age 21 (<25)
            "2010, 2026, 20", // age 16 (<25)
            "2001, 2026, 21", // age 25 (25-27)
            "1999, 2026, 21", // age 27 (25-27)
            "1998, 2026, 22", // age 28 (28-29)
            "1997, 2026, 22", // age 29 (28-29)
            "1996, 2026, 23", // age 30 (30-31)
            "1995, 2026, 23", // age 31 (30-31)
            "1994, 2026, 24", // age 32 (32-33)
            "1993, 2026, 24", // age 33 (32-33)
            "1992, 2026, 25", // age 34 (34-35)
            "1991, 2026, 25", // age 35 (34-35)
            "1990, 2026, 26", // age 36 (36-37)
            "1989, 2026, 26", // age 37 (36-37)
            "1988, 2026, 27", // age 38 (38-39)
            "1987, 2026, 27", // age 39 (38-39)
            "1986, 2026, 28", // age 40 (40-41)
            "1985, 2026, 28", // age 41 (40-41)
            "1984, 2026, 29", // age 42 (42-43)
            "1983, 2026, 29", // age 43 (42-43)
            "1982, 2026, 29", // age 44 (42-43 but follows 44 logic)
            "1981, 2026, 30", // age 45 (45+)
            "1970, 2026, 30"  // age 56 (45+)
    })
    void testCalculateAgeBasedEntitlement(int birthYear, int year, int expected) {
        assertEquals(expected, service.calculateAgeBasedEntitlement(birthYear, year));
    }

    @Test
    void testCalculateWorkdaysWithPublicHolidaysAndMovedWorkDays() {
        LocalDate start = LocalDate.of(2026, 1, 1);
        LocalDate end = LocalDate.of(2026, 1, 10);
        // 1 (Thu), 2 (Fri), 3 (Sat), 4 (Sun), 5 (Mon), 6 (Tue), 7 (Wed), 8 (Thu), 9 (Fri), 10 (Sat)
        // Weekdays: 1, 2, 5, 6, 7, 8, 9 (7 days)
        // Weekends: 3, 4, 10 (3 days)

        // Mock public holiday on Jan 1st (Thursday)
        PublicHoliday ph = new PublicHoliday();
        ph.setDate(LocalDate.of(2026, 1, 1));
        ph.setName("New Year's Day");
        when(publicHolidayRepository.findByDateBetween(start, end)).thenReturn(List.of(ph));

        // Mock moved work day on Jan 10th (Saturday)
        MovedWorkDay mwd = new MovedWorkDay();
        mwd.setDate(LocalDate.of(2026, 1, 10));
        mwd.setReason("Replacement for something");
        when(movedWorkDayRepository.findByDateBetween(start, end)).thenReturn(List.of(mwd));

        // Calculation:
        // Jan 1: PH -> skip
        // Jan 2: Weekday -> work
        // Jan 3: Sat -> skip
        // Jan 4: Sun -> skip
        // Jan 5: Mon -> work
        // Jan 6: Tue -> work
        // Jan 7: Wed -> work
        // Jan 8: Thu -> work
        // Jan 9: Fri -> work
        // Jan 10: MWD -> work
        // Total: 1 (Jan 2) + 5 (Jan 5-9) + 1 (Jan 10) = 7

        int result = service.calculateWorkdays(start, end, 2026);
        assertEquals(7, result);
    }

    @Test
    void testCalculateWorkdaysAcrossYears() {
        LocalDate start = LocalDate.of(2025, 12, 29);
        LocalDate end = LocalDate.of(2026, 1, 4);
        // Dec 29 (Mon), 30 (Tue), 31 (Wed) -> 2025
        // Jan 1 (Thu), 2 (Fri), 3 (Sat), 4 (Sun) -> 2026

        when(publicHolidayRepository.findByDateBetween(start, end)).thenReturn(List.of());
        when(movedWorkDayRepository.findByDateBetween(start, end)).thenReturn(List.of());

        // For year 2026:
        // Jan 1 (Thu) -> work
        // Jan 2 (Fri) -> work
        // Jan 3 (Sat) -> skip
        // Jan 4 (Sun) -> skip
        // Total = 2

        assertEquals(2, service.calculateWorkdays(start, end, 2026));

        // For year 2025:
        // Dec 29 (Mon) -> work
        // Dec 30 (Tue) -> work
        // Dec 31 (Wed) -> work
        // Total = 3
        assertEquals(3, service.calculateWorkdays(start, end, 2025));
    }

    @Test
    void testCalculateAnnualEntitlementWithChildren() {
        // Age 30 (1996 birth year in 2026) -> 23 days
        // 1 child -> +2 days
        // Total = 25 days
        UserProfile profile = createProfile(1996, LocalDate.of(2020, 1, 1), 1, 0);
        assertEquals(25, service.calculateAnnualEntitlement(profile, 2026));
    }

    @Test
    void testCalculateAnnualEntitlementWithDisabledChildren() {
        // Age 30 (1996 birth year in 2026) -> 23 days
        // 2 children -> +4 days
        // 1 disabled child -> +2 days
        // Total = 29 days
        UserProfile profile = createProfile(1996, LocalDate.of(2020, 1, 1), 2, 1);
        assertEquals(29, service.calculateAnnualEntitlement(profile, 2026));
    }

    @Test
    void testCalculateAnnualEntitlementWithProRating() {
        // Age 30 (1996 birth year in 2026) -> 23 days
        // 0 children -> +0 days
        // Total base = 23 days
        
        // Q1 start (March) -> 100% -> 23 days
        UserProfile q1Profile = createProfile(1996, LocalDate.of(2026, 3, 15), 0, 0);
        assertEquals(23, service.calculateAnnualEntitlement(q1Profile, 2026));

        // Q2 start (May) -> 75% -> 23 * 0.75 = 17.25 -> 17 days
        UserProfile q2Profile = createProfile(1996, LocalDate.of(2026, 5, 10), 0, 0);
        assertEquals(17, service.calculateAnnualEntitlement(q2Profile, 2026));

        // Q3 start (August) -> 50% -> 23 * 0.5 = 11.5 -> 12 days (rounded up)
        UserProfile q3Profile = createProfile(1996, LocalDate.of(2026, 8, 20), 0, 0);
        assertEquals(12, service.calculateAnnualEntitlement(q3Profile, 2026));

        // Q4 start (November) -> 25% -> 23 * 0.25 = 5.75 -> 6 days (rounded up)
        UserProfile q4Profile = createProfile(1996, LocalDate.of(2026, 11, 5), 0, 0);
        assertEquals(6, service.calculateAnnualEntitlement(q4Profile, 2026));
    }

    @Test
    void testCalculateAnnualEntitlementComplexScenario() {
        // Task requirement: mid-year start with 3 children (1 disabled)
        // Let's assume Age 36 (1990 birth year in 2026) -> 26 days
        // 3 children -> +7 days
        // 1 disabled child -> +2 days
        // Total base = 26 + 7 + 2 = 35 days
        // Mid-year start (July - Q3) -> 50% multiplier
        // 35 * 0.5 = 17.5 -> 18 days (rounded up)
        
        UserProfile profile = createProfile(1990, LocalDate.of(2026, 7, 1), 3, 1);
        assertEquals(18, service.calculateAnnualEntitlement(profile, 2026));
    }
}
