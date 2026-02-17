package kiss.csanad.hackaton.controller;

import kiss.csanad.hackaton.dto.SetPasswordRequest;
import kiss.csanad.hackaton.dto.UserProfileDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.repository.UserRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OnboardingIntegrationTest {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate restTemplate;

    @Autowired
    UserRepository userRepository;

    @Autowired
    UserProfileRepository userProfileRepository;

    @Autowired
    VacationRequestRepository vacationRequestRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    private final String userEmail = "test.onboarding@example.com";
    private final String invitationToken = "test-token";

    @BeforeEach
    void setup() {
        vacationRequestRepository.deleteAll();
        userProfileRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> !"admin@example.com".equals(user.getEmail()))
                .forEach(user -> userRepository.delete(user));
        
        User user = new User();
        user.setEmail(userEmail);
        user.setPassword(""); // Empty until set
        user.setRole("USER");
        user.setStatus("PENDING");
        user.setInvitationToken(invitationToken);
        user.setTokenExpiry(LocalDateTime.now().plusDays(1));
        userRepository.save(user);
    }

    @Test
    void fullOnboardingFlow() {
        String baseUrl = "http://localhost:" + port;

        // 1. Set Password
        SetPasswordRequest setPasswordRequest = new SetPasswordRequest(invitationToken, "newpassword123");
        ResponseEntity<Void> setPasswordResponse = restTemplate.postForEntity(baseUrl + "/api/auth/set-password", setPasswordRequest, Void.class);
        assertThat(setPasswordResponse.getStatusCode()).isEqualTo(HttpStatus.OK);

        // Verify user is ACTIVE
        User userAfterSetPassword = userRepository.findByEmail(userEmail).orElseThrow();
        assertThat(userAfterSetPassword.getStatus()).isEqualTo("ACTIVE");
        assertThat(userAfterSetPassword.getInvitationToken()).isNull();

        // 2. Login
        Map<String, String> loginBody = Map.of(
                "email", userEmail,
                "password", "newpassword123"
        );
        ResponseEntity<AuthController.LoginResponse> loginResponse = restTemplate.postForEntity(baseUrl + "/api/auth/login", loginBody, AuthController.LoginResponse.class);
        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        String jwtToken = loginResponse.getBody().token();
        assertThat(loginResponse.getBody().roles()).containsExactly("USER");

        // 3. Try to access another endpoint (e.g., list users) - should be FORBIDDEN due to OnboardingFilter
        HttpHeaders authHeaders = new HttpHeaders();
        authHeaders.setBearerAuth(jwtToken);
        HttpEntity<Void> authRequest = new HttpEntity<>(authHeaders);
        
        // Use an endpoint that requires ADMIN to be extra sure, or just any authenticated endpoint
        ResponseEntity<String> forbiddenResponse = restTemplate.exchange(baseUrl + "/api/admin/users", HttpMethod.GET, authRequest, String.class);
        assertThat(forbiddenResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(forbiddenResponse.getBody()).contains("Onboarding required");

        // 4. Create Profile
        UserProfileDto profileDto = new UserProfileDto(
                1990,
                LocalDate.of(2024, 1, 1),
                2,
                0
        );
        HttpEntity<UserProfileDto> profileRequest = new HttpEntity<>(profileDto, authHeaders);
        ResponseEntity<UserProfileDto> profileResponse = restTemplate.postForEntity(baseUrl + "/api/profile", profileRequest, UserProfileDto.class);
        assertThat(profileResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(profileResponse.getBody().numberOfChildren()).isEqualTo(2);
    }
}
