package com.mediqueue.service;

import com.mediqueue.dto.PrescriptionRequest;
import com.mediqueue.dto.PrescriptionResponse;
import com.mediqueue.entity.Prescription;
import com.mediqueue.entity.PrescriptionItem;
import com.mediqueue.entity.QueueToken;
import com.mediqueue.entity.TokenStatus;
import com.mediqueue.repository.PrescriptionRepository;
import com.mediqueue.repository.QueueTokenRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PrescriptionService {

    private final PrescriptionRepository prescriptionRepository;
    private final QueueTokenRepository tokenRepository;
    private final PrescriptionPdfService pdfService;
    private final QueueService queueService;
    private final NotificationService notificationService;

    public PrescriptionService(
            PrescriptionRepository prescriptionRepository,
            QueueTokenRepository tokenRepository,
            PrescriptionPdfService pdfService,
            QueueService queueService,
            NotificationService notificationService
    ) {
        this.prescriptionRepository = prescriptionRepository;
        this.tokenRepository = tokenRepository;
        this.pdfService = pdfService;
        this.queueService = queueService;
        this.notificationService = notificationService;
    }

    @Transactional
    public PrescriptionResponse createOrUpdatePrescription(PrescriptionRequest req) {
        QueueToken token = tokenRepository.findById(req.tokenId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Token not found"));

        Prescription rx = prescriptionRepository.findByTokenId(token.getId()).orElseGet(Prescription::new);
        rx.setToken(token);
        rx.setDoctor(token.getDoctor());
        rx.setDiagnosis(req.diagnosis().trim());
        rx.setVitals(req.vitals());
        rx.setAdvice(req.advice());
        rx.setFollowUpDate(req.followUpDate());
        rx.setCreatedAt(LocalDateTime.now());

        List<PrescriptionItem> items = (req.medicines() == null) ? List.of() : req.medicines().stream()
                .filter(m -> m.medicineName() != null && !m.medicineName().isBlank())
                .map(m -> new PrescriptionItem(
                        m.medicineName().trim(),
                        m.dosage(),
                        m.frequency(),
                        m.duration(),
                        m.instructions()))
                .toList();
        rx.setMedicines(items);

        Prescription saved = prescriptionRepository.save(rx);

        if (Boolean.TRUE.equals(req.markCompleted()) || token.getStatus() != TokenStatus.COMPLETED) {
            token.setStatus(TokenStatus.COMPLETED);
            token.setCompletedAt(LocalDateTime.now());
            tokenRepository.save(token);
        }

        notificationService.sendEmailAlert(token.getPatientEmail(),
                "Digital Prescription Ready (" + token.getTokenNumber() + ")",
                String.format("Hello %s,\n\nYour consultation with %s is complete. Your digital prescription for diagnosis '%s' is ready to download from MediQueue using token %s.\n",
                        token.getPatientName(), token.getDoctor().getName(), saved.getDiagnosis(), token.getTokenNumber()));

        queueService.broadcastOverview();
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public PrescriptionResponse getByTokenId(Long tokenId) {
        Prescription rx = prescriptionRepository.findByTokenId(tokenId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Prescription not found for this token"));
        return toResponse(rx);
    }

    @Transactional(readOnly = true)
    public byte[] getPrescriptionPdfById(Long prescriptionId) {
        Prescription rx = prescriptionRepository.findById(prescriptionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Prescription not found"));
        return pdfService.generatePrescriptionPdf(rx);
    }

    @Transactional(readOnly = true)
    public byte[] getPrescriptionPdfByTokenNumber(String tokenNumber, String phone) {
        Prescription rx = prescriptionRepository
                .findByTokenTokenNumberIgnoreCaseAndTokenQueueDate(tokenNumber.trim(), LocalDate.now())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "No prescription found today for token " + tokenNumber));

        if (phone != null && !phone.isBlank()) {
            String storedDigits = rx.getToken().getPatientPhone().replaceAll("[^0-9]", "");
            String inputDigits = phone.replaceAll("[^0-9]", "");
            if (!storedDigits.endsWith(inputDigits) && !inputDigits.endsWith(storedDigits)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Phone number does not match this token");
            }
        }
        return pdfService.generatePrescriptionPdf(rx);
    }

    private PrescriptionResponse toResponse(Prescription rx) {
        QueueToken token = rx.getToken();
        List<PrescriptionRequest.PrescriptionItemDto> meds = rx.getMedicines().stream()
                .map(m -> new PrescriptionRequest.PrescriptionItemDto(
                        m.getMedicineName(),
                        m.getDosage(),
                        m.getFrequency(),
                        m.getDuration(),
                        m.getInstructions()))
                .toList();

        return new PrescriptionResponse(
                rx.getId(),
                token.getId(),
                token.getTokenNumber(),
                token.getPatientName(),
                token.getPatientAge(),
                token.getPatientGender(),
                token.getPatientPhone(),
                rx.getDoctor().getName(),
                rx.getDoctor().getSpecialization(),
                rx.getDoctor().getQualification(),
                rx.getDoctor().getRegistrationNumber(),
                rx.getDiagnosis(),
                rx.getVitals(),
                meds,
                rx.getAdvice(),
                rx.getFollowUpDate(),
                rx.getCreatedAt()
        );
    }
}
