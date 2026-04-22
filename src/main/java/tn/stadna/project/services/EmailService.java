package tn.stadna.project.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);

    @Autowired(required = false)
    private JavaMailSender mailSender;

    @Value("${spring.mail.username:none}")
    private String fromEmail;

    /**
     * Sends a simple notification email to the user.
     * If SMTP is not configured, it will log the email content to the console.
     */
    public void sendBookingNotification(String to, String subject, String body) {
        logger.info("--- PREPARING EMAIL NOTIFICATION ---");
        logger.info("To: {}", to);
        logger.info("Subject: {}", subject);
        logger.info("Body: {}", body);
        
        if (mailSender != null && !fromEmail.equals("none")) {
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromEmail);
                message.setTo(to);
                message.setSubject(subject);
                message.setText(body);
                mailSender.send(message);
                logger.info("Email sent successfully to {}", to);
            } catch (Exception e) {
                logger.error("Failed to send email to {}: {}", to, e.getMessage());
            }
        } else {
            logger.warn("SMTP is not configured. Email to {} was only logged to console.", to);
        }
        logger.info("-------------------------------------");
    }

    public void sendPromotionEmail(String to, String stadiumName, String date, String time) {
        String subject = "Stadna: Your waitlist slot is ready!";
        String body = String.format(
            "Good news! You have been promoted for your booking at %s on %s from %s.\n\n" +
            "You have exactly 1 hour to confirm and pay for your booking, or you will lose your slot.\n\n" +
            "Please go to your 'My Bookings' page to finalize the reservation.",
            stadiumName, date, time
        );
        sendBookingNotification(to, subject, body);
    }

    public void sendBookingCreationEmail(String to, String stadiumName, String date, String time) {
        String subject = "Stadna: Reservation Created - 1 Hour Hold";
        String body = String.format(
            "Your reservation at %s on %s from %s has been created.\n\n" +
            "Note: This booking is currently PENDING. You have 1 hour to finalize your payment/confirmation, " +
            "otherwise it will be automatically cancelled.\n\n" +
            "Thank you for choosing Stadna!",
            stadiumName, date, time
        );
        sendBookingNotification(to, subject, body);
    }
}
