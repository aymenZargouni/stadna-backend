package tn.stadna.project.services.sponsorservice;

import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.arbitrage;
import tn.stadna.project.entities.sponsor;

@Service
public class Emailservice {

    @Autowired
    private JavaMailSender mailSender;

    @Autowired
    private PdfGeneratorService pdfGeneratorService;

    @Value("${spring.mail.username}")
    private String fromEmail;

    public void envoyerContratSponsoring(sponsor sponsor) {
        try {
            byte[] pdfBytes = pdfGeneratorService.generateContrat(sponsor);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(sponsor.getContactEmail());
            helper.setSubject("Contrat de Sponsoring - Bienvenue " + sponsor.getName());
            helper.setText(buildEmailBody(sponsor), true);

            helper.addAttachment(
                    "Contrat_Sponsoring_" + sponsor.getName().replaceAll("\\s+", "_") + ".pdf",
                    new org.springframework.core.io.ByteArrayResource(pdfBytes),
                    "application/pdf"
            );

            mailSender.send(message);
            System.out.println("Email envoye a : " + sponsor.getContactEmail());

        } catch (Exception e) {
            System.err.println("Erreur envoi email : " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String buildEmailBody(sponsor sponsor) {
        return """
                <html>
                <body style="font-family: Arial, sans-serif; color: #333;">
                    <h2 style="color: #1e3a8a;">Bienvenue, %s !</h2>
                    <p>Nous sommes ravis de compter <strong>%s</strong> parmi nos sponsors officiels.</p>
                    <p>Veuillez trouver en piece jointe votre <strong>contrat de sponsoring</strong>.</p>
                    <br>
                    <p><strong>Recapitulatif :</strong></p>
                    <ul>
                        <li>Nom : %s</li>
                        <li>Societe : %s</li>
                        <li>Email : %s</li>
                        <li>Telephone : %s</li>
                    </ul>
                    <br>
                    <p>N'hesitez pas a nous contacter pour toute question.</p>
                    <p style="color: #1e3a8a;"><strong>L'equipe organisatrice</strong></p>
                </body>
                </html>
                """.formatted(
                sponsor.getName(),
                sponsor.getCompanyName(),
                sponsor.getName(),
                sponsor.getCompanyName(),
                sponsor.getContactEmail(),
                sponsor.getPhone()
        );
    }
    public void envoyerPdfSigneArbitre(arbitrage arbitre, byte[] pdfBytes) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(arbitre.getEmail());
            helper.setSubject("Contrat d'arbitrage signe - " + arbitre.getName());
            helper.setText("""
            <html>
            <body style="font-family: Arial, sans-serif; color: #333;">
                <h2 style="color: #1e3a8a;">Contrat signe !</h2>
                <p>Bonjour <strong>%s</strong>,</p>
                <p>Votre contrat d'arbitrage a ete signe avec succes.</p>
                <p>Veuillez trouver en piece jointe votre contrat signe.</p>
                <ul>
                    <li>Niveau : %s</li>
                    <li>Experience : %s ans</li>
                    <li>Statut : %s</li>
                </ul>
                <p style="color: #1e3a8a;"><strong>L'equipe organisatrice</strong></p>
            </body>
            </html>
        """.formatted(
                    arbitre.getName(),
                    arbitre.getCertificationLevel(),
                    arbitre.getExperienceYears(),
                    arbitre.getStatus()
            ), true);

            helper.addAttachment(
                    "Contrat_Arbitre_" + arbitre.getName().replaceAll("\\s+", "_") + ".pdf",
                    new org.springframework.core.io.ByteArrayResource(pdfBytes),
                    "application/pdf"
            );

            mailSender.send(message);
            System.out.println("PDF signe envoye a : " + arbitre.getEmail());

        } catch (Exception e) {
            System.err.println("Erreur envoi PDF arbitre : " + e.getMessage());
        }
    }
}