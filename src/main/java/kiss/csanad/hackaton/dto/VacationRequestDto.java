package kiss.csanad.hackaton.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record VacationRequestDto(
        Long id,
        Long userId,
        LocalDate startDate,
        LocalDate endDate,
        String type,
        String status,
        String adminNote,
        LocalDateTime createdAt
) {
}
