package kiss.csanad.hackaton.dto;

import java.time.LocalDate;

public record UserProfileDto(
        int birthYear,
        LocalDate firstWorkDayOfYear,
        int numberOfChildren,
        int childrenWithDisability
) {
}
