package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.entity.VacationRequest;
import kiss.csanad.hackaton.repository.PublicHolidayRepository;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.repository.VacationRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@Transactional
class VacationServiceTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15-alpine")
            .withDatabaseName("testdb")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private VacationService vacationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private VacationRequestRepository vacationRequestRepository;

    @Autowired
    private PublicHolidayRepository publicHolidayRepository;

    private User testUser;
    private UserProfile testProfile;

    @BeforeEach
    void setUp() {
        vacationRequestRepository.deleteAll();
        userProfileRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> !"admin@example.com".equals(user.getEmail()))
                .forEach(user -> userRepository.delete(user));
        publicHolidayRepository.deleteAll();

        testUser = new User();
        testUser.setEmail("test@example.com");
        testUser.setPassword("hash");
        testUser.setRole("USER");
        testUser.setStatus("ACTIVE");
        testUser = userRepository.save(testUser);

        testProfile = new UserProfile();
        testProfile.setUser(testUser);
        testProfile.setBirthYear(1990);
        testProfile.setStartDate(LocalDate.of(2020, 1, 1));
        testProfile.setChildrenCount(0);
        testProfile.setDisabledChildrenCount(0);
        testProfile.setPersonalDisability(false);
        testProfile.setHazardousWork(false);
        testProfile = userProfileRepository.save(testProfile);
    }

    @Test
    void createRequest_Success() {
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                testUser.getId(),
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 14),
                "ANNUAL",
                null,
                null,
                null
        );

        VacationRequestDto result = vacationService.createRequest(testUser.getId(), requestDto);

        assertNotNull(result);
        assertNotNull(result.id());
        assertEquals("PENDING", result.status());
        assertEquals(testUser.getId(), result.userId());
        assertEquals(LocalDate.of(2026, 3, 10), result.startDate());
        assertEquals(LocalDate.of(2026, 3, 14), result.endDate());
    }

    @Test
    void createRequest_OverlappingRequest_ThrowsException() {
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
                testUser.getId(),
                LocalDate.of(2026, 3, 12),
                LocalDate.of(2026, 3, 16),
                "ANNUAL",
                null,
                null,
                null
        );

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> vacationService.createRequest(testUser.getId(), requestDto));

        assertEquals("Overlapping vacation request exists", exception.getMessage());
    }

    @Test
    void createRequest_OverlappingRejectedRequest_Success() {
        // Create rejected request
        VacationRequest existing = new VacationRequest();
        existing.setUser(testUser);
        existing.setStartDate(LocalDate.of(2026, 3, 10));
        existing.setEndDate(LocalDate.of(2026, 3, 14));
        existing.setType("ANNUAL");
        existing.setStatus("REJECTED");
        vacationRequestRepository.save(existing);

        // Create overlapping request (should succeed because existing is REJECTED)
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                testUser.getId(),
                LocalDate.of(2026, 3, 12),
                LocalDate.of(2026, 3, 16),
                "ANNUAL",
                null,
                null,
                null
        );

        VacationRequestDto result = vacationService.createRequest(testUser.getId(), requestDto);

        assertNotNull(result);
        assertEquals("PENDING", result.status());
    }

    @Test
    void createRequest_InsufficientBalance_ThrowsException() {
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
                testUser.getId(),
                LocalDate.of(2026, 3, 2), // Monday
                LocalDate.of(2026, 3, 13), // Friday (10 workdays)
                "ANNUAL",
                null,
                null,
                null
        );

        IllegalStateException exception = assertThrows(IllegalStateException.class,
                () -> vacationService.createRequest(testUser.getId(), requestDto));

        assertEquals("Insufficient vacation balance", exception.getMessage());
    }

    @Test
    void createRequest_WithPendingRequests_ChecksBalance() {
        // Create pending request
        VacationRequest pending = new VacationRequest();
        pending.setUser(testUser);
        pending.setStartDate(LocalDate.of(2026, 1, 6)); // Monday
        pending.setEndDate(LocalDate.of(2026, 1, 16)); // Thursday (9 workdays)
        pending.setType("ANNUAL");
        pending.setStatus("PENDING");
        vacationRequestRepository.save(pending);

        // Try to request more days (should account for pending days)
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                testUser.getId(),
                LocalDate.of(2026, 3, 2), // Monday
                LocalDate.of(2026, 3, 20), // Friday (15 workdays, total would be 24)
                "ANNUAL",
                null,
                null,
                null
        );

        // Should succeed as 9 + 15 = 24 < 25
        VacationRequestDto result = vacationService.createRequest(testUser.getId(), requestDto);
        assertNotNull(result);
        assertEquals("PENDING", result.status());
    }

    @Test
    void createRequest_UserNotFound_ThrowsException() {
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                999L,
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 14),
                "ANNUAL",
                null,
                null,
                null
        );

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> vacationService.createRequest(999L, requestDto));

        assertEquals("User not found", exception.getMessage());
    }

    @Test
    void createRequest_UserProfileNotFound_ThrowsException() {
        User userWithoutProfile = new User();
        userWithoutProfile.setEmail("noprofile@example.com");
        userWithoutProfile.setPassword("hash");
        userWithoutProfile.setRole("USER");
        userWithoutProfile.setStatus("ACTIVE");
        userWithoutProfile = userRepository.save(userWithoutProfile);

        final Long userIdWithoutProfile = userWithoutProfile.getId();
        VacationRequestDto requestDto = new VacationRequestDto(
                null,
                userIdWithoutProfile,
                LocalDate.of(2026, 3, 10),
                LocalDate.of(2026, 3, 14),
                "ANNUAL",
                null,
                null,
                null
        );

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                () -> vacationService.createRequest(userIdWithoutProfile, requestDto));

        assertEquals("User profile not found", exception.getMessage());
    }
}
