package kiss.csanad.hackaton.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(name = "spring.mail.host", matchIfMissing = true, havingValue = "none")
class MockEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(MockEmailService.class);

    @Override
    public void sendEmail(String to, String subject, String content) {
        log.info("[MOCK_EMAIL] Sending email to {} with subject: {} and content: {}", to, subject, content);
    }
}
