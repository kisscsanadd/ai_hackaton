package kiss.csanad.hackaton.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record InviteDto(
        @NotBlank(message = "Email is required")
        @Email(message = "Invalid email format")
        String email
) {
}
