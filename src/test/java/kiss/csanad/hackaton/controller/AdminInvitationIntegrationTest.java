package kiss.csanad.hackaton.controller;

import kiss.csanad.hackaton.dto.InviteDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.service.ProfileService;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.VacationRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AdminInvitationIntegrationTest {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ProfileService profileService;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    private VacationRequestRepository vacationRequestRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    private String adminEmail = "admin@example.com";
    private String adminPassword = "adminpass";

    @BeforeEach
    void setupAdminUser() {
        userRepository.findByEmail(adminEmail).ifPresent(user -> {
            vacationRequestRepository.deleteAll(vacationRequestRepository.findByUserId(user.getId()));
            userProfileRepository.deleteById(user.getId());
            userRepository.delete(user);
        });
        userRepository.findByEmail("new.user@example.com").ifPresent(user -> {
            vacationRequestRepository.deleteAll(vacationRequestRepository.findByUserId(user.getId()));
            userProfileRepository.deleteById(user.getId());
            userRepository.delete(user);
        });
        User admin = new User();
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole("ADMIN");
        admin.setStatus("ACTIVE");
        admin = userRepository.save(admin);

        profileService.createProfile(adminEmail, new kiss.csanad.hackaton.dto.UserProfileDto(
                1990,
                LocalDate.now(),
                0,
                0
        ));
    }

    @Test
    void inviteUser_createsPendingUserWithTokenAndExpiry() {
        // Authenticate and get JWT token
        String baseUrl = "http://localhost:" + port;
        Map<String, String> loginBody = Map.of(
                "email", adminEmail,
                "password", adminPassword
        );
        ResponseEntity<Map> loginResponse = restTemplate.postForEntity(baseUrl + "/api/auth/login", loginBody, Map.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        String token = (String) loginResponse.getBody().get("token");
        assertThat(token).isNotBlank();

        // Call invite endpoint
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.setContentType(MediaType.APPLICATION_JSON);
        InviteDto inviteDto = new InviteDto("new.user@example.com");
        HttpEntity<InviteDto> request = new HttpEntity<>(inviteDto, headers);
        ResponseEntity<Map> inviteResponse = restTemplate.postForEntity(baseUrl + "/api/admin/users/invite", request, Map.class);

        assertThat(inviteResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        // Verify user persisted with expected fields
        User invited = userRepository.findByEmail("new.user@example.com").orElseThrow();
        assertThat(invited.getStatus()).isEqualTo("PENDING");
        assertThat(invited.getInvitationToken()).isNotBlank();
        assertThat(invited.getTokenExpiry()).isNotNull();

        LocalDateTime now = LocalDateTime.now();
        // Expect around 5 days from now
        assertThat(Duration.between(now.plusDays(5), invited.getTokenExpiry()).abs().toHours()).isLessThan(24);
    }
}
