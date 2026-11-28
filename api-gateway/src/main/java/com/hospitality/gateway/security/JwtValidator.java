package com.hospitality.gateway.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Verifies signature, issuer and expiry locally with the shared HS256 secret.
 * Local verification means no network hop to auth-service on every request.
 */
@Component
public class JwtValidator {

    private final SecretKey signingKey;
    private final String issuer;

    public JwtValidator(@Value("${security.jwt.secret}") String secret,
                        @Value("${security.jwt.issuer:hospitality-auth-service}") String issuer) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("security.jwt.secret must be at least 32 bytes for HS256");
        }
        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.issuer = issuer;
    }

    /** Throws JwtException (or a subclass) when the token is not usable. */
    public Claims validate(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(issuer)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}
