package com.pratham.ticketing.auth;

import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Map;

import static org.hamcrest.Matchers.emptyOrNullString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@DisplayName("Feature: a registered user logs in")
class LoginTest extends IntegrationTest {

    @BeforeEach
    void anExistingAccount() throws Exception {
        mvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(
                        Map.of("name", "Asha Rao", "email", "asha@example.com", "password", "s3cret-pass"))));
    }

    @Test
    void correct_credentials_return_a_token() throws Exception {
        login("asha@example.com", "s3cret-pass")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                .andExpect(jsonPath("$.user.email").value("asha@example.com"));
    }

    @Test
    void email_letter_case_does_not_matter() throws Exception {
        login("  Asha@Example.COM ", "s3cret-pass").andExpect(status().isOk());
    }

    @Test
    void a_wrong_password_is_rejected_without_saying_which_part_was_wrong() throws Exception {
        login("asha@example.com", "wrong-pass")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void an_unknown_email_gets_the_same_answer_as_a_wrong_password() throws Exception {
        login("nobody@example.com", "s3cret-pass")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Invalid email or password"));
    }

    @Test
    void missing_credentials_are_a_bad_request() throws Exception {
        login("", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("email", email, "password", password))));
    }
}
