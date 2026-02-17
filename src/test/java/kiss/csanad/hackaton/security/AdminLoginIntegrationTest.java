package kiss.csanad.hackaton.security;

import kiss.csanad.hackaton.controller.AuthController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class AdminLoginIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void whenLoginWithAdmin_thenReturns200AndRoles() {
        AuthController.LoginRequest request = new AuthController.LoginRequest("admin@example.com", "adminpass");
        ResponseEntity<AuthController.LoginResponse> response = restTemplate.postForEntity("/api/auth/login", request, AuthController.LoginResponse.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().token()).isNotNull();
        assertThat(response.getBody().roles()).containsExactly("ADMIN");
    }

    @Test
    void whenLoginWithOldCredentials_thenReturns401() {
        // old password was "password" in changelog 008
        AuthController.LoginRequest request = new AuthController.LoginRequest("admin@example.com", "password");
        ResponseEntity<String> response = restTemplate.postForEntity("/api/auth/login", request, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
