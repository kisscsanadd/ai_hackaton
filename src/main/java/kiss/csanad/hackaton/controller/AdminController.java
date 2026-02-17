package kiss.csanad.hackaton.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import kiss.csanad.hackaton.dto.AdminExtraDaysDto;
import kiss.csanad.hackaton.dto.AdminExtraDaysRequestDto;
import kiss.csanad.hackaton.dto.InviteDto;
import kiss.csanad.hackaton.dto.UserDto;
import kiss.csanad.hackaton.dto.VacationRequestDto;
import kiss.csanad.hackaton.dto.UpdateVacationStatusRequestDto;
import kiss.csanad.hackaton.service.AdminExtraDaysService;
import kiss.csanad.hackaton.service.UserService;
import kiss.csanad.hackaton.service.VacationService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Administration", description = "Administrative endpoints")
class AdminController {

    private final UserService userService;
    private final AdminExtraDaysService adminExtraDaysService;
    private final VacationService vacationService;

    AdminController(UserService userService, AdminExtraDaysService adminExtraDaysService, VacationService vacationService) {
        this.userService = userService;
        this.adminExtraDaysService = adminExtraDaysService;
        this.vacationService = vacationService;
    }

    @PostMapping("/users/invite")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Invite a new user")
    ResponseEntity<UserDto> inviteUser(@RequestBody InviteDto inviteDto) {
        String baseUrl = ServletUriComponentsBuilder.fromCurrentContextPath().build().toUriString();
        UserDto created = userService.inviteUser(inviteDto.email(), baseUrl);
        return ResponseEntity.status(201).body(created);
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all users")
    ResponseEntity<List<UserDto>> getAllUsers() {
        return ResponseEntity.ok(userService.getAllUsers());
    }

    @GetMapping("/vacation-requests/pending")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Get all pending vacation requests")
    ResponseEntity<List<VacationRequestDto>> getPendingVacationRequests() {
        return ResponseEntity.ok(vacationService.getPendingRequests());
    }

    @PutMapping("/vacation-requests/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Update the status of a vacation request")
    ResponseEntity<VacationRequestDto> updateVacationRequestStatus(@PathVariable Long id,
                                                                   @Valid @RequestBody UpdateVacationStatusRequestDto request) {
        VacationRequestDto updated = vacationService.updateRequestStatus(id, request.status(), request.adminNote());
        return ResponseEntity.ok(updated);
    }

    @PostMapping("/users/{userId}/extra-days")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add extra vacation days to a user")
    ResponseEntity<AdminExtraDaysDto> addExtraDays(@PathVariable Long userId,
                                                   @Valid @RequestBody AdminExtraDaysRequestDto request) {
        AdminExtraDaysDto created = adminExtraDaysService.addExtraDays(userId, request.extraDays(), request.note());
        return ResponseEntity.status(201).body(created);
    }
}
