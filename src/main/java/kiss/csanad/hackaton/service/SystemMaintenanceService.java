package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class SystemMaintenanceService {

    private final UserProfileRepository userProfileRepository;
    private final VacationCalculationService vacationCalculationService;

    public SystemMaintenanceService(UserProfileRepository userProfileRepository,
                                    VacationCalculationService vacationCalculationService) {
        this.userProfileRepository = userProfileRepository;
        this.vacationCalculationService = vacationCalculationService;
    }

    @Scheduled(cron = "0 0 0 1 1 *")
    @Transactional(readOnly = true)
    public void yearlyReset() {
        int year = LocalDate.now().getYear();
        List<UserProfile> profiles = userProfileRepository.findAll();
        for (UserProfile profile : profiles) {
            vacationCalculationService.calculateAnnualEntitlement(profile, year);
        }
    }
}