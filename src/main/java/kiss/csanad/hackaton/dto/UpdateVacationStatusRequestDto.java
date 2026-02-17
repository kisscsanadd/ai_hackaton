package kiss.csanad.hackaton.dto;

import jakarta.validation.constraints.NotBlank;

public record UpdateVacationStatusRequestDto(
        @NotBlank String status,
        String adminNote
) {
}
