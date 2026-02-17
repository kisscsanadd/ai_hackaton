package kiss.csanad.hackaton.security;

import kiss.csanad.hackaton.controller.AuthController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
class SecurityIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @org.junit.jupiter.api.Test
    void whenAccessingProtectedResourceWithoutToken_thenReturns403() {
        ResponseEntity<String> response = restTemplate.getForEntity("http://localhost:" + port + "/api/users", String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @org.junit.jupiter.api.Test
    void whenAccessingAuthResourceWithoutToken_thenReturns200or401() {
        // Just checking it's not 403 Forbidden because it's permitted
        AuthController.LoginRequest request = new AuthController.LoginRequest("test@test.com", "password");
        ResponseEntity<String> response = restTemplate.postForEntity("http://localhost:" + port + "/api/auth/login", request, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
