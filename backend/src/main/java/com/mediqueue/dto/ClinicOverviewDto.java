package com.mediqueue.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ClinicOverviewDto(
        String clinicName,
        String clinicAddress,
        String clinicPhone,
        String tagline,
        List<DoctorQueueSummaryDto> doctors,
        LocalDateTime serverTime
) {}
