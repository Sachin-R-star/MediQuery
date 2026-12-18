package com.mediqueue.controller;

import com.mediqueue.dto.PrescriptionRequest;
import com.mediqueue.dto.PrescriptionResponse;
import com.mediqueue.dto.TokenResponseDto;
import com.mediqueue.security.JwtService;
import com.mediqueue.service.PrescriptionService;
import com.mediqueue.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/doctor")
public class DoctorPrescriptionController {

    private final QueueService queueService;
    private final PrescriptionService prescriptionService;

    public DoctorPrescriptionController(QueueService queueService, PrescriptionService prescriptionService) {
        this.queueService = queueService;
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/queue")
    public List<TokenResponseDto> getDoctorQueue(
            Authentication authentication,
            @RequestParam(required = false) Long doctorId
    ) {
        Long resolvedDoctorId = doctorId;
        if (resolvedDoctorId == null && authentication != null
                && authentication.getPrincipal() instanceof JwtService.JwtClaims claims) {
            resolvedDoctorId = claims.doctorId();
        }
        return queueService.getStaffTokens(LocalDate.now(), resolvedDoctorId, null);
    }

    @PostMapping("/prescriptions")
    public PrescriptionResponse savePrescription(@Valid @RequestBody PrescriptionRequest request) {
        return prescriptionService.createOrUpdatePrescription(request);
    }

    @GetMapping("/prescriptions/token/{tokenId}")
    public PrescriptionResponse getPrescriptionByToken(@PathVariable Long tokenId) {
        return prescriptionService.getByTokenId(tokenId);
    }

    @GetMapping("/prescriptions/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdf(@PathVariable Long id) {
        byte[] pdfBytes = prescriptionService.getPrescriptionPdfById(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=mediqueue-rx-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
