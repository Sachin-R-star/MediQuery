package com.mediqueue.dto;

import com.mediqueue.entity.BookingType;
import com.mediqueue.entity.TokenPriority;
import com.mediqueue.entity.TokenStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TokenResponseDto(
        Long id,
        String tokenNumber,
        LocalDate queueDate,
        int sequenceNumber,
        String patientName,
        String patientPhone,
        Integer patientAge,
        String patientGender,
        String patientEmail,
        String symptoms,
        String slotWindow,
        BookingType bookingType,
        TokenPriority priority,
        TokenStatus status,
        Long doctorId,
        String doctorName,
        String doctorSpecialization,
        String roomNumber,
        LocalDateTime bookedAt,
        LocalDateTime calledAt,
        LocalDateTime completedAt,
        int patientsAhead,
        int estimatedWaitMinutes,
        String currentServingToken,
        boolean hasPrescription,
        Long prescriptionId
) {}
