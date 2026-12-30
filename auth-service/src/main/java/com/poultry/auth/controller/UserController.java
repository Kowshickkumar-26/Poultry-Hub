package com.poultry.auth.controller;

import com.poultry.auth.dto.UserProfileResponse;
import com.poultry.auth.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

    @GetMapping("/api/users/me")
    public UserProfileResponse getCurrentUser(@AuthenticationPrincipal UserPrincipal principal) {
        return UserProfileResponse.builder()
                .id(principal.getId())
                .name(principal.getUser().getName())
                .email(principal.getUsername())
                .phone(principal.getUser().getPhone())
                .role(principal.getUser().getRole())
                .isActive(principal.getUser().getIsActive())
                .createdAt(principal.getUser().getCreatedAt())
                .build();
    }
}
