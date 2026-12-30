package com.poultry.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtParser;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.function.Function;

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms}")
    private long expirationMs;

    private SecretKey cachedKey;
    private JwtParser cachedParser;

    @PostConstruct
    void init() {
        String normalizedSecret = secret != null ? secret.trim() : "";
        this.cachedKey = Keys.hmacShaKeyFor(normalizedSecret.getBytes(StandardCharsets.UTF_8));
        this.cachedParser = Jwts.parser()
                .verifyWith(this.cachedKey)
                .build();
    }

    private SecretKey signingKey() {
        if (cachedKey == null) {
            init();
        }
        return cachedKey;
    }

    private JwtParser jwtParser() {
        if (cachedParser == null) {
            init();
        }
        return cachedParser;
    }

    public String generateToken(UserPrincipal principal) {
        Date now = new Date();
        Date expiry = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(principal.getUsername())
                .claim("role", principal.getUser().getRole().name())
                .claim("userId", principal.getId())
                .claim("name", principal.getUser().getName())
                .claim("phone", principal.getUser().getPhone() != null ? principal.getUser().getPhone() : "")
                .issuedAt(now)
                .expiration(expiry)
                .signWith(signingKey())
                .compact();
    }

    public Claims parseClaims(String token) {
        return jwtParser()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractEmail(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    public boolean isTokenValid(String token, UserPrincipal principal) {
        Claims claims = extractAllClaims(token);
        String email = claims.getSubject();
        Date expiration = claims.getExpiration();
        return email != null && email.equals(principal.getUsername())
                && expiration != null && !expiration.before(new Date());
    }

    private <T> T extractClaim(String token, Function<Claims, T> resolver) {
        return resolver.apply(extractAllClaims(token));
    }

    private Claims extractAllClaims(String token) {
        return parseClaims(token);
    }
}
