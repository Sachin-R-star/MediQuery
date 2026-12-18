package com.mediqueue.dto;

import java.util.List;

public record DoctorQueueSummaryDto(
        Long id,
        String name,
        String specialization,
        String qualification,
        String registrationNumber,
        String roomNumber,
        String tokenPrefix,
        int avgConsultMinutes,
        boolean available,
        String scheduleWindow,
        String currentTokenNumber,
        String currentPatientName,
        long waitingCount,
        long completedCount,
        int estimatedNewWaitMinutes,
        List<NextTokenPreview> nextTokens
) {
    public record NextTokenPreview(
            String tokenNumber,
            String patientName,
            String bookingType,
            String priority
    ) {}
}
