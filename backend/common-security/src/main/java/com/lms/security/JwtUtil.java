package com.lms.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Utility for issuing and validating HMAC-SHA256 JWT tokens across microservices.
 */
public class JwtUtil {
    private final SecretKey secretKey;
    private final long expirationMs;

    public JwtUtil(String secret, long expirationMs) {
        // Ensure at least 32 bytes for HS256
        String padded = secret.length() >= 32 ? secret : (secret + "0".repeat(32 - secret.length()));
        this.secretKey = Keys.hmacShaKeyFor(padded.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    public String generateToken(Long userId, String email, String fullName, String role, Set<String> permissions) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);
        return Jwts.builder()
                .subject(email)
                .claim("userId", userId)
                .claim("fullName", fullName)
                .claim("role", role)
                .claim("permissions", permissions)
                .issuedAt(now)
                .expiration(expiry)
                .signWith(secretKey)
                .compact();
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    @SuppressWarnings("unchecked")
    public LmsPrincipal toPrincipal(String token) {
        Claims claims = parseClaims(token);
        Number userIdNum = claims.get("userId", Number.class);
        Long userId = userIdNum != null ? userIdNum.longValue() : null;
        String email = claims.getSubject();
        String fullName = claims.get("fullName", String.class);
        String role = claims.get("role", String.class);
        Object permsObj = claims.get("permissions");
        Set<String> perms = new HashSet<>();
        if (permsObj instanceof Collection<?> col) {
            for (Object item : col) {
                if (item != null) perms.add(item.toString());
            }
        }
        return new LmsPrincipal(userId, email, fullName, role, perms, "JWT");
    }
}
