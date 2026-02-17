package kiss.csanad.hackaton.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kiss.csanad.hackaton.dto.UserProfileDto;
import kiss.csanad.hackaton.dto.VacationBalanceDto;
import kiss.csanad.hackaton.entity.User;
import kiss.csanad.hackaton.repository.UserRepository;
import kiss.csanad.hackaton.service.ProfileService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profile")
@Tag(name = "Profiles", description = "User profile endpoints")
class ProfileController {

    private final ProfileService profileService;
    private final UserRepository userRepository;

    ProfileController(ProfileService profileService, UserRepository userRepository) {
        this.profileService = profileService;
        this.userRepository = userRepository;
    }

    @PostMapping
    @Operation(summary = "Create user profile")
    ResponseEntity<UserProfileDto> createProfile(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestBody UserProfileDto profileDto) {
        UserProfileDto created = profileService.createProfile(userDetails.getUsername(), profileDto);
        return ResponseEntity.ok(created);
    }

    @GetMapping("/balance")
    @Operation(summary = "Get vacation balance summary")
    ResponseEntity<VacationBalanceDto> getBalance(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        VacationBalanceDto balance = profileService.getBalance(user.getId());
        return ResponseEntity.ok(balance);
    }
}
