package tn.stadna.project.services.sponsorservice;

import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import com.lowagie.text.pdf.draw.LineSeparator;
import org.springframework.stereotype.Service;
import tn.stadna.project.entities.sponsor;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Service
public class PdfGeneratorService {

    public byte[] generateContrat(sponsor sponsor) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 50, 50, 60, 60);
        PdfWriter.getInstance(document, baos);
        document.open();

        Font titleFont   = new Font(Font.HELVETICA, 22, Font.BOLD, new Color(30, 58, 138));
        Font sectionFont = new Font(Font.HELVETICA, 13, Font.BOLD, new Color(30, 58, 138));
        Font bodyFont    = new Font(Font.HELVETICA, 11, Font.NORMAL, Color.BLACK);
        Font labelFont   = new Font(Font.HELVETICA, 11, Font.BOLD, Color.BLACK);

        String today = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

        // En-tete
        Paragraph header = new Paragraph("CONTRAT DE SPONSORING", titleFont);
        header.setAlignment(Element.ALIGN_CENTER);
        document.add(header);
        document.add(new Paragraph(" "));

        Paragraph dateP = new Paragraph("Date : " + today, bodyFont);
        dateP.setAlignment(Element.ALIGN_RIGHT);
        document.add(dateP);
        document.add(new Paragraph(" "));

        LineSeparator line = new LineSeparator();
        line.setLineColor(new Color(30, 58, 138));
        document.add(new Chunk(line));
        document.add(new Paragraph(" "));

        // Infos Sponsor
        document.add(new Paragraph("1. INFORMATIONS DU SPONSOR", sectionFont));
        document.add(new Paragraph(" "));

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{35f, 65f});

        addTableRow(table, "Nom :",          sponsor.getName(),         labelFont, bodyFont);
        addTableRow(table, "Societe :",      sponsor.getCompanyName(),  labelFont, bodyFont);
        addTableRow(table, "Email :",        sponsor.getContactEmail(), labelFont, bodyFont);
        addTableRow(table, "Telephone :",    sponsor.getPhone(),        labelFont, bodyFont);

        document.add(table);
        document.add(new Paragraph(" "));

        // Clauses
        document.add(new Paragraph("2. OBJET DU CONTRAT", sectionFont));
        document.add(new Paragraph(" "));
        document.add(new Paragraph(
                "Le present contrat a pour objet de definir les conditions dans lesquelles " +
                        sponsor.getCompanyName() + " s'engage a soutenir financierement notre evenement " +
                        "en tant que sponsor officiel.", bodyFont));
        document.add(new Paragraph(" "));

        document.add(new Paragraph("3. ENGAGEMENTS DU SPONSOR", sectionFont));
        document.add(new Paragraph(" "));
        document.add(new Paragraph(
                "Le sponsor s'engage a respecter les termes et conditions definis dans le " +
                        "present contrat et a assurer sa participation active a l'evenement.", bodyFont));
        document.add(new Paragraph(" "));

        document.add(new Paragraph("4. ENGAGEMENTS DE L'ORGANISATEUR", sectionFont));
        document.add(new Paragraph(" "));
        document.add(new Paragraph(
                "En contrepartie, l'organisateur s'engage a assurer la visibilite du sponsor " +
                        "sur tous les supports de communication (affiches, reseaux sociaux, site web).", bodyFont));
        document.add(new Paragraph(" "));

        // Signatures
        document.add(new Chunk(line));
        document.add(new Paragraph(" "));
        document.add(new Paragraph("5. SIGNATURES", sectionFont));
        document.add(new Paragraph(" "));

        PdfPTable sigTable = new PdfPTable(2);
        sigTable.setWidthPercentage(100);

        PdfPCell cell1 = new PdfPCell(new Phrase("L'Organisateur\n\n\n_____________________", bodyFont));
        cell1.setBorder(Rectangle.NO_BORDER);
        cell1.setHorizontalAlignment(Element.ALIGN_CENTER);

        PdfPCell cell2 = new PdfPCell(new Phrase("Le Sponsor\n\n\n_____________________", bodyFont));
        cell2.setBorder(Rectangle.NO_BORDER);
        cell2.setHorizontalAlignment(Element.ALIGN_CENTER);

        sigTable.addCell(cell1);
        sigTable.addCell(cell2);
        document.add(sigTable);

        document.close();
        return baos.toByteArray();
    }

    private void addTableRow(PdfPTable table, String label, String value,
                             Font labelFont, Font bodyFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(5);

        PdfPCell valueCell = new PdfPCell(new Phrase(value != null ? value : "-", bodyFont));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(5);

        table.addCell(labelCell);
        table.addCell(valueCell);
    }
}