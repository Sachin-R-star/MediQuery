package com.mediqueue.dto;

public record LoginResponse(
        String token,
        String username,
        String fullName,
        String role,
        Long doctorId
) {}
