package tn.stadna.project.services.arbitrageservices;

import java.awt.*;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.stadna.project.entities.arbitrage;
import tn.stadna.project.repository.ArbitrageRepository;
import tn.stadna.project.services.sponsorservice.EmailService;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
@Service
public class arbitrageservice {
    private final ArbitrageRepository arbitrageRepository;

    public arbitrageservice(ArbitrageRepository arbitrageRepository) {
        this.arbitrageRepository = arbitrageRepository;
    }

    public List<arbitrage> getAll() {
        return arbitrageRepository.findAll();
    }

    public arbitrage getById(Long id) {
        return arbitrageRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Arbitrage not found"));
    }

    public arbitrage create(arbitrage arbitrage) {
        validate(arbitrage);
        return arbitrageRepository.save(arbitrage);
    }

    public arbitrage update(Long id, arbitrage payload) {
        validate(payload);

        arbitrage existing = getById(id);

        existing.setName(payload.getName());
        existing.setCertificationLevel(payload.getCertificationLevel());
        existing.setExperienceYears(payload.getExperienceYears());
        existing.setStatus(payload.getStatus());

        return arbitrageRepository.save(existing);
    }

    public void delete(Long id) {
        if (!arbitrageRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arbitrage not found");
        }
        arbitrageRepository.deleteById(id);
    }

    private void validate(arbitrage arbitrage) {
        if (arbitrage == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Request body is required");
        }
        if (arbitrage.getName() == null || arbitrage.getName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name is required");
        }
        if (arbitrage.getCertificationLevel() == null || arbitrage.getCertificationLevel().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "certificationLevel is required");
        }
        if (arbitrage.getExperienceYears() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "experienceYears is required");
        }
        if (arbitrage.getExperienceYears() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "experienceYears must be positive");
        }
        if (arbitrage.getStatus() == null || arbitrage.getStatus().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
    }
    public Map<String, Object> getStats() {

        List<arbitrage> list = arbitrageRepository.findAll();

        Map<String, Object> stats = new HashMap<>();

        // total
        stats.put("total", list.size());

        // status
        long active = list.stream()
                .filter(a -> a.getStatus() != null && a.getStatus().equalsIgnoreCase("ACTIVE"))
                .count();

        long inactive = list.stream()
                .filter(a -> a.getStatus() != null && a.getStatus().equalsIgnoreCase("INACTIVE"))
                .count();

        long suspended = list.stream()
                .filter(a -> a.getStatus() != null && a.getStatus().equalsIgnoreCase("SUSPENDED"))
                .count();

        stats.put("active", active);
        stats.put("inactive", inactive);
        stats.put("suspended", suspended);

        // expérience moyenne
        double avgExperience = list.stream()
                .mapToInt(a -> a.getExperienceYears() != null ? a.getExperienceYears() : 0)
                .average()
                .orElse(0.0);

        stats.put("avgExperience", avgExperience);

        // expérience classification
        long junior = list.stream()
                .filter(a -> a.getExperienceYears() != null && a.getExperienceYears() < 5)
                .count();

        long senior = list.stream()
                .filter(a -> a.getExperienceYears() != null
                        && a.getExperienceYears() >= 5
                        && a.getExperienceYears() <= 10)
                .count();

        long expert = list.stream()
                .filter(a -> a.getExperienceYears() != null && a.getExperienceYears() > 10)
                .count();

        stats.put("junior", junior);
        stats.put("senior", senior);
        stats.put("expert", expert);

        // plus expérimenté
        arbitrage mostExperienced = list.stream()
                .filter(a -> a.getExperienceYears() != null)
                .max(Comparator.comparing(arbitrage::getExperienceYears))
                .orElse(null);

        stats.put("mostExperienced", mostExperienced);

        return stats;
    }


    @Service
    public class ArbitrageSignatureService {

        @Autowired
        private ArbitrageRepository arbitrageRepository;

        @Autowired
        private EmailService emailService;

        public void signerContrat(Long id, String signatureBase64) throws Exception {
            arbitrage a = arbitrageRepository.findById(id)
                    .orElseThrow(() -> new RuntimeException("Arbitre not found"));

            // Sauvegarder signature
            a.setSignatureBase64(signatureBase64);
            a.setSigned(true);
            arbitrageRepository.save(a);

            // Générer PDF signé
            byte[] pdfSigne = genererPdfSigne(a, signatureBase64);

            // Envoyer email avec PDF signé
            emailService.envoyerPdfSigneArbitre(a, pdfSigne);

            System.out.println("Contrat arbitre signe : " + a.getName());
        }

        private byte[] genererPdfSigne(arbitrage arbitre, String signatureBase64) throws Exception {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 50, 50, 60, 60);
            PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 22, Font.BOLD, new Color(30, 58, 138));
            Font sectionFont = new Font(Font.HELVETICA, 13, Font.BOLD, new Color(30, 58, 138));
            Font bodyFont = new Font(Font.HELVETICA, 11, Font.NORMAL, Color.BLACK);
            Font labelFont = new Font(Font.HELVETICA, 11, Font.BOLD, Color.BLACK);

            String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

            // En-tete
            Paragraph header = new Paragraph("CONTRAT D'ARBITRAGE", titleFont);
            header.setAlignment(Element.ALIGN_CENTER);
            document.add(header);
            document.add(new Paragraph(" "));

            Paragraph dateP = new Paragraph("Date de signature : " + today, bodyFont);
            dateP.setAlignment(Element.ALIGN_RIGHT);
            document.add(dateP);
            document.add(new Paragraph(" "));

            LineSeparator line = new LineSeparator();
            line.setLineColor(new Color(30, 58, 138));
            document.add(new Chunk(line));
            document.add(new Paragraph(" "));

            // Infos arbitre
            document.add(new Paragraph("1. INFORMATIONS DE L'ARBITRE", sectionFont));
            document.add(new Paragraph(" "));

            PdfPTable table = new PdfPTable(2);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{40f, 60f});

            addRow(table, "Nom :", arbitre.getName(), labelFont, bodyFont);
            addRow(table, "Niveau certification :", arbitre.getCertificationLevel(), labelFont, bodyFont);
            addRow(table, "Annees experience :", arbitre.getExperienceYears() + " ans", labelFont, bodyFont);
            addRow(table, "Statut :", arbitre.getStatus(), labelFont, bodyFont);

            document.add(table);
            document.add(new Paragraph(" "));

            // Clauses
            document.add(new Paragraph("2. OBJET DU CONTRAT", sectionFont));
            document.add(new Paragraph(" "));
            document.add(new Paragraph(
                    "Le present contrat definit les conditions dans lesquelles " +
                            arbitre.getName() + " s'engage a exercer ses fonctions d'arbitre " +
                            "dans le cadre de nos evenements sportifs.", bodyFont));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("3. ENGAGEMENTS DE L'ARBITRE", sectionFont));
            document.add(new Paragraph(" "));
            document.add(new Paragraph(
                    "L'arbitre s'engage a respecter le code d'ethique sportive, " +
                            "a assurer son impartialite et a etre disponible selon le calendrier convenu.", bodyFont));
            document.add(new Paragraph(" "));

            document.add(new Paragraph("4. ENGAGEMENTS DE L'ORGANISATEUR", sectionFont));
            document.add(new Paragraph(" "));
            document.add(new Paragraph(
                    "L'organisateur s'engage a fournir toutes les conditions necessaires " +
                            "au bon exercice des fonctions d'arbitrage.", bodyFont));
            document.add(new Paragraph(" "));

            // Signature
            document.add(new Chunk(line));
            document.add(new Paragraph(" "));
            document.add(new Paragraph("5. SIGNATURE DE L'ARBITRE", sectionFont));
            document.add(new Paragraph(" "));

            // Image signature
            String base64Data = signatureBase64.contains(",")
                    ? signatureBase64.split(",")[1]
                    : signatureBase64;

            byte[] sigBytes = Base64.getDecoder().decode(base64Data);
            Image sigImage = Image.getInstance(sigBytes);
            sigImage.scaleToFit(200, 80);
            sigImage.setAlignment(Element.ALIGN_LEFT);
            document.add(sigImage);

            document.add(new Paragraph("Signe electroniquement le " + today, bodyFont));
            document.add(new Paragraph("Nom : " + arbitre.getName(), bodyFont));

            document.close();
            return baos.toByteArray();
        }

        private void addRow(PdfPTable table, String label, String value,
                            Font labelFont, Font bodyFont) {
            PdfPCell l = new PdfPCell(new Phrase(label, labelFont));
            l.setBorder(Rectangle.NO_BORDER);
            l.setPadding(5);
            PdfPCell v = new PdfPCell(new Phrase(value != null ? value : "-", bodyFont));
            v.setBorder(Rectangle.NO_BORDER);
            v.setPadding(5);
            table.addCell(l);
            table.addCell(v);
        }

    }
}
