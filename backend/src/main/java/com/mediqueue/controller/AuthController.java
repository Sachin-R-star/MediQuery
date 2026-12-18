package com.mediqueue.controller;

import com.mediqueue.dto.LoginRequest;
import com.mediqueue.dto.LoginResponse;
import com.mediqueue.entity.StaffUser;
import com.mediqueue.repository.StaffUserRepository;
import com.mediqueue.security.JwtService;
import com.mediqueue.service.ApiException;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final StaffUserRepository staffUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthController(
            StaffUserRepository staffUserRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService
    ) {
        this.staffUserRepository = staffUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest req) {
        StaffUser user = staffUserRepository.findByUsernameIgnoreCase(req.username().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }

        String token = jwtService.generateToken(user.getUsername(), user.getRole().name(), user.getDoctorId());
        return new LoginResponse(token, user.getUsername(), user.getFullName(), user.getRole().name(), user.getDoctorId());
    }

    @GetMapping("/me")
    public LoginResponse me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof JwtService.JwtClaims claims)) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        StaffUser user = staffUserRepository.findByUsernameIgnoreCase(claims.username())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "User not found"));
        return new LoginResponse(null, user.getUsername(), user.getFullName(), user.getRole().name(), user.getDoctorId());
    }
}
