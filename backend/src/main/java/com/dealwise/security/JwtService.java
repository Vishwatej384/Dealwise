package com.dealwise.security;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.crypto.SecretKey;

@Service
public class JwtService {
    private final SecretKey key;

    public JwtService(@Value("${dealwise.jwt.secret}") String secret,
                      @Value("${dealwise.jwt.require-secret:false}") boolean requireSecret) {
        if (requireSecret && secret.isBlank()) {
            throw new IllegalStateException("DEALWISE_JWT_SECRET must be set for production.");
        }
        key = secret.isBlank()
                ? Keys.secretKeyFor(io.jsonwebtoken.SignatureAlgorithm.HS256)
                : Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issue(int userId) {
        Instant now = Instant.now();
        return Jwts.builder()
                .setSubject(Integer.toString(userId))
                .setIssuedAt(Date.from(now))
                .setExpiration(Date.from(now.plus(2, ChronoUnit.HOURS)))
                .signWith(key)
                .compact();
    }

    public int userId(String authorization) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                return Integer.parseInt(Jwts.parserBuilder().setSigningKey(key).build()
                        .parseClaimsJws(authorization.substring(7)).getBody().getSubject());
            } catch (JwtException | IllegalArgumentException ignored) {
                // Invalid, expired and malformed credentials receive the same response.
            }
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sign in again to continue.");
    }
}
