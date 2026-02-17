package kiss.csanad.hackaton.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import kiss.csanad.hackaton.dto.SetPasswordRequest;
import kiss.csanad.hackaton.security.JwtUtil;
import kiss.csanad.hackaton.service.UserService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication", description = "Authentication and onboarding endpoints")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final UserService userService;
    private final String frontendBaseUrl;

    AuthController(AuthenticationManager authenticationManager, JwtUtil jwtUtil, UserService userService,
                   @Value("${app.frontend-url}") String frontendBaseUrl) {
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
        this.userService = userService;
        this.frontendBaseUrl = frontendBaseUrl;
    }

    @PostMapping("/login")
    @Operation(summary = "Authenticate and return a JWT token")
    ResponseEntity<LoginResponse> login(@RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email(), request.password())
        );
        var user = userService.getUserByEmail(request.email())
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        List<String> roles = List.of(user.role());
        String token = jwtUtil.generateToken(request.email(), roles);
        return ResponseEntity.ok(new LoginResponse(token, roles));
    }

    @PostMapping("/set-password")
    @Operation(summary = "Set password using invitation token")
    ResponseEntity<Void> setPassword(@RequestBody SetPasswordRequest request) {
        userService.setPassword(request.token(), request.password());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/set-password")
    @Operation(summary = "Redirect to frontend set-password page with token")
    ResponseEntity<Void> redirectSetPassword(@RequestParam String token) {
        URI redirect = URI.create(frontendBaseUrl + "/set-password?token=" + token);
        return ResponseEntity.status(302).location(redirect).build();
    }

    public record LoginRequest(String email, String password) {}

    public record LoginResponse(String token, java.util.List<String> roles) {}
}
