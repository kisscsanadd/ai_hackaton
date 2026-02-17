package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.VacationBalanceDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.entity.VacationRequest;
import kiss.csanad.hackaton.repository.MovedWorkDayRepository;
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

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Testcontainers
@Transactional
class ProfileServiceTest {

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
    private ProfileService profileService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserProfileRepository userProfileRepository;

    @Autowired
    private VacationRequestRepository vacationRequestRepository;

    @Autowired
    private PublicHolidayRepository publicHolidayRepository;

    @Autowired
    private MovedWorkDayRepository movedWorkDayRepository;

    private User testUser;
    private UserProfile testProfile;

    @BeforeEach
    void setUp() {
        vacationRequestRepository.deleteAll();
        userProfileRepository.deleteAll();
        userRepository.findAll().stream()
                .filter(user -> !"admin@example.com".equals(user.getEmail()))
                .forEach(user -> userRepository.delete(user));
        movedWorkDayRepository.deleteAll();
        publicHolidayRepository.deleteAll();

        testUser = new User();
        testUser.setEmail("balance@example.com");
        testUser.setPassword("hash");
        testUser.setRole("USER");
        testUser.setStatus("ACTIVE");
        testUser = userRepository.save(testUser);

        int year = LocalDate.now().getYear();
        testProfile = new UserProfile();
        testProfile.setUser(testUser);
        testProfile.setBirthYear(year - 30);
        testProfile.setStartDate(LocalDate.of(year - 1, 1, 1));
        testProfile.setChildrenCount(0);
        testProfile.setDisabledChildrenCount(0);
        testProfile.setPersonalDisability(false);
        testProfile.setHazardousWork(false);
        testProfile = userProfileRepository.save(testProfile);
    }

    @Test
    void getBalance_CalculatesRemainingFromApprovedDays() {
        int year = LocalDate.now().getYear();
        LocalDate monday = LocalDate.of(year, 1, 1)
                .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

        VacationRequest approved = new VacationRequest();
        approved.setUser(testUser);
        approved.setStartDate(monday);
        approved.setEndDate(monday.plusDays(4));
        approved.setType("ANNUAL");
        approved.setStatus("APPROVED");
        vacationRequestRepository.save(approved);

        VacationRequest pending = new VacationRequest();
        pending.setUser(testUser);
        pending.setStartDate(monday.plusWeeks(1));
        pending.setEndDate(monday.plusWeeks(1).plusDays(1));
        pending.setType("ANNUAL");
        pending.setStatus("PENDING");
        vacationRequestRepository.save(pending);

        VacationRequest sick = new VacationRequest();
        sick.setUser(testUser);
        sick.setStartDate(monday.plusWeeks(2));
        sick.setEndDate(monday.plusWeeks(2));
        sick.setType("SICK");
        sick.setStatus("APPROVED");
        vacationRequestRepository.save(sick);

        VacationBalanceDto balance = profileService.getBalance(testUser.getId());

        assertEquals(23, balance.totalEntitlement());
        assertEquals(5, balance.usedDays());
        assertEquals(2, balance.pendingDays());
        assertEquals(1, balance.sickDaysUsed());
        assertEquals(balance.totalEntitlement() - balance.usedDays() - balance.pendingDays(), balance.remainingDays());
    }
}