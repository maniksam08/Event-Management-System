package com.pratham.ticketing.auth;

import com.pratham.ticketing.config.AdminProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Locale;

/**
 * Creates the admin account from configuration on startup.
 * Registration only ever creates USER accounts, so this is the single way an admin comes to exist.
 */
@Component
public class AdminAccountInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminAccountInitializer.class);

    private final AdminProperties admin;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public AdminAccountInitializer(AdminProperties admin, UserRepository users, PasswordEncoder passwordEncoder) {
        this.admin = admin;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!StringUtils.hasText(admin.email()) || !StringUtils.hasText(admin.password())) {
            log.warn("No admin account configured (ADMIN_EMAIL / ADMIN_PASSWORD); admin features will be unavailable");
            return;
        }
        String email = admin.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            return;
        }
        users.save(new User("Administrator", email, passwordEncoder.encode(admin.password()), Role.ADMIN));
        log.info("Created admin account {}", email);
    }
}
