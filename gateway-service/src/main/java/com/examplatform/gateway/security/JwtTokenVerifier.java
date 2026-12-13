package com.examplatform.gateway.security;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.util.Base64;

@Component
public class JwtTokenVerifier {
    private static final String HMAC_SHA256 = "HmacSHA256";

    private final ObjectMapper objectMapper;
    private final byte[] secret;
    private final Clock clock;

    public JwtTokenVerifier(
            ObjectMapper objectMapper,
            @Value("${gateway.jwt.secret}") String secret,
            Clock clock) {
        this.objectMapper = objectMapper;
        this.secret = secret.getBytes(StandardCharsets.UTF_8);
        this.clock = clock;
        if (this.secret.length < 32) {
            throw new IllegalArgumentException("gateway.jwt.secret must contain at least 32 bytes");
        }
    }

    public VerifiedIdentity verify(String token) {
        try {
            String[] parts = token.split("\\.", -1);
            if (parts.length != 3) {
                return null;
            }

            JsonNode header = parseJson(decode(parts[0]));
            if (header == null || !"HS256".equals(text(header, "alg"))) {
                return null;
            }
            if (!MessageDigest.isEqual(
                    sign(parts[0] + "." + parts[1]),
                    Base64.getUrlDecoder().decode(parts[2]))) {
                return null;
            }

            JsonNode claims = parseJson(decode(parts[1]));
            if (claims == null) {
                return null;
            }
            JsonNode expiration = claims.get("exp");
            if (expiration == null || !expiration.canConvertToLong()
                    || clock.instant().getEpochSecond() >= expiration.longValue()) {
                return null;
            }
            JsonNode notBefore = claims.get("nbf");
            if (notBefore != null && (!notBefore.canConvertToLong()
                    || clock.instant().getEpochSecond() < notBefore.longValue())) {
                return null;
            }

            String userId = claimText(claims, "userId");
            if (userId == null) {
                userId = claimText(claims, "sub");
            }
            String role = claimText(claims, "role");
            if (userId == null || userId.isBlank()
                    || !("STUDENT".equals(role) || "TEACHER".equals(role)|| "INSTRUCTOR".equals(role) || "ADMIN".equals(role))) {
                return null;
            }
            return new VerifiedIdentity(userId, role);
        } catch (IllegalArgumentException | JacksonException | GeneralSecurityException e) {
            return null;
        }
    }

    private JsonNode parseJson(byte[] value) throws JacksonException {
        return objectMapper.readTree(value);
    }

    private byte[] decode(String value) {
        return Base64.getUrlDecoder().decode(value);
    }

    private byte[] sign(String value) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC_SHA256);
        mac.init(new SecretKeySpec(secret, HMAC_SHA256));
        return mac.doFinal(value.getBytes(StandardCharsets.US_ASCII));
    }

    private static String text(JsonNode node, String field) {
        return node != null && node.has(field) && node.get(field).isTextual()
                ? node.get(field).textValue()
                : null;
    }

    private static String claimText(JsonNode claims, String field) {
        JsonNode value = claims.get(field);
        if (value == null || value.isNull()) {
            return null;
        }
        return value.isTextual() || value.isNumber() ? value.asText() : null;
    }
}
