package com.pratham.ticketing.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pratham.ticketing.auth.AdminAccountInitializer;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * Base class for tests that exercise the full stack (HTTP -> service -> real PostgreSQL).
 * Every test starts from empty tables so tests never depend on each other's data.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestDatabase.class)
public abstract class IntegrationTest {

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected ObjectMapper json;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    private AdminAccountInitializer adminAccount;

    @BeforeEach
    void cleanDatabase() {
        List<String> tables = jdbc.queryForList("""
                SELECT tablename FROM pg_tables
                WHERE schemaname = 'public' AND tablename <> 'flyway_schema_history'
                """, String.class);
        if (!tables.isEmpty()) {
            jdbc.execute("TRUNCATE " + String.join(", ", tables) + " RESTART IDENTITY CASCADE");
        }
    }

    protected ResultActions send(MockHttpServletRequestBuilder request, Object body) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body)));
    }

    protected ResultActions register(String name, String email, String password) throws Exception {
        return send(post("/api/auth/register"), Map.of("name", name, "email", email, "password", password));
    }

    protected ResultActions login(String email, String password) throws Exception {
        return send(post("/api/auth/login"), Map.of("email", email, "password", password));
    }

    /** Registers a regular user and returns their bearer token. */
    protected String userToken(String email) throws Exception {
        return tokenFrom(register("Test User", email, "s3cret-pass"));
    }

    /** Creates the configured admin account (if missing) and returns its bearer token. */
    protected String adminToken() throws Exception {
        adminAccount.run(null);
        return tokenFrom(login("admin@ticketing.test", "admin-pass-123"));
    }

    protected static String bearer(String token) {
        return "Bearer " + token;
    }

    private String tokenFrom(ResultActions response) throws Exception {
        return json.readTree(response.andReturn().getResponse().getContentAsString()).get("token").asText();
    }

    /** Creates an event as the given admin and returns its id. */
    protected long createEvent(String adminToken, Map<String, Object> body) throws Exception {
        String created = send(post("/api/events").header("Authorization", bearer(adminToken)), body)
                .andReturn().getResponse().getContentAsString();
        return json.readTree(created).get("id").asLong();
    }
}
