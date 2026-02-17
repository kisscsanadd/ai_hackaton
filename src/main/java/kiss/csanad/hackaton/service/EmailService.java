package kiss.csanad.hackaton.service;

public interface EmailService {
    void sendEmail(String to, String subject, String content);
}
