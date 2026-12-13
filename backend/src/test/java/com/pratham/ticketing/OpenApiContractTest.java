package com.pratham.ticketing;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.pratham.ticketing.support.IntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * api/openapi.json is the contract the frontend's TypeScript types are generated from. This test fails when
 * the code and the committed contract disagree, so an API change can't reach the frontend unnoticed.
 * After an intended change, regenerate it with: mvn test -Dtest=OpenApiContractTest -Dopenapi.update=true
 */
@DisplayName("The committed OpenAPI contract matches the API")
class OpenApiContractTest extends IntegrationTest {

    static final Path CONTRACT = Path.of("..", "api", "openapi.json");

    @Test
    void the_committed_contract_describes_the_running_api() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();
        JsonNode actual = json.readTree(body);
        String pretty = json.copy().enable(SerializationFeature.INDENT_OUTPUT)
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
                .writeValueAsString(json.convertValue(actual, Object.class)) + "\n";

        if (Boolean.getBoolean("openapi.update")) {
            Files.writeString(CONTRACT, pretty);
        }

        assertThat(CONTRACT).as("api/openapi.json is missing; run with -Dopenapi.update=true").exists();
        assertThat(Files.readString(CONTRACT))
                .as("The API no longer matches api/openapi.json. If the change is intended, run "
                        + "'mvn test -Dtest=OpenApiContractTest -Dopenapi.update=true' and then 'npm run gen:api' in frontend/")
                .isEqualTo(pretty);
    }
}
