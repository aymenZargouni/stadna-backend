package tn.stadna.project.services.sponsorservice;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class SmsService {

    @Value("${twilio.account-sid}")
    private String accountSid;

    @Value("${twilio.auth-token}")
    private String authToken;

    @Value("${twilio.phone-number}")
    private String fromNumber;

    @PostConstruct
    public void init() {
        Twilio.init(accountSid, authToken);
    }

    public void envoyerSms(String toPhone, String messageBody) {
        try {
            String formattedPhone = formatPhone(toPhone);

            Message message = Message.creator(
                    new PhoneNumber("whatsapp:" + formattedPhone),  // WhatsApp
                    new PhoneNumber("whatsapp:+14155238886"),        // Sandbox Twilio
                    messageBody
            ).create();

            System.out.println("WhatsApp envoye : " + message.getSid());

        } catch (Exception e) {
            System.err.println("Erreur envoi WhatsApp : " + e.getMessage());
        }
    }

    private String formatPhone(String phone) {
        if (phone.startsWith("+")) return phone;
        if (phone.startsWith("00")) return "+" + phone.substring(2);
        return "+216" + phone;
    }
}