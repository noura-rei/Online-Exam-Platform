package com.examplatform.user_service.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {

    private final SecretKey signingKey;
    private final long expirationSeconds;

    public JwtTokenService(
            @Value("${security.jwt.secret:${GATEWAY_JWT_SECRET:}}") String secret,
            @Value("${security.jwt.expiration-seconds:3600}") long expirationSeconds) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("JWT secret must not be blank");
        }
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("JWT secret must be at least 32 UTF-8 bytes for HS256");
        }
        if (expirationSeconds <= 0) {
            throw new IllegalArgumentException("JWT expiration-seconds must be positive");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationSeconds = expirationSeconds;
    }

    public String generateToken(Long userId, String email, String role) {
        if (userId == null) {
            throw new IllegalArgumentException("userId must not be null");
        }
        String normalizedRole = (role == null || role.isBlank()) ? "STUDENT" : role.trim();
        String subject = (email != null && !email.isBlank()) ? email.trim() : String.valueOf(userId);

        Instant now = Instant.now();
        Instant expiration = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
                .subject(subject)
                .claim("userId", userId)
                .claim("role", normalizedRole)
                .issuedAt(Date.from(now))
                .notBefore(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }
}