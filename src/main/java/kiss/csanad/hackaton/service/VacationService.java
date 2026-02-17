package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.entity.UserProfile;
import kiss.csanad.hackaton.entity.VacationRequest;
import kiss.csanad.hackaton.mapper.VacationRequestMapper;
import kiss.csanad.hackaton.repository.UserProfileRepository;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.repository.VacationRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class VacationService {

    private final VacationRequestRepository vacationRequestRepository;
    private final UserRepository userRepository;
    private final UserProfileRepository userProfileRepository;
    private final VacationCalculationService vacationCalculationService;
    private final VacationRequestMapper vacationRequestMapper;

    public VacationService(VacationRequestRepository vacationRequestRepository,
                          UserRepository userRepository,
                          UserProfileRepository userProfileRepository,
                          VacationCalculationService vacationCalculationService,
                          VacationRequestMapper vacationRequestMapper) {
        this.vacationRequestRepository = vacationRequestRepository;
        this.userRepository = userRepository;
        this.userProfileRepository = userProfileRepository;
        this.vacationCalculationService = vacationCalculationService;
        this.vacationRequestMapper = vacationRequestMapper;
    }

    @Transactional
    public VacationRequestDto createRequest(Long userId, VacationRequestDto requestDto) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        UserProfile profile = userProfileRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User profile not found"));

        LocalDate startDate = requestDto.startDate();
        LocalDate endDate = requestDto.endDate();

        // Validation 1: Check for overlapping requests (any status except REJECTED)
        List<VacationRequest> existingRequests = vacationRequestRepository.findByUserId(userId);
        for (VacationRequest existing : existingRequests) {
            if (!"REJECTED".equals(existing.getStatus())) {
                boolean overlaps = !(endDate.isBefore(existing.getStartDate()) || 
                                    startDate.isAfter(existing.getEndDate()));
                if (overlaps) {
                    throw new IllegalStateException("Overlapping vacation request exists");
                }
            }
        }

        // Validation 2: Calculate requested workdays and check if remaining balance is sufficient
        int currentYear = LocalDate.now().getYear();
        int requestedWorkdays = vacationCalculationService.calculateWorkdays(startDate, endDate, currentYear);
        
        int totalEntitlement = vacationCalculationService.calculateAnnualEntitlement(profile, currentYear);
        
        // Calculate used days (approved requests)
        int usedDays = existingRequests.stream()
                .filter(req -> "APPROVED".equals(req.getStatus()))
                .mapToInt(req -> vacationCalculationService.calculateWorkdays(
                        req.getStartDate(), req.getEndDate(), currentYear))
                .sum();
        
        // Calculate pending days (pending requests)
        int pendingDays = existingRequests.stream()
                .filter(req -> "PENDING".equals(req.getStatus()))
                .mapToInt(req -> vacationCalculationService.calculateWorkdays(
                        req.getStartDate(), req.getEndDate(), currentYear))
                .sum();
        
        int remainingBalance = totalEntitlement - usedDays - pendingDays;
        
        if (requestedWorkdays > remainingBalance) {
            throw new IllegalStateException("Insufficient vacation balance");
        }

        // Save request with PENDING status
        VacationRequest vacationRequest = new VacationRequest();
        vacationRequest.setUser(user);
        vacationRequest.setStartDate(startDate);
        vacationRequest.setEndDate(endDate);
        vacationRequest.setType(requestDto.type());
        vacationRequest.setStatus("PENDING");

        VacationRequest saved = vacationRequestRepository.save(vacationRequest);
        return vacationRequestMapper.toDto(saved);
    }

    public List<VacationRequestDto> getAllRequests(Long userId) {
        return vacationRequestRepository.findByUserId(userId).stream()
                .map(vacationRequestMapper::toDto)
                .toList();
    }

    public List<VacationRequestDto> getPendingRequests() {
        return vacationRequestRepository.findByStatus("PENDING").stream()
                .map(vacationRequestMapper::toDto)
                .toList();
    }

    @Transactional
    public VacationRequestDto updateRequestStatus(Long requestId, String status, String adminNote) {
        // allow only specific transitions/values
        Set<String> allowed = Set.of("APPROVED", "REJECTED", "PENDING");
        if (status == null || !allowed.contains(status)) {
            throw new IllegalArgumentException("Invalid status value");
        }
        VacationRequest request = vacationRequestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("Vacation request not found"));
        request.setStatus(status);
        request.setAdminNote(adminNote);
        VacationRequest saved = vacationRequestRepository.save(request);
        return vacationRequestMapper.toDto(saved);
    }
}
