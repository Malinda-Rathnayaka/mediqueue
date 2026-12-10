package com.malinda.mediqueue.config;

import com.malinda.mediqueue.entity.User;
import com.malinda.mediqueue.enums.Role;
import com.malinda.mediqueue.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        String adminEmail = "admin@mediqueue.lk";

        User admin = userRepository.findByEmail(adminEmail)
                .orElseGet(() -> User.builder()
                        .fullName("System Admin")
                        .email(adminEmail)
                        .build());

        admin.setPassword(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);

        log.info("✅ Admin user ready: {} / Admin@123", adminEmail);
    }
}