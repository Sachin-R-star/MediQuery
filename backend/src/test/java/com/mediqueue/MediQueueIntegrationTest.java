package com.mediqueue;

import com.mediqueue.dto.*;
import com.mediqueue.entity.BookingType;
import com.mediqueue.entity.TokenPriority;
import com.mediqueue.entity.TokenStatus;
import com.mediqueue.service.PrescriptionService;
import com.mediqueue.service.QueueService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:mediqueue_test;DB_CLOSE_DELAY=-1")
@ActiveProfiles("h2")
class MediQueueIntegrationTest {

    @Autowired
    private QueueService queueService;

    @Autowired
    private PrescriptionService prescriptionService;

    @Test
    void fullPatientQueueAndPrescriptionFlowWorks() {
        ClinicOverviewDto overview = queueService.getClinicOverview();
        assertThat(overview.doctors()).hasSizeGreaterThanOrEqualTo(3);

        DoctorQueueSummaryDto doctor = overview.doctors().get(0);

        // 1. Book an online token from home
        TokenResponseDto onlineToken = queueService.bookToken(
                new BookTokenRequest(
                        doctor.id(),
                        "Meera Kapoor",
                        "9811122233",
                        31,
                        "Female",
                        "meera@example.com",
                        "Mild fever and headache",
                        "Evening OPD",
                        TokenPriority.NORMAL
                ),
                BookingType.ONLINE
        );

        assertThat(onlineToken.tokenNumber()).startsWith(doctor.tokenPrefix() + "-");
        assertThat(onlineToken.status()).isEqualTo(TokenStatus.WAITING);
        assertThat(onlineToken.estimatedWaitMinutes()).isGreaterThanOrEqualTo(0);

        // 2. Book an URGENT walk-in token via reception -> must jump ahead of NORMAL waiting tokens
        TokenResponseDto urgentWalkIn = queueService.bookToken(
                new BookTokenRequest(
                        doctor.id(),
                        "Arjun Malhotra",
                        "9811122244",
                        65,
                        "Male",
                        null,
                        "Chest discomfort",
                        "Immediate Walk-in",
                        TokenPriority.URGENT
                ),
                BookingType.WALK_IN
        );

        assertThat(urgentWalkIn.priority()).isEqualTo(TokenPriority.URGENT);
        assertThat(urgentWalkIn.patientsAhead()).isZero();

        // 3. Call next token -> urgent walk-in should be called first
        TokenResponseDto called = queueService.callNextToken(doctor.id());
        assertThat(called.id()).isEqualTo(urgentWalkIn.id());
        assertThat(called.status()).isEqualTo(TokenStatus.CALLED);

        // 4. Doctor writes digital prescription & generates PDF
        PrescriptionResponse rx = prescriptionService.createOrUpdatePrescription(
                new PrescriptionRequest(
                        called.id(),
                        "Acute Gastritis & Mild Hypertension",
                        "BP 142/88 mmHg, Temp 98.4 F, Pulse 84 bpm",
                        List.of(
                                new PrescriptionRequest.PrescriptionItemDto("Pantoprazole", "40 mg", "1-0-0", "7 days", "Before breakfast"),
                                new PrescriptionRequest.PrescriptionItemDto("Amlodipine", "5 mg", "0-0-1", "15 days", "After dinner")
                        ),
                        "Low salt diet, avoid spicy food, review with BP log.",
                        LocalDate.now().plusDays(7),
                        true
                )
        );

        assertThat(rx.id()).isNotNull();
        assertThat(rx.medicines()).hasSize(2);

        byte[] pdfBytes = prescriptionService.getPrescriptionPdfById(rx.id());
        assertThat(pdfBytes).isNotEmpty();
        String header = new String(pdfBytes, 0, 5, StandardCharsets.US_ASCII);
        assertThat(header).isEqualTo("%PDF-");

        // 5. Patient tracks token and sees COMPLETED + prescription ready
        TokenResponseDto tracked = queueService.trackByTokenNumber(called.tokenNumber(), "9811122244");
        assertThat(tracked.status()).isEqualTo(TokenStatus.COMPLETED);
        assertThat(tracked.hasPrescription()).isTrue();
        assertThat(tracked.prescriptionId()).isEqualTo(rx.id());
    }
}
