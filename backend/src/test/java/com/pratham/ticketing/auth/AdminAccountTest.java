package com.pratham.ticketing.auth;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: the admin account")
class AdminAccountTest extends IntegrationTest {

    @Autowired
    AdminAccountInitializer initializer;

    @Test
    void the_configured_admin_account_is_created_at_startup_and_can_log_in() throws Exception {
        initializer.run(null);

        login("admin@ticketing.test", "admin-pass-123")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"));
    }

    @Test
    void restarting_the_application_does_not_create_a_second_admin() throws Exception {
        initializer.run(null);
        initializer.run(null);

        Integer admins = jdbc.queryForObject("SELECT count(*) FROM users WHERE role = 'ADMIN'", Integer.class);
        assertThat(admins).isEqualTo(1);
    }

    @Test
    void nobody_can_make_themselves_admin_through_registration() throws Exception {
        send(post("/api/auth/register"), Map.of(
                "name", "Sneaky", "email", "sneaky@example.com", "password", "s3cret-pass", "role", "ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.role").value("USER"));
    }
}
