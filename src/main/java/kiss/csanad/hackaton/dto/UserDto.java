package kiss.csanad.hackaton.dto;

import java.time.LocalDateTime;

public record UserDto(
        Long id,
        String email,
        String role,
        String status,
        LocalDateTime tokenExpiry
) {
}
