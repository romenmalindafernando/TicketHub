package com.example.ticketreservation.security;

import java.nio.charset.StandardCharsets;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.security.Keys;

import com.example.ticketreservation.model.User;

@Service
public class JwtService {

    private final SecretKey signingKey;
    private final long expirationMs;

    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-ms}") long expirationMs) {

        byte[] keyBytes =
            secret.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length < 48) {
            throw new IllegalArgumentException(
                "JWT secret must contain at least 48 bytes"
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
        this.expirationMs = expirationMs;
    }

    public String generateToken(User user) {

        Date now = new Date();

        Date expiration =
            new Date(now.getTime() + expirationMs);

        return Jwts.builder()
            .subject(user.username)
            .claim("userId", user.id)
            .claim("role", user.role.name())
            .issuedAt(now)
            .expiration(expiration)
            .signWith(signingKey, Jwts.SIG.HS384)
            .compact();
    }

    public Claims extractClaims(String token) {

        return Jwts.parser()
            .verifyWith(signingKey)
            .build()
            .parseSignedClaims(token)
            .getPayload();
    }

    public String extractUsername(String token) {

        return extractClaims(token).getSubject();
    }

    public boolean isTokenValid(String token) {

        try {

            Claims claims = extractClaims(token);

            return claims.getSubject() != null
                && !claims.getSubject().isBlank()
                && claims.getExpiration() != null
                && claims.getExpiration().after(new Date());

        } catch (JwtException | IllegalArgumentException ex) {

            return false;
        }
    }

    public long getExpirationSeconds() {

        return expirationMs / 1000;
    }
}