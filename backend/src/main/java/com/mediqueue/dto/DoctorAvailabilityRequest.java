package com.mediqueue.dto;

public record DoctorAvailabilityRequest(
        Boolean available,
        Integer avgConsultMinutes
) {}
