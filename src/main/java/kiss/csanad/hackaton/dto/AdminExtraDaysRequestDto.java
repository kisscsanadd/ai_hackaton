package kiss.csanad.hackaton.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record AdminExtraDaysRequestDto(
        @NotNull(message = "Extra days is required")
        @Min(value = 1, message = "Extra days must be at least 1")
        Integer extraDays,
        String note
) {
}