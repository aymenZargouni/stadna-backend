package tn.stadna.project.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class SmsNotificationService {

    private static final Logger log = LoggerFactory.getLogger(SmsNotificationService.class);

    private final NotificationProperties properties;

    public SmsNotificationService(NotificationProperties properties) {
        this.properties = properties;
    }

    /**
     * Placeholder for Twilio / national SMS gateway — logs while {@link NotificationProperties#isSmsLogOnly()}.
     */
    public void send(String phoneE164OrLocal, String message) {
        if (phoneE164OrLocal == null || phoneE164OrLocal.isBlank()) {
            return;
        }
        if (properties.isSmsLogOnly()) {
            log.warn("[SMS] To: {} | {}", phoneE164OrLocal, message);
        }
    }

    public void sendIfConfigured(String phone, String message) {
        if (phone == null || phone.isBlank()) {
            return;
        }
        send(phone, message);
    }
}
