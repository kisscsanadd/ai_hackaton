package kiss.csanad.hackaton.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.service.VacationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vacation-requests")
@Tag(name = "Vacation Requests", description = "Vacation request endpoints")
class VacationController {

    private final VacationService vacationService;
    private final UserRepository userRepository;

    VacationController(VacationService vacationService, UserRepository userRepository) {
        this.vacationService = vacationService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @Operation(summary = "Create a vacation request")
    ResponseEntity<VacationRequestDto> createRequest(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody VacationRequestDto requestDto) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        
        VacationRequestDto created = vacationService.createRequest(user.getId(), requestDto);
        return ResponseEntity.ok(created);
    }

    @GetMapping
    @Operation(summary = "Get all vacation requests for the current user")
    ResponseEntity<List<VacationRequestDto>> getAllRequests(
            @AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return ResponseEntity.ok(vacationService.getAllRequests(user.getId()));
    }
}
