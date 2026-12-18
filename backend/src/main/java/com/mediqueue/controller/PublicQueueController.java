package com.mediqueue.controller;

import com.mediqueue.dto.BookTokenRequest;
import com.mediqueue.dto.ClinicOverviewDto;
import com.mediqueue.dto.TokenResponseDto;
import com.mediqueue.entity.BookingType;
import com.mediqueue.service.PrescriptionService;
import com.mediqueue.service.QueueEventService;
import com.mediqueue.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;

@RestController
@RequestMapping("/api")
public class PublicQueueController {

    private final QueueService queueService;
    private final QueueEventService queueEventService;
    private final PrescriptionService prescriptionService;

    public PublicQueueController(
            QueueService queueService,
            QueueEventService queueEventService,
            PrescriptionService prescriptionService
    ) {
        this.queueService = queueService;
        this.queueEventService = queueEventService;
        this.prescriptionService = prescriptionService;
    }

    @GetMapping("/public/clinic")
    public ClinicOverviewDto getClinicOverview() {
        return queueService.getClinicOverview();
    }

    @PostMapping("/public/tokens")
    public TokenResponseDto bookOnlineToken(@Valid @RequestBody BookTokenRequest request) {
        return queueService.bookToken(request, BookingType.ONLINE);
    }

    @GetMapping("/public/tokens/track")
    public TokenResponseDto trackToken(
            @RequestParam String tokenNumber,
            @RequestParam(required = false) String phone
    ) {
        return queueService.trackByTokenNumber(tokenNumber, phone);
    }

    @GetMapping("/public/tokens/phone/{phone}")
    public List<TokenResponseDto> trackByPhone(@PathVariable String phone) {
        return queueService.trackByPhone(phone);
    }

    @PostMapping("/public/tokens/{id}/cancel")
    public TokenResponseDto cancelToken(@PathVariable Long id, @RequestParam String phone) {
        return queueService.cancelByPatient(id, phone);
    }

    @GetMapping("/public/prescriptions/token/{tokenNumber}/pdf")
    public ResponseEntity<byte[]> downloadPrescriptionPdf(
            @PathVariable String tokenNumber,
            @RequestParam(required = false) String phone
    ) {
        byte[] pdfBytes = prescriptionService.getPrescriptionPdfByTokenNumber(tokenNumber, phone);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=prescription-" + tokenNumber + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }

    @GetMapping(value = "/queue/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter streamQueue() {
        return queueEventService.subscribe(queueService.getClinicOverview());
    }
}
