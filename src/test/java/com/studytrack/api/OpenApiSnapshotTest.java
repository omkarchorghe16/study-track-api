package com.studytrack.api;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.SerializationFeature;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Keeps docs/openapi.json, the committed copy of the generated OpenAPI document, equal to what the code produces.
 * After changing an endpoint run: mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true
 * then python3 scripts/openapi-to-md.py to refresh docs/api-reference.md, and commit both.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiSnapshotTest {
    private static final Path SNAPSHOT = Path.of("docs", "openapi.json");

    @Autowired MockMvc mvc;

    @Test
    void committedOpenApiDocumentMatchesTheCode() throws Exception {
        String body = mvc.perform(get("/v3/api-docs")).andExpect(status().isOk()).andReturn()
                .getResponse().getContentAsString(StandardCharsets.UTF_8);
        ObjectMapper mapper = JsonMapper.builder().enable(SerializationFeature.INDENT_OUTPUT)
                .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS).build();
        JsonNode document = mapper.readTree(body);
        // The server URL depends on how the document was requested, not on the code.
        ((ObjectNode) document).remove("servers");
        Object sorted = mapper.treeToValue(document, Object.class);
        String current = mapper.writeValueAsString(sorted) + "\n";

        if (Boolean.getBoolean("openapi.update")) {
            Files.createDirectories(SNAPSHOT.getParent());
            Files.writeString(SNAPSHOT, current, StandardCharsets.UTF_8);
            return;
        }
        assertThat(SNAPSHOT).as("run: mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true").exists();
        assertThat(Files.readString(SNAPSHOT, StandardCharsets.UTF_8))
                .as("docs/openapi.json is out of date; run: mvn test -Dtest=OpenApiSnapshotTest -Dopenapi.update=true")
                .isEqualTo(current);
    }
}
