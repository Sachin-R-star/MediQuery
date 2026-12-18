package com.mediqueue.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PrescriptionResponse(
        Long id,
        Long tokenId,
        String tokenNumber,
        String patientName,
        Integer patientAge,
        String patientGender,
        String patientPhone,
        String doctorName,
        String doctorSpecialization,
        String doctorQualification,
        String doctorRegNo,
        String diagnosis,
        String vitals,
        List<PrescriptionRequest.PrescriptionItemDto> medicines,
        String advice,
        LocalDate followUpDate,
        LocalDateTime createdAt
) {}
