package kiss.csanad.hackaton.dto;

import java.time.LocalDate;

public record PublicHolidayDto(
        Long id,
        LocalDate date,
        String name
) {
}
