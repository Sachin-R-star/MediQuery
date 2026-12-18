package com.mediqueue.dto;

import com.mediqueue.entity.TokenPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record BookTokenRequest(
        @NotNull(message = "Doctor is required") Long doctorId,
        @NotBlank(message = "Patient name is required") String patientName,
        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[0-9+\\-\\s]{8,16}$", message = "Enter a valid phone number")
        String patientPhone,
        Integer patientAge,
        String patientGender,
        String patientEmail,
        String symptoms,
        String slotWindow,
        TokenPriority priority
) {}
