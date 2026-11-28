package com.hospitality.gateway.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import javax.crypto.SecretKey;
import org.junit.jupiter.api.Test;

class JwtValidatorTest {

    private static final String SECRET = "unit-test-secret-key-0123456789-abcdefghij";
    private static final String ISSUER = "hospitality-auth-service";

    private final JwtValidator validator = new JwtValidator(SECRET, ISSUER);

    private String token(String secret, String issuer, long ttlMillis) {
        SecretKey key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        return Jwts.builder().subject("guest1").issuer(issuer).claim("role", "GUEST")
                .expiration(new Date(System.currentTimeMillis() + ttlMillis))
                .signWith(key).compact();
    }

    @Test
    void acceptsValidToken() {
        assertEquals("guest1", validator.validate(token(SECRET, ISSUER, 60_000)).getSubject());
    }

    @Test
    void rejectsWrongSignature() {
        String forged = token("another-secret-key-0123456789-abcdefghijkl", ISSUER, 60_000);
        assertThrows(JwtException.class, () -> validator.validate(forged));
    }

    @Test
    void rejectsWrongIssuer() {
        assertThrows(JwtException.class, () -> validator.validate(token(SECRET, "someone-else", 60_000)));
    }

    @Test
    void rejectsExpiredToken() {
        assertThrows(JwtException.class, () -> validator.validate(token(SECRET, ISSUER, -1_000)));
    }

    @Test
    void rejectsShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtValidator("short", ISSUER));
    }
}
