package tn.stadna.project.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailNotificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationService.class);

    private final NotificationProperties properties;
    private final JavaMailSender mailSender;

    public EmailNotificationService(NotificationProperties properties, ObjectProvider<JavaMailSender> mailSender) {
        this.properties = properties;
        this.mailSender = mailSender.getIfAvailable();
    }

    public void sendPlain(String to, String subject, String body) {
        if (to == null || to.isBlank()) {
            log.warn("[email] skip: empty recipient — subject={}", subject);
            return;
        }
        if (!properties.isEmailEnabled() || mailSender == null) {
            log.info("[email] To: {}\nSubject: {}\n{}", to, subject, body);
            return;
        }
        SimpleMailMessage msg = new SimpleMailMessage();
        msg.setFrom(properties.getMailFrom());
        msg.setTo(to);
        msg.setSubject(subject);
        msg.setText(body);
        mailSender.send(msg);
    }
}
