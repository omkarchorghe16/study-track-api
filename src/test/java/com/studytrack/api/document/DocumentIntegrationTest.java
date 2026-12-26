package com.studytrack.api.document;

import com.studytrack.api.support.TestDocuments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Its own database: replacing a bean starts a second application context.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:documents;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DocumentIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private OldWordConverter oldWordConverter;

    @Test
    void keepsAFileCompressedReturnsItUnchangedOnceAndDeletesIt() throws Exception {
        byte[] text = "A line about nothing in particular.\n".repeat(200).getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "my notes.txt", "text/plain", text);

        String body = mvc.perform(multipart("/api/v1/documents").file(file))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        var saved = objectMapper.readTree(body);
        assertTrue(saved.get("storedBytes").asLong() < saved.get("sizeBytes").asLong() / 2, body);
        String url = "/api/v1/documents/" + saved.get("id").asLong();

        mvc.perform(multipart("/api/v1/documents").file(file)).andExpect(status().isConflict());
        mvc.perform(get(url + "/file")).andExpect(content().bytes(text))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
        mvc.perform(delete(url)).andExpect(status().isNoContent());
        mvc.perform(get(url)).andExpect(status().isNotFound());
    }

    @Test
    void givesBackAWordFileExactlyAsUploaded() throws Exception {
        byte[] word = TestDocuments.docxWithImage("Heading", "Bold words", TestDocuments.pngBytes(4, 4));
        String body = mvc.perform(multipart("/api/v1/documents")
                        .file(new MockMultipartFile("file", "word.docx", "application/octet-stream", word)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String url = "/api/v1/documents/" + objectMapper.readTree(body).get("id").asLong();

        mvc.perform(get(url)).andExpect(jsonPath("$.fileType").value("DOCX"));
        mvc.perform(get(url + "/file")).andExpect(content().bytes(word));
    }

    @Test
    void keepsAnOldWordFileAsDocxAndKnowsItAgain() throws Exception {
        byte[] doc = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, 1, 2, 3};
        byte[] converted = TestDocuments.docxWithImage("Old heading", "Old words", TestDocuments.pngBytes(4, 4));
        when(oldWordConverter.toDocx(doc)).thenReturn(converted);
        MockMultipartFile file = new MockMultipartFile("file", "old.doc", "application/msword", doc);

        String body = mvc.perform(multipart("/api/v1/documents").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fileName").value("old.docx"))
                .andExpect(jsonPath("$.fileType").value("DOCX"))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/v1/documents/" + objectMapper.readTree(body).get("id").asLong() + "/file"))
                .andExpect(content().bytes(converted));
        mvc.perform(multipart("/api/v1/documents").file(file)).andExpect(status().isConflict());
    }

    @Test
    void rearrangeMarksEveryDocumentAsFiled() throws Exception {
        mvc.perform(multipart("/api/v1/documents")
                        .file(new MockMultipartFile("file", "trip.txt", "text/plain", "Places to visit.".getBytes())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.arranged").value(false));

        mvc.perform(post("/api/v1/documents/rearrange"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.fileName == 'trip.txt')].arranged").value(true));
    }

    @Test
    void refusesAnotherKindOfFile() throws Exception {
        mvc.perform(multipart("/api/v1/documents")
                        .file(new MockMultipartFile("file", "a.exe", "application/octet-stream", new byte[]{1, 2})))
                .andExpect(status().isUnsupportedMediaType());
    }
}
