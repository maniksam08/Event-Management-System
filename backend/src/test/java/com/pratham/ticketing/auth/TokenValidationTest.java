package com.pratham.ticketing.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Only a token this server signed, unexpired and unaltered, opens the API. */
@DisplayName("Feature: only valid tokens are accepted")
class TokenValidationTest extends IntegrationTest {

    @Autowired
    JwtEncoder serverEncoder;

    String validToken;
    String userId;

    @BeforeEach
    void aSignedInUser() throws Exception {
        validToken = userToken("asha@example.com");
        userId = jdbc.queryForObject("SELECT id FROM users WHERE email = 'asha@example.com'", String.class);
    }

    @Test
    void a_valid_token_is_accepted() throws Exception {
        callWith(validToken).andExpect(status().isOk());
        // Control for the tests below: built exactly like them, only valid, so they fail for the reason they name.
        Instant now = Instant.now();
        callWith(sign(serverEncoder, now, now.plus(1, ChronoUnit.HOURS))).andExpect(status().isOk());
    }

    @Test
    void an_expired_token_is_refused() throws Exception {
        // Expired an hour ago: well past the decoder's small allowance for clock differences between servers.
        Instant issued = Instant.now().minus(3, ChronoUnit.HOURS);
        callWith(sign(serverEncoder, issued, issued.plus(2, ChronoUnit.HOURS))).andExpect(status().isUnauthorized());
    }

    @Test
    void a_token_whose_contents_were_changed_is_refused() throws Exception {
        String[] parts = validToken.split("\\.");
        String promotedToAdmin = java.util.Base64.getUrlEncoder().withoutPadding().encodeToString(
                ("{\"sub\":\"" + userId + "\",\"role\":\"ADMIN\",\"exp\":" + Instant.now().plusSeconds(3600).getEpochSecond() + "}")
                        .getBytes(StandardCharsets.UTF_8));

        callWith(parts[0] + "." + promotedToAdmin + "." + parts[2]).andExpect(status().isUnauthorized());
    }

    @Test
    void a_token_signed_with_another_key_is_refused() throws Exception {
        JwtEncoder forger = new NimbusJwtEncoder(new ImmutableSecret<>(new SecretKeySpec(
                "some-other-secret-that-is-also-32-bytes-long".getBytes(StandardCharsets.UTF_8), "HmacSHA256")));
        Instant now = Instant.now();

        callWith(sign(forger, now, now.plus(1, ChronoUnit.HOURS))).andExpect(status().isUnauthorized());
    }

    @Test
    void something_that_is_not_a_token_is_refused() throws Exception {
        callWith("not-a-jwt").andExpect(status().isUnauthorized());
    }

    private String sign(JwtEncoder encoder, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId).issuedAt(issuedAt).expiresAt(expiresAt).claim("role", "USER").build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private org.springframework.test.web.servlet.ResultActions callWith(String token) throws Exception {
        return mvc.perform(get("/api/bookings/me").header("Authorization", bearer(token)));
    }
}
