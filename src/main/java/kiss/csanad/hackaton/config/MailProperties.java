package kiss.csanad.hackaton.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@ConfigurationProperties(prefix = "app.mail")
@Validated
public record MailProperties(
    @NotBlank @Email String fromEmail,
    @NotBlank String fromName
) {}
