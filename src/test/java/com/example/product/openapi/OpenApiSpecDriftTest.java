package com.example.product.openapi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLMapper;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Keeps the committed {@code docs/openapi.yaml} identical to what the code produces, so API consumers and
 * reviewers always see the real contract and every API change shows up in the pull request diff.
 *
 * <p>After an intended API change, refresh the file with:
 * {@code mvn test -Dtest=OpenApiSpecDriftTest -Dopenapi.update=true}
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiSpecDriftTest {

    static final Path COMMITTED = Path.of("docs/openapi.yaml");

    @Autowired
    private MockMvc mvc;

    @Test
    void theCommittedSpecificationMatchesTheCode() throws Exception {
        String served = mvc.perform(get("/v3/api-docs.yaml")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

        if (Boolean.getBoolean("openapi.update")) {
            Files.writeString(COMMITTED, served, StandardCharsets.UTF_8);
        }

        assertThat(COMMITTED).as("docs/openapi.yaml; create it with -Dopenapi.update=true").exists();
        YAMLMapper yaml = new YAMLMapper();
        JsonNode expected = yaml.readTree(Files.readString(COMMITTED, StandardCharsets.UTF_8));
        JsonNode actual = yaml.readTree(served);
        assertThat(actual)
                .as("The API changed but docs/openapi.yaml did not; review the change, then run "
                        + "mvn test -Dtest=OpenApiSpecDriftTest -Dopenapi.update=true")
                .isEqualTo(expected);
    }
}
