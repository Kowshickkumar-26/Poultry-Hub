package com.poultry.auth.security;

import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Date;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Value("${internal.api-key}")
    private String internalApiKey;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String providedInternalKey = request.getHeader("X-Internal-Key");
        if (providedInternalKey != null && internalApiKey != null
                && MessageDigest.isEqual(
                        providedInternalKey.getBytes(StandardCharsets.UTF_8),
                        internalApiKey.getBytes(StandardCharsets.UTF_8))) {
            UsernamePasswordAuthenticationToken internalAuth =
                    new UsernamePasswordAuthenticationToken(
                            "internal-service",
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"))
                    );
            SecurityContextHolder.getContext().setAuthentication(internalAuth);
        }

        String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);
        try {
            Claims claims = jwtService.parseClaims(token);
            String email = claims.getSubject();
            Date expiration = claims.getExpiration();
            if (email != null && expiration != null && !expiration.before(new Date())) {
                UserPrincipal principal;
                String path = request.getRequestURI();
                Number userIdNum = claims.get("userId", Number.class);
                String roleStr = claims.get("role", String.class);

                if (path != null && !path.startsWith("/api/users/me") && userIdNum != null && roleStr != null) {
                    User jwtUser = User.builder()
                            .id(userIdNum.longValue())
                            .email(email)
                            .name(claims.get("name", String.class))
                            .phone(claims.get("phone", String.class))
                            .role(Role.valueOf(roleStr))
                            .isActive(true)
                            .build();
                    principal = new UserPrincipal(jwtUser);
                } else {
                    principal = (UserPrincipal) userDetailsService.loadUserByUsername(email);
                }

                if (principal.isEnabled() && email.equalsIgnoreCase(principal.getUsername())) {
                    UsernamePasswordAuthenticationToken authToken =
                            new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
                    authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authToken);
                }
            }
        } catch (JwtException | IllegalArgumentException | AuthenticationException ex) {
            SecurityContextHolder.clearContext();
        }

        filterChain.doFilter(request, response);
    }
}
