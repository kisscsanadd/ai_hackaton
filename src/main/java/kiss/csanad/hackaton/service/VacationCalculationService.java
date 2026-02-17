package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.entity.PublicHoliday;
import kiss.csanad.hackaton.entity.MovedWorkDay;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.repository.PublicHolidayRepository;
import kiss.csanad.hackaton.repository.MovedWorkDayRepository;
import kiss.csanad.hackaton.util.DateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Month;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
class VacationCalculationService {

    private final PublicHolidayRepository publicHolidayRepository;
    private final MovedWorkDayRepository movedWorkDayRepository;

    public VacationCalculationService(PublicHolidayRepository publicHolidayRepository,
                                      MovedWorkDayRepository movedWorkDayRepository) {
        this.publicHolidayRepository = publicHolidayRepository;
        this.movedWorkDayRepository = movedWorkDayRepository;
    }

    public int calculateWorkdays(LocalDate start, LocalDate end, int year) {
        Set<LocalDate> publicHolidays = publicHolidayRepository.findByDateBetween(start, end)
                .stream()
                .map(PublicHoliday::getDate)
                .collect(Collectors.toSet());

        Set<LocalDate> movedWorkDays = movedWorkDayRepository.findByDateBetween(start, end)
                .stream()
                .map(MovedWorkDay::getDate)
                .collect(Collectors.toSet());

        int workDays = 0;
        LocalDate current = start;
        while (!current.isAfter(end)) {
            if (current.getYear() == year) {
                boolean isWeekend = DateUtil.isWeekend(current);
                boolean isPublicHoliday = publicHolidays.contains(current);
                boolean isMovedWorkDay = movedWorkDays.contains(current);

                if (isMovedWorkDay) {
                    workDays++;
                } else if (!isWeekend && !isPublicHoliday) {
                    workDays++;
                }
            }
            current = current.plusDays(1);
        }
        return workDays;
    }

    int calculateAnnualEntitlement(UserProfile profile, int year) {
        int ageBased = calculateAgeBasedEntitlement(profile.getBirthYear(), year);
        int childBonus = calculateChildBonus(profile.getChildrenCount(), profile.getDisabledChildrenCount());

        double proRatingMultiplier = calculateProRatingMultiplier(profile.getStartDate(), year);

        return (int) Math.round((ageBased + childBonus) * proRatingMultiplier);
    }

    private int calculateChildBonus(int numberOfChildren, int childrenWithDisability) {
        int bonus = 0;
        if (numberOfChildren == 1) {
            bonus = 2;
        } else if (numberOfChildren == 2) {
            bonus = 4;
        } else if (numberOfChildren >= 3) {
            bonus = 7;
        }

        bonus += childrenWithDisability * 2;
        return bonus;
    }

    private double calculateProRatingMultiplier(java.time.LocalDate startDate, int year) {
        if (startDate == null || startDate.getYear() < year) {
            return 1.0;
        }
        if (startDate.getYear() > year) {
            return 0.0;
        }

        Month month = startDate.getMonth();
        if (month.getValue() <= 3) {
            return 1.0;
        } else if (month.getValue() <= 6) {
            return 0.75;
        } else if (month.getValue() <= 9) {
            return 0.5;
        } else {
            return 0.25;
        }
    }

    int calculateAgeBasedEntitlement(int birthYear, int year) {
        int age = year - birthYear;

        if (age < 25) {
            return 20;
        } else if (age <= 27) {
            return 21;
        } else if (age <= 29) {
            return 22;
        } else if (age <= 31) {
            return 23;
        } else if (age <= 33) {
            return 24;
        } else if (age <= 35) {
            return 25;
        } else if (age <= 37) {
            return 26;
        } else if (age <= 39) {
            return 27;
        } else if (age <= 41) {
            return 28;
        } else if (age <= 44) {
            return 29;
        } else {
            return 30;
        }
    }
}
