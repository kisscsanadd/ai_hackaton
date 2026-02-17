package kiss.csanad.hackaton.controller;

import kiss.csanad.hackaton.dto.UserProfileDto;
import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.VacationRequest;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.repository.VacationRequestRepository;
import kiss.csanad.hackaton.service.ProfileService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.annotation.DirtiesContext;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class VacationIntegrationTest {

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

    @Autowired
    ProfileService profileService;

    private final String userEmail = "vacation.test@example.com";
    private final String userPassword = "password123";
    private String jwtToken;
    private User testUser;

    @BeforeEach
    void setup() {
        // Clean up
        vacationRequestRepository.deleteAll();
        userProfileRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> !"admin@example.com".equals(user.getEmail()))
                .forEach(user -> userRepository.delete(user));

        // Create active user
        testUser = new User();
        testUser.setEmail(userEmail);
        testUser.setPassword(passwordEncoder.encode(userPassword));
        testUser.setRole("USER");
        testUser.setStatus("ACTIVE");
        testUser = userRepository.save(testUser);

        profileService.createProfile(
                userEmail,
                new UserProfileDto(
                        1990,
                        LocalDate.of(2020, 1, 1),
                        0,
                        0
                )
        );

        // Login to get JWT token
        String baseUrl = "http://localhost:" + port;
        Map<String, String> loginBody = Map.of(
                "email", userEmail,
                "password", userPassword
        );
        ResponseEntity<Map> loginResponse = restTemplate.postForEntity(
                baseUrl + "/api/auth/login", loginBody, Map.class);
        jwtToken = (String) loginResponse.getBody().get("token");
    }

    @Test
    void createVacationRequest_Success() {
        String baseUrl = "http://localhost:" + port;

        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                null,
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 14),
                "ANNUAL",
                null,
                null,
                null
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<VacationRequestDto> request = new HttpEntity<>(requestDto, headers);

        ResponseEntity<VacationRequestDto> response = restTemplate.postForEntity(
                baseUrl + "/api/vacation-requests", request, VacationRequestDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().id()).isNotNull();
        assertThat(response.getBody().status()).isEqualTo("PENDING");
        assertThat(response.getBody().userId()).isEqualTo(testUser.getId());
        assertThat(response.getBody().startDate()).isEqualTo(LocalDate.of(2026, 3, 10));
        assertThat(response.getBody().endDate()).isEqualTo(LocalDate.of(2026, 3, 14));
        assertThat(response.getBody().type()).isEqualTo("ANNUAL");
    }

    @Test
    void createVacationRequest_WithoutAuthentication_Unauthorized() {
        String baseUrl = "http://localhost:" + port;

        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                null,
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 14),
                "ANNUAL",
                null,
                null,
                null
        );

        HttpEntity<VacationRequestDto> request = new HttpEntity<>(requestDto);

        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + "/api/vacation-requests", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void createVacationRequest_OverlappingRequest_BadRequest() {
        String baseUrl = "http://localhost:" + port;

        // Create first request
        VacationRequest existing = new VacationRequest();
        existing.setUser(testUser);
        existing.setStartDate(LocalDate.of(2026, 3, 10));
        existing.setEndDate(LocalDate.of(2026, 3, 14));
        existing.setType("ANNUAL");
        existing.setStatus("PENDING");
        vacationRequestRepository.save(existing);

        // Try to create overlapping request
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                null,
                LocalDate.of(2026, 3, 12),
                LocalDate.of(2026, 3, 16),
                "ANNUAL",
                null,
                null,
                null
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<VacationRequestDto> request = new HttpEntity<>(requestDto, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + "/api/vacation-requests", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Overlapping vacation request exists");
    }

    @Test
    void createVacationRequest_InsufficientBalance_BadRequest() {
        String baseUrl = "http://localhost:" + port;

        // User born in 1990, age 36 in 2026 -> 25 days entitlement
        // Create approved requests consuming most of the balance
        VacationRequest approved1 = new VacationRequest();
        approved1.setUser(testUser);
        approved1.setStartDate(LocalDate.of(2026, 1, 6)); // Monday
        approved1.setEndDate(LocalDate.of(2026, 1, 16)); // Thursday (9 workdays)
        approved1.setType("ANNUAL");
        approved1.setStatus("APPROVED");
        vacationRequestRepository.save(approved1);

        VacationRequest approved2 = new VacationRequest();
        approved2.setUser(testUser);
        approved2.setStartDate(LocalDate.of(2026, 2, 2)); // Monday
        approved2.setEndDate(LocalDate.of(2026, 2, 13)); // Friday (10 workdays)
        approved2.setType("ANNUAL");
        approved2.setStatus("APPROVED");
        vacationRequestRepository.save(approved2);

        // Try to request more days than remaining (25 - 9 - 10 = 6 remaining, requesting 10)
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                null,
                LocalDate.of(2026, 3, 2), // Monday
                LocalDate.of(2026, 3, 13), // Friday (10 workdays)
                "ANNUAL",
                null,
                null,
                null
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<VacationRequestDto> request = new HttpEntity<>(requestDto, headers);

        ResponseEntity<String> response = restTemplate.postForEntity(
                baseUrl + "/api/vacation-requests", request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).contains("Insufficient vacation balance");
    }

    @Test
    void getAllVacationRequests_Success() {
        String baseUrl = "http://localhost:" + port;

        // Create some requests for the test user
        VacationRequest req1 = new VacationRequest();
        req1.setUser(testUser);
        req1.setStartDate(LocalDate.of(2026, 5, 4));
        req1.setEndDate(LocalDate.of(2026, 5, 8));
        req1.setType("ANNUAL");
        req1.setStatus("PENDING");
        vacationRequestRepository.save(req1);

        VacationRequest req2 = new VacationRequest();
        req2.setUser(testUser);
        req2.setStartDate(LocalDate.of(2026, 6, 1));
        req2.setEndDate(LocalDate.of(2026, 6, 5));
        req2.setType("ANNUAL");
        req2.setStatus("APPROVED");
        vacationRequestRepository.save(req2);

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(jwtToken);
        HttpEntity<Void> request = new HttpEntity<>(headers);

        ResponseEntity<List> response = restTemplate.exchange(
                baseUrl + "/api/vacation-requests",
                HttpMethod.GET,
                request,
                List.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody()).hasSize(2);
    }
}
