package com.wildfire.auth;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

@Service
public class JwtService {

    private final String secret;
    private final long expirationMs;
    private SecretKey key;

    public JwtService(
            @Value("${app.security.jwt.secret:}") String secret,
            @Value("${app.security.jwt.expiration-ms:900000}") long expirationMs) {
        this.secret = secret == null ? "" : secret.trim();
        this.expirationMs = expirationMs;
    }

    @PostConstruct
    void init() {
        if (secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET (app.security.jwt.secret) is required. Set a strong random secret (min 32 bytes).");
        }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException(
                    "JWT secret is too short. Use at least 32 bytes for HS256.");
        }
        if (expirationMs <= 0) {
            throw new IllegalStateException("JWT expiration must be positive.");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String generateToken(AuthenticatedUserDetails user) {
        Instant now = Instant.now();
        Instant expiry = now.plusMillis(expirationMs);
        String jti = UUID.randomUUID().toString();
        return Jwts.builder()
                .id(jti)
                .subject(user.getEmail())
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .signWith(key)
                .compact();
    }

    public Claims parseAndValidate(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isTokenValid(String token) {
        try {
            parseAndValidate(token);
            return true;
        } catch (RuntimeException ex) {
            return false;
        }
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public String extractJti(String token) {
        return parseAndValidate(token).getId();
    }

    public Instant extractExpiration(String token) {
        Date exp = parseAndValidate(token).getExpiration();
        return exp == null ? Instant.EPOCH : exp.toInstant();
    }
}

