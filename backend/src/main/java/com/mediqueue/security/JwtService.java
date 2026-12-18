package com.mediqueue.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class JwtService {

    private static final String HEADER_B64 = Base64.getUrlEncoder().withoutPadding()
            .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));
    private static final Pattern SUB_PATTERN = Pattern.compile("\"sub\":\"([^\"]+)\"");
    private static final Pattern ROLE_PATTERN = Pattern.compile("\"role\":\"([^\"]+)\"");
    private static final Pattern DOC_PATTERN = Pattern.compile("\"doctorId\":(\\d+|null)");
    private static final Pattern EXP_PATTERN = Pattern.compile("\"exp\":(\\d+)");

    private final byte[] secretBytes;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms:86400000}") long expirationMs
    ) {
        String normalized = secret.length() >= 32 ? secret : (secret + "0".repeat(32 - secret.length()));
        this.secretBytes = normalized.getBytes(StandardCharsets.UTF_8);
        this.expirationMs = expirationMs;
    }

    public String generateToken(String username, String role, Long doctorId) {
        long expEpochSec = Instant.now().plusMillis(expirationMs).getEpochSecond();
        String safeSub = escapeJson(username);
        String safeRole = escapeJson(role);
        String docValue = doctorId != null ? String.valueOf(doctorId) : "null";

        String payload = String.format(
                "{\"sub\":\"%s\",\"role\":\"%s\",\"doctorId\":%s,\"exp\":%d}",
                safeSub, safeRole, docValue, expEpochSec
        );
        String payloadB64 = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8));
        String signingInput = HEADER_B64 + "." + payloadB64;
        String signatureB64 = sign(signingInput);
        return signingInput + "." + signatureB64;
    }

    public Optional<JwtClaims> parseAndValidate(String token) {
        try {
            if (token == null || token.isBlank()) {
                return Optional.empty();
            }
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return Optional.empty();
            }
            String signingInput = parts[0] + "." + parts[1];
            String expectedSig = sign(signingInput);
            if (!MessageDigest.isEqual(
                    expectedSig.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return Optional.empty();
            }

            String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
            String username = extractGroup(SUB_PATTERN, payload);
            String role = extractGroup(ROLE_PATTERN, payload);
            String docStr = extractGroup(DOC_PATTERN, payload);
            String expStr = extractGroup(EXP_PATTERN, payload);
            if (username == null || role == null || expStr == null) {
                return Optional.empty();
            }

            long exp = Long.parseLong(expStr);
            if (Instant.now().getEpochSecond() > exp) {
                return Optional.empty();
            }

            Long doctorId = (docStr != null && !"null".equals(docStr)) ? Long.parseLong(docStr) : null;
            return Optional.of(new JwtClaims(username, role, doctorId));
        } catch (Exception ex) {
            return Optional.empty();
        }
    }

    private String sign(String input) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
            byte[] signature = mac.doFinal(input.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign JWT", ex);
        }
    }

    private String extractGroup(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1) : null;
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public record JwtClaims(String username, String role, Long doctorId) {}
}
