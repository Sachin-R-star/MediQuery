package com.mediqueue.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record PrescriptionRequest(
        @NotNull(message = "Token ID is required") Long tokenId,
        @NotBlank(message = "Diagnosis is required") String diagnosis,
        String vitals,
        List<PrescriptionItemDto> medicines,
        String advice,
        LocalDate followUpDate,
        Boolean markCompleted
) {
    public record PrescriptionItemDto(
            String medicineName,
            String dosage,
            String frequency,
            String duration,
            String instructions
    ) {}
}
