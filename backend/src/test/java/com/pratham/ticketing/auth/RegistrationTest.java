package com.pratham.ticketing.auth;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyOrNullString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a visitor registers an account")
class RegistrationTest extends IntegrationTest {

    @Test
    void a_new_visitor_gets_a_user_account_and_a_token() throws Exception {
        register("Asha Rao", "asha@example.com", "s3cret-pass")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.name").value("Asha Rao"))
                .andExpect(jsonPath("$.user.email").value("asha@example.com"))
                .andExpect(jsonPath("$.user.role").value("USER"));
    }

    @Test
    void the_password_is_never_stored_in_plain_text() throws Exception {
        register("Asha Rao", "asha@example.com", "s3cret-pass");

        String stored = jdbc.queryForObject("SELECT password_hash FROM users", String.class);
        assertThat(stored).isNotEqualTo("s3cret-pass").startsWith("$2");
    }

    @Test
    void an_email_that_is_already_registered_is_rejected_regardless_of_letter_case() throws Exception {
        register("Asha Rao", "asha@example.com", "s3cret-pass");

        register("Someone Else", "ASHA@Example.com", "another-pass")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists"));
    }

    @Test
    void invalid_details_are_rejected_with_a_reason_for_each_field() throws Exception {
        register("", "not-an-email", "short")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    private ResultActions register(String name, String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("name", name, "email", email, "password", password))));
    }
}
