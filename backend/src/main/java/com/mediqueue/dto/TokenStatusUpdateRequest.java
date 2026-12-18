package com.mediqueue.dto;

import com.mediqueue.entity.TokenStatus;
import jakarta.validation.constraints.NotNull;

public record TokenStatusUpdateRequest(
        @NotNull(message = "Status is required") TokenStatus status
) {}
