package com.ethica.marketplace.config;

import com.ethica.marketplace.entity.User;
import com.ethica.marketplace.entity.enums.Role;
import com.ethica.marketplace.entity.enums.UserStatus;
import com.ethica.marketplace.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Solves "how do I get the first admin into the system" — ADMIN can never be
// self-registered via /api/auth/signup (see AuthServiceImpl), and there's no
// existing admin to create one through StaffController's sibling endpoints.
// app.admin.bootstrap-email / app.admin.bootstrap-password come from
// application-dev.yml (hardcoded there: admin@local.test / Admin123!) or
// application-prod.yml (from the ADMIN_BOOTSTRAP_EMAIL/PASSWORD env vars).
// On startup, if no user with that email exists yet, it's created as an
// ACTIVE ADMIN. Leave either value blank/unset to skip this entirely.
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapRunner implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.bootstrap-email:}")
    private String bootstrapEmail;

    @Value("${app.admin.bootstrap-password:}")
    private String bootstrapPassword;

    @Override
    public void run(String... args) {
        if (bootstrapEmail == null || bootstrapEmail.isBlank()
                || bootstrapPassword == null || bootstrapPassword.isBlank()) {
            return;
        }
        if (userRepository.existsByEmail(bootstrapEmail)) {
            return;
        }

        User admin = User.builder()
                .email(bootstrapEmail)
                .passwordHash(passwordEncoder.encode(bootstrapPassword))
                .firstName("Admin")
                .lastName("Account")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .emailVerified(true)
                .build();
        userRepository.save(admin);

        log.info("Bootstrap admin account created: {}", bootstrapEmail);
    }
}
