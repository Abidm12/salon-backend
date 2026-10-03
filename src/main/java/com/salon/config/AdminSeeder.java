package com.salon.config;

import com.salon.admin.AdminUser;
import com.salon.admin.AdminUserRepository;
import com.salon.admin.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first admin account on startup when the admin_users table is empty.
 * Credentials come from app.admin.* (ADMIN_EMAIL / ADMIN_PASSWORD env vars, or
 * application-local.yaml in dev). Does nothing once an admin exists.
 */
@Component
public class AdminSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminSeeder.class);

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String password;
    private final String fullName;

    public AdminSeeder(AdminUserRepository adminUserRepository,
                       PasswordEncoder passwordEncoder,
                       @Value("${app.admin.email:}") String email,
                       @Value("${app.admin.password:}") String password,
                       @Value("${app.admin.full-name:Salon Admin}") String fullName) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (adminUserRepository.count() > 0) {
            return;
        }
        if (email.isBlank() || password.isBlank()) {
            log.warn("No admin user exists and ADMIN_EMAIL / ADMIN_PASSWORD are not set - nobody can log in.");
            return;
        }

        adminUserRepository.save(AdminUser.builder()
                .email(email.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(password))
                .fullName(fullName)
                .role(Role.ADMIN)
                .build());
        log.info("Seeded initial admin user: {}", email.trim().toLowerCase());
    }
}
