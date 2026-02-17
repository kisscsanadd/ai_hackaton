package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.UserProfileDto;
import kiss.csanad.hackaton.dto.VacationBalanceDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.entity.VacationRequest;
import kiss.csanad.hackaton.mapper.UserProfileMapper;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.VacationRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ProfileService {

    private final UserProfileRepository userProfileRepository;
    private final UserProfileMapper userProfileMapper;
    private final UserService userService;
    private final VacationCalculationService vacationCalculationService;
    private final VacationRequestRepository vacationRequestRepository;
    private final AdminExtraDaysService adminExtraDaysService;

    ProfileService(UserProfileRepository userProfileRepository,
                   UserProfileMapper userProfileMapper,
                   UserService userService,
                   VacationCalculationService vacationCalculationService,
                   VacationRequestRepository vacationRequestRepository,
                   AdminExtraDaysService adminExtraDaysService) {
        this.userProfileRepository = userProfileRepository;
        this.userProfileMapper = userProfileMapper;
        this.userService = userService;
        this.vacationCalculationService = vacationCalculationService;
        this.vacationRequestRepository = vacationRequestRepository;
        this.adminExtraDaysService = adminExtraDaysService;
    }

    @Transactional
    public UserProfileDto createProfile(String email, UserProfileDto profileDto) {
        User user = userService.findEntityByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (userProfileRepository.existsById(user.getId())) {
            throw new IllegalArgumentException("Profile already exists");
        }

        UserProfile profile = userProfileMapper.toEntity(profileDto);
        profile.setUser(user);
        
        // Default values as per entity definition if not provided or to ensure they are set
        if (profile.getChildrenCount() == null) profile.setChildrenCount(0);
        if (profile.getDisabledChildrenCount() == null) profile.setDisabledChildrenCount(0);
        if (profile.getPersonalDisability() == null) profile.setPersonalDisability(false);
        if (profile.getHazardousWork() == null) profile.setHazardousWork(false);

        UserProfile saved = userProfileRepository.save(profile);
        return userProfileMapper.toDto(saved);
    }

    @Transactional(readOnly = true)
    public VacationBalanceDto getBalance(Long userId) {
        UserProfile profile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User profile not found"));

        int year = LocalDate.now().getYear();
        int totalEntitlement = vacationCalculationService.calculateAnnualEntitlement(profile, year);
        int extraDays = adminExtraDaysService.getExtraDaysForYear(userId, year);
        int adjustedEntitlement = totalEntitlement + extraDays;

        int usedDays = calculateDays(userId, "APPROVED", "ANNUAL", year);
        int pendingDays = calculateDays(userId, "PENDING", "ANNUAL", year);
        int sickDaysUsed = calculateDays(userId, "APPROVED", "SICK", year);

        int remainingDays = adjustedEntitlement - usedDays - pendingDays;

        return new VacationBalanceDto(
                adjustedEntitlement,
                usedDays,
                pendingDays,
                remainingDays,
                sickDaysUsed
        );
    }

    private int calculateDays(Long userId, String status, String type, int year) {
        List<VacationRequest> requests = vacationRequestRepository
                .findByUserIdAndStatusAndType(userId, status, type);

        return requests.stream()
                .mapToInt(request -> vacationCalculationService.calculateWorkdays(
                        request.getStartDate(),
                        request.getEndDate(),
                        year))
                .sum();
    }
}
