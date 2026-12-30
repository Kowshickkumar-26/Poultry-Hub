package com.poultry.auth.controller;

import com.poultry.auth.client.OperationsServiceClient;
import com.poultry.auth.dto.AuthResponse;
import com.poultry.auth.dto.LoginRequest;
import com.poultry.auth.dto.RegisterRequest;
import com.poultry.auth.dto.internal.FarmSummaryDto;
import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import com.poultry.auth.repository.UserRepository;
import com.poultry.auth.security.JwtService;
import com.poultry.auth.security.UserPrincipal;
import com.poultry.auth.service.FarmerService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthenticationManager authenticationManager;
    private final OperationsServiceClient operationsServiceClient;
    private final FarmerService farmerService;
    private final TransactionTemplate transactionTemplate;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DataIntegrityViolationException("An account with this email (" + normalizedEmail + ") already exists.");
        }

        Role role = request.getRole() != null ? request.getRole() : Role.FARMER;
        if (role == Role.CEO) {
            throw new AccessDeniedException("CEO accounts cannot be created via public registration.");
        }

        String cleanedName = request.getName() != null ? request.getName().trim() : "";
        String cleanedPhone = request.getPhone() != null && !request.getPhone().isBlank() ? request.getPhone().trim() : null;

        // CPU-bound BCrypt hashing runs outside any DB transaction/connection
        String passwordHash = passwordEncoder.encode(request.getPassword());

        // Inter-service HTTP call runs outside any DB transaction so we never hold a MySQL connection over HTTP
        FarmSummaryDto createdFarm = null;
        if (role == Role.FARMER) {
            createdFarm = operationsServiceClient.createDefaultFarm(cleanedName + "'s Farm");
        }

        final FarmSummaryDto farmRef = createdFarm;
        User savedUser;
        try {
            savedUser = transactionTemplate.execute(status -> {
                User user = User.builder()
                        .name(cleanedName)
                        .email(normalizedEmail)
                        .passwordHash(passwordHash)
                        .role(role)
                        .phone(cleanedPhone)
                        .isActive(true)
                        .build();

                User persisted = userRepository.save(user);
                if (farmRef != null) {
                    farmerService.createFarmerForNewUser(persisted, farmRef.getId());
                }
                return persisted;
            });
        } catch (Exception ex) {
            if (farmRef != null) {
                operationsServiceClient.deleteFarmCompensation(farmRef.getId());
            }
            throw ex;
        }

        UserPrincipal principal = new UserPrincipal(savedUser);
        String token = jwtService.generateToken(principal);

        return ResponseEntity.status(HttpStatus.CREATED).body(buildAuthResponse(token, savedUser));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        String normalizedEmail = request.getEmail() != null ? request.getEmail().trim().toLowerCase() : "";

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.getPassword())
        );

        // Reuse the UserPrincipal loaded during authentication instead of re-querying MySQL
        UserPrincipal principal = (UserPrincipal) authentication.getPrincipal();
        User user = principal.getUser();
        String token = jwtService.generateToken(principal);

        return ResponseEntity.ok(buildAuthResponse(token, user));
    }

    private AuthResponse buildAuthResponse(String token, User user) {
        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .role(user.getRole())
                .build();
    }
}
