package kiss.csanad.hackaton.service;

import kiss.csanad.hackaton.config.MailProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class EmailServiceConfigTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private EmailService emailService;

    @Autowired
    private MailProperties mailProperties;

    @Test
    void emailServiceImplIsLoaded() {
        assertTrue(emailService instanceof EmailServiceImpl, "emailService should be an instance of EmailServiceImpl");
        assertEquals("smtp-relay.brevo.com", applicationContext.getEnvironment().getProperty("spring.mail.host"));
    }

    @Test
    void mailPropertiesAreLoaded() {
        assertEquals("szabolcs.dekany@bishop-co.com", mailProperties.fromEmail());
        assertEquals("Vacation system", mailProperties.fromName());
    }
}
