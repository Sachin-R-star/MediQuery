package com.mediqueue.controller;

import com.mediqueue.dto.*;
import com.mediqueue.entity.BookingType;
import com.mediqueue.entity.TokenStatus;
import com.mediqueue.service.QueueService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class StaffQueueController {

    private final QueueService queueService;

    public StaffQueueController(QueueService queueService) {
        this.queueService = queueService;
    }

    @GetMapping("/tokens")
    public List<TokenResponseDto> listTokens(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) TokenStatus status
    ) {
        return queueService.getStaffTokens(date, doctorId, status);
    }

    @PostMapping("/tokens/walkin")
    public TokenResponseDto registerWalkIn(@Valid @RequestBody BookTokenRequest request) {
        return queueService.bookToken(request, BookingType.WALK_IN);
    }

    @PatchMapping("/tokens/{id}/status")
    public TokenResponseDto updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody TokenStatusUpdateRequest request
    ) {
        return queueService.updateTokenStatus(id, request.status());
    }

    @PostMapping("/doctors/{doctorId}/call-next")
    public TokenResponseDto callNext(@PathVariable Long doctorId) {
        return queueService.callNextToken(doctorId);
    }

    @PatchMapping("/doctors/{doctorId}/availability")
    public DoctorQueueSummaryDto updateAvailability(
            @PathVariable Long doctorId,
            @RequestBody DoctorAvailabilityRequest request
    ) {
        return queueService.updateDoctorAvailability(doctorId, request);
    }

    @GetMapping("/stats")
    public StaffStatsDto getStats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return queueService.getStaffStats(date);
    }
}
