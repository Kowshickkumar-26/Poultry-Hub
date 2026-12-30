package com.poultry.operations.security;

import com.poultry.operations.entity.Role;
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

@Service
public class JwtService {

    @Value("${jwt.secret}")
    private String secret;

    private JwtParser cachedParser;

    @PostConstruct
    void init() {
        String normalizedSecret = secret != null ? secret.trim() : "";
        SecretKey key = Keys.hmacShaKeyFor(normalizedSecret.getBytes(StandardCharsets.UTF_8));
        this.cachedParser = Jwts.parser()
                .verifyWith(key)
                .build();
    }

    private JwtParser jwtParser() {
        if (cachedParser == null) {
            init();
        }
        return cachedParser;
    }

    public UserPrincipal parsePrincipal(String token) {
        Claims claims = jwtParser()
                .parseSignedClaims(token)
                .getPayload();

        if (claims.getExpiration() == null || claims.getExpiration().before(new Date())) {
            throw new IllegalArgumentException("JWT token expired");
        }

        Number userIdNum = claims.get("userId", Number.class);
        String roleStr = claims.get("role", String.class);
        String email = claims.getSubject();
        String name = claims.get("name", String.class);
        String phone = claims.get("phone", String.class);

        if (userIdNum == null || roleStr == null || email == null) {
            throw new IllegalArgumentException("Missing required JWT claims");
        }

        return new UserPrincipal(
                userIdNum.longValue(),
                email,
                name,
                phone,
                Role.valueOf(roleStr)
        );
    }
}
