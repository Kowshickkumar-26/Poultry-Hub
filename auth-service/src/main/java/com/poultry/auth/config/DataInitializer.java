package com.poultry.auth.config;

import com.poultry.auth.entity.Role;
import com.poultry.auth.entity.User;
import com.poultry.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        ensureCeoUser("ceo@poultry.local", "Poultry CEO");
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
