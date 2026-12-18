package com.mediqueue.dto;

import java.time.LocalDate;

public record StaffStatsDto(
        LocalDate date,
        long totalTokens,
        long onlineTokens,
        long walkInTokens,
        long waitingTokens,
        long inProgressTokens,
        long completedTokens,
        long skippedOrCancelledTokens,
        int estimatedAvgWaitMinutes
) {}
