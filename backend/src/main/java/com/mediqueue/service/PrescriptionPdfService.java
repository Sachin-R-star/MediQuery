package com.mediqueue.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.mediqueue.entity.Prescription;
import com.mediqueue.entity.PrescriptionItem;
import com.mediqueue.entity.QueueToken;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class PrescriptionPdfService {

    private static final Color BRAND_TEAL = new Color(15, 118, 110);
    private static final Color LIGHT_BG = new Color(240, 253, 250);
    private static final Color BORDER_GRAY = new Color(203, 213, 225);
    private static final Color TEXT_DARK = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(71, 85, 105);

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DATETIME_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private final String clinicName;
    private final String clinicAddress;
    private final String clinicPhone;

    public PrescriptionPdfService(
            @Value("${app.clinic.name:MediQueue Care Clinic}") String clinicName,
            @Value("${app.clinic.address:12 MG Road, Sector 4, City Center}") String clinicAddress,
            @Value("${app.clinic.phone:+91-98765-43210}") String clinicPhone
    ) {
        this.clinicName = clinicName;
        this.clinicAddress = clinicAddress;
        this.clinicPhone = clinicPhone;
    }

    public byte[] generatePrescriptionPdf(Prescription prescription) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 36, 36, 36, 36);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font clinicFont = new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE);
            Font clinicSubFont = new Font(Font.HELVETICA, 9, Font.NORMAL, new Color(204, 251, 241));
            Font sectionTitleFont = new Font(Font.HELVETICA, 11, Font.BOLD, BRAND_TEAL);
            Font labelFont = new Font(Font.HELVETICA, 9, Font.BOLD, TEXT_MUTED);
            Font valueFont = new Font(Font.HELVETICA, 10, Font.NORMAL, TEXT_DARK);
            Font boldValueFont = new Font(Font.HELVETICA, 10, Font.BOLD, TEXT_DARK);
            Font tableHeaderFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);
            Font rxSymbolFont = new Font(Font.HELVETICA, 18, Font.BOLD, BRAND_TEAL);

            // 1. Clinic Header Banner
            PdfPTable banner = new PdfPTable(2);
            banner.setWidthPercentage(100);
            banner.setWidths(new float[]{65, 35});

            PdfPCell leftHeader = new PdfPCell();
            leftHeader.setBackgroundColor(BRAND_TEAL);
            leftHeader.setBorder(Rectangle.NO_BORDER);
            leftHeader.setPadding(14);
            leftHeader.addElement(new Paragraph(clinicName, clinicFont));
            leftHeader.addElement(new Paragraph(clinicAddress + "  |  Ph: " + clinicPhone, clinicSubFont));

            PdfPCell rightHeader = new PdfPCell();
            rightHeader.setBackgroundColor(BRAND_TEAL);
            rightHeader.setBorder(Rectangle.NO_BORDER);
            rightHeader.setPadding(14);
            rightHeader.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph docTitle = new Paragraph("DIGITAL PRESCRIPTION", new Font(Font.HELVETICA, 11, Font.BOLD, Color.WHITE));
            docTitle.setAlignment(Element.ALIGN_RIGHT);
            Paragraph dateLine = new Paragraph("Date: " + prescription.getCreatedAt().format(DATETIME_FMT), clinicSubFont);
            dateLine.setAlignment(Element.ALIGN_RIGHT);
            rightHeader.addElement(docTitle);
            rightHeader.addElement(dateLine);

            banner.addCell(leftHeader);
            banner.addCell(rightHeader);
            banner.setSpacingAfter(14);
            document.add(banner);

            // 2. Doctor & Patient Information Grid
            QueueToken token = prescription.getToken();
            PdfPTable infoGrid = new PdfPTable(2);
            infoGrid.setWidthPercentage(100);
            infoGrid.setWidths(new float[]{50, 50});
            infoGrid.setSpacingAfter(12);

            PdfPCell doctorCell = createBoxCell();
            doctorCell.addElement(new Paragraph("CONSULTING DOCTOR", labelFont));
            doctorCell.addElement(new Paragraph(prescription.getDoctor().getName(), boldValueFont));
            doctorCell.addElement(new Paragraph(
                    prescription.getDoctor().getQualification() + " • " + prescription.getDoctor().getSpecialization(),
                    valueFont));
            doctorCell.addElement(new Paragraph(
                    "Reg. No: " + prescription.getDoctor().getRegistrationNumber() + "  |  " + prescription.getDoctor().getRoomNumber(),
                    new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_MUTED)));

            PdfPCell patientCell = createBoxCell();
            patientCell.addElement(new Paragraph("PATIENT DETAILS", labelFont));
            String ageGender = (token.getPatientAge() != null ? token.getPatientAge() + " yrs" : "Age N/A")
                    + (token.getPatientGender() != null && !token.getPatientGender().isBlank() ? " / " + token.getPatientGender() : "");
            patientCell.addElement(new Paragraph(token.getPatientName() + "  (" + ageGender + ")", boldValueFont));
            patientCell.addElement(new Paragraph("Token: " + token.getTokenNumber() + "  |  Phone: " + token.getPatientPhone(), valueFont));
            if (token.getSymptoms() != null && !token.getSymptoms().isBlank()) {
                patientCell.addElement(new Paragraph("Chief Complaints: " + token.getSymptoms(),
                        new Font(Font.HELVETICA, 9, Font.NORMAL, TEXT_MUTED)));
            }

            infoGrid.addCell(doctorCell);
            infoGrid.addCell(patientCell);
            document.add(infoGrid);

            // 3. Vitals & Diagnosis
            PdfPTable clinicalBox = new PdfPTable(1);
            clinicalBox.setWidthPercentage(100);
            clinicalBox.setSpacingAfter(14);
            PdfPCell clinicalCell = new PdfPCell();
            clinicalCell.setBackgroundColor(LIGHT_BG);
            clinicalCell.setBorderColor(BORDER_GRAY);
            clinicalCell.setBorderWidth(0.8f);
            clinicalCell.setPadding(10);

            if (prescription.getVitals() != null && !prescription.getVitals().isBlank()) {
                Paragraph vitalsP = new Paragraph();
                vitalsP.add(new Chunk("Vitals: ", labelFont));
                vitalsP.add(new Chunk(prescription.getVitals(), valueFont));
                vitalsP.setSpacingAfter(4);
                clinicalCell.addElement(vitalsP);
            }
            Paragraph diagP = new Paragraph();
            diagP.add(new Chunk("Diagnosis: ", labelFont));
            diagP.add(new Chunk(prescription.getDiagnosis(), boldValueFont));
            clinicalCell.addElement(diagP);
            clinicalBox.addCell(clinicalCell);
            document.add(clinicalBox);

            // 4. Rx Medications Table
            Paragraph rxHeader = new Paragraph("Rx  Medications", rxSymbolFont);
            rxHeader.setSpacingAfter(8);
            document.add(rxHeader);

            PdfPTable medTable = new PdfPTable(6);
            medTable.setWidthPercentage(100);
            medTable.setWidths(new float[]{6, 28, 14, 16, 14, 22});
            medTable.setSpacingAfter(16);

            String[] headers = {"#", "Medicine", "Dosage", "Frequency", "Duration", "Instructions"};
            for (String h : headers) {
                PdfPCell hc = new PdfPCell(new Phrase(h, tableHeaderFont));
                hc.setBackgroundColor(BRAND_TEAL);
                hc.setBorderColor(BRAND_TEAL);
                hc.setPadding(7);
                medTable.addCell(hc);
            }

            if (prescription.getMedicines() == null || prescription.getMedicines().isEmpty()) {
                PdfPCell emptyCell = new PdfPCell(new Phrase("No medications prescribed; follow clinical advice below.", valueFont));
                emptyCell.setColspan(6);
                emptyCell.setPadding(10);
                emptyCell.setBorderColor(BORDER_GRAY);
                medTable.addCell(emptyCell);
            } else {
                int idx = 1;
                for (PrescriptionItem item : prescription.getMedicines()) {
                    Color rowBg = (idx % 2 == 0) ? new Color(248, 250, 252) : Color.WHITE;
                    addMedCell(medTable, String.valueOf(idx++), valueFont, rowBg);
                    addMedCell(medTable, safe(item.getMedicineName()), boldValueFont, rowBg);
                    addMedCell(medTable, safe(item.getDosage()), valueFont, rowBg);
                    addMedCell(medTable, safe(item.getFrequency()), valueFont, rowBg);
                    addMedCell(medTable, safe(item.getDuration()), valueFont, rowBg);
                    addMedCell(medTable, safe(item.getInstructions()), valueFont, rowBg);
                }
            }
            document.add(medTable);

            // 5. Advice & Follow-up
            if ((prescription.getAdvice() != null && !prescription.getAdvice().isBlank())
                    || prescription.getFollowUpDate() != null) {
                Paragraph adviceTitle = new Paragraph("Clinical Advice & Follow-Up", sectionTitleFont);
                adviceTitle.setSpacingAfter(6);
                document.add(adviceTitle);

                if (prescription.getAdvice() != null && !prescription.getAdvice().isBlank()) {
                    Paragraph adviceP = new Paragraph(prescription.getAdvice(), valueFont);
                    adviceP.setSpacingAfter(6);
                    document.add(adviceP);
                }
                if (prescription.getFollowUpDate() != null) {
                    Paragraph followP = new Paragraph("Next Follow-up Visit: " + prescription.getFollowUpDate().format(DATE_FMT), boldValueFont);
                    followP.setSpacingAfter(16);
                    document.add(followP);
                }
            }

            // 6. Signature & Footer
            PdfPTable footer = new PdfPTable(2);
            footer.setWidthPercentage(100);
            footer.setSpacingBefore(24);
            footer.setWidths(new float[]{60, 40});

            PdfPCell noteCell = new PdfPCell();
            noteCell.setBorder(Rectangle.TOP);
            noteCell.setBorderColor(BORDER_GRAY);
            noteCell.setPaddingTop(10);
            noteCell.addElement(new Paragraph("Generated digitally via MediQueue OPD System.",
                    new Font(Font.HELVETICA, 8, Font.ITALIC, TEXT_MUTED)));
            noteCell.addElement(new Paragraph("Valid for Token " + token.getTokenNumber() + " (" + token.getQueueDate().format(DATE_FMT) + ")",
                    new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED)));

            PdfPCell sigCell = new PdfPCell();
            sigCell.setBorder(Rectangle.TOP);
            sigCell.setBorderColor(BORDER_GRAY);
            sigCell.setPaddingTop(10);
            Paragraph sigName = new Paragraph(prescription.getDoctor().getName(), boldValueFont);
            sigName.setAlignment(Element.ALIGN_RIGHT);
            Paragraph sigReg = new Paragraph("Reg. No: " + prescription.getDoctor().getRegistrationNumber(),
                    new Font(Font.HELVETICA, 8, Font.NORMAL, TEXT_MUTED));
            sigReg.setAlignment(Element.ALIGN_RIGHT);
            sigCell.addElement(sigName);
            sigCell.addElement(sigReg);

            footer.addCell(noteCell);
            footer.addCell(sigCell);
            document.add(footer);

            document.close();
            return out.toByteArray();
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to generate prescription PDF", ex);
        }
    }

    private PdfPCell createBoxCell() {
        PdfPCell cell = new PdfPCell();
        cell.setBorderColor(BORDER_GRAY);
        cell.setBorderWidth(0.8f);
        cell.setPadding(10);
        return cell;
    }

    private void addMedCell(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(BORDER_GRAY);
        cell.setPadding(6);
        table.addCell(cell);
    }

    private String safe(String value) {
        return (value == null || value.isBlank()) ? "-" : value;
    }
}
