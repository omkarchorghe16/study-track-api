package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:previewed;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PreviewedDocumentIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void knowsAFileAndItsQuestionsTheNextTime() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "java.docx", "application/octet-stream", new byte[]{1, 2});
        String checked = mvc.perform(multipart("/api/v1/admin/catalog/documents/preview/check").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previewedAs").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String hash = objectMapper.readTree(checked).get("hash").asString();

        record("java.docx", hash, "[\"What is a HashMap?\",\"What is a HashMap?\"]")
                .andExpect(jsonPath("$.duplicates[0].index").value(1))
                .andExpect(jsonPath("$.duplicates[0].source").value("earlier in this file"));
        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview/check").file(file))
                .andExpect(jsonPath("$.previewedAs").value("java.docx"));
        record("other.docx", "0".repeat(64), "[\"Explain what a HashMap is?\",\"What is a TreeSet?\"]")
                .andExpect(jsonPath("$.duplicates.length()").value(1))
                .andExpect(jsonPath("$.duplicates[0].source").value("java.docx"));
    }

    private org.springframework.test.web.servlet.ResultActions record(String name, String hash, String questions)
            throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/documents/previewed").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"" + name + "\",\"hash\":\"" + hash + "\",\"questions\":" + questions + "}"))
                .andExpect(status().isOk());
    }
}
