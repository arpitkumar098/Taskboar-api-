package com.taskboard.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

/**
 * JWT token generation and validation utility.
 * Equivalent of the token methods in Node.js auth.service.js
 *
 * Access token payload: { userId, email, name, tokenVersion }
 */
@Component
@Slf4j
public class JwtTokenProvider {

    private final SecretKey accessTokenKey;
    private final long accessTokenExpiryMs;

    public JwtTokenProvider(
            @Value("${app.jwt.access-token-secret}") String accessSecret,
            @Value("${app.jwt.access-token-expiry-ms}") long accessExpiryMs) {
        // Pad/hash the secret to ensure it's at least 256 bits for HS256
        this.accessTokenKey = Keys.hmacShaKeyFor(
                padSecret(accessSecret).getBytes(StandardCharsets.UTF_8));
        this.accessTokenExpiryMs = accessExpiryMs;
    }

    /**
     * Generate a JWT access token containing user info + tokenVersion.
     */
    public String generateAccessToken(String userId, String email, String name, int tokenVersion) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + accessTokenExpiryMs);

        return Jwts.builder()
                .subject(userId)
                .claims(Map.of(
                        "userId", userId,
                        "email", email,
                        "name", name,
                        "tokenVersion", tokenVersion
                ))
                .issuedAt(now)
                .expiration(expiry)
                .signWith(accessTokenKey)
                .compact();
    }

    /**
     * Parse and validate a JWT token. Returns claims if valid.
     * Throws JwtException subclasses if invalid or expired.
     */
    public Claims parseToken(String token) {
        return Jwts.parser()
                .verifyWith(accessTokenKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extract userId from token (without full validation — use parseToken for that).
     */
    public String getUserIdFromToken(String token) {
        return parseToken(token).getSubject();
    }

    /**
     * Check if a token is valid (not expired, correctly signed).
     */
    public boolean validateToken(String token) {
        try {
            parseToken(token);
            return true;
        } catch (ExpiredJwtException ex) {
            log.warn("JWT token expired");
        } catch (MalformedJwtException ex) {
            log.warn("Invalid JWT token");
        } catch (UnsupportedJwtException ex) {
            log.warn("Unsupported JWT token");
        } catch (IllegalArgumentException ex) {
            log.warn("JWT claims string is empty");
        }
        return false;
    }

    /**
     * Ensure the secret is at least 32 bytes (256 bits) for HMAC-SHA256.
     */
    private String padSecret(String secret) {
        if (secret.length() >= 32) return secret;
        return String.format("%-32s", secret).replace(' ', '0');
    }
}
