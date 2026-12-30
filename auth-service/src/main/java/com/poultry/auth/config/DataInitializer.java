package com.poultry.auth.config;

import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import com.poultry.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        Thread.ofVirtual().name("ceo-seed").start(() -> {
            try {
                transactionTemplate.executeWithoutResult(status -> ensureCeoUser("ceo@poultry.local", "Poultry CEO"));
            } catch (Exception ex) {
                log.error("Database initialization skipped/failed while checking default CEO user: {}", ex.getMessage());
            }
        });
    }

    private void ensureCeoUser(String email, String name) {
        if (userRepository.existsByEmail(email)) {
            log.info("CEO account already present: {}", email);
            return;
        }
        User ceo = User.builder()
                .name(name)
                .email(email)
                .passwordHash(passwordEncoder.encode("password123"))
                .role(Role.CEO)
                .phone("9998887777")
                .isActive(true)
                .build();
        userRepository.save(ceo);
        log.info("Created default CEO account: {}", email);
    }
}
