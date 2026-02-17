package kiss.csanad.hackaton.dto;

import java.time.LocalDateTime;

public record AdminExtraDaysDto(
        Long id,
        Long userId,
        int extraDays,
        String note,
        int year,
        LocalDateTime createdAt
) {
}