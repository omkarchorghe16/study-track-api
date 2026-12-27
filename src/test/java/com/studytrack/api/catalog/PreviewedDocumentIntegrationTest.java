package com.studytrack.api.catalog;

import com.studytrack.api.support.TestDocuments;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void knowsAFileAndItsQuestionsTheNextTime() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "java.docx", "application/octet-stream", new byte[]{1, 2});
        String checked = mvc.perform(multipart("/api/v1/admin/catalog/documents/preview/check").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.previewedAs").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        String hash = objectMapper.readTree(checked).get("hash").asString();

        mvc.perform(post("/api/v1/admin/catalog/documents/previewed?keep=false").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"java.docx\",\"hash\":\"" + hash + "\",\"questions\":[\"A?\",\"A?\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.duplicates.length()").value(1));
        assertEquals(0, id("SELECT COUNT(*) FROM study_track.previewed_documents"));

        record("java.docx", hash, "[\"What is a HashMap?\",\"What is a HashMap?\"]")
                .andExpect(jsonPath("$.duplicates[0].index").value(1))
                .andExpect(jsonPath("$.duplicates[0].source").value("earlier in this file"));
        mvc.perform(multipart("/api/v1/admin/catalog/documents/preview/check").file(file))
                .andExpect(jsonPath("$.previewedAs").value("java.docx"));
        record("other.docx", "0".repeat(64), "[\"Explain what a HashMap is?\",\"What is a TreeSet?\"]")
                .andExpect(jsonPath("$.duplicates.length()").value(1))
                .andExpect(jsonPath("$.duplicates[0].source").value("java.docx"));
    }

    @Test
    void savesQuestionsToAwaitApprovalWithTheirPictureAndLeavesOutRepeats() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Collections\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        String picture = "data:image/png;base64," + Base64.getEncoder().encodeToString(TestDocuments.pngBytes(4, 4));
        Map<String, Object> first = Map.of("role", "Java", "topic", "Core Java", "subtopic", "Maps",
                "questionHtml", "<p>What is a LinkedHashMap?</p>", "originalQuestionHtml", "<p>linkedhashmap order</p>",
                "answerHtml", "<table><tbody><tr><td>ordered</td></tr></tbody></table><p><img src=\"" + picture + "\"></p>");
        String body = objectMapper.writeValueAsString(Map.of("questions", List.of(first, first)));

        mvc.perform(post("/api/v1/admin/catalog/documents/questions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.saved").value(1))
                .andExpect(jsonPath("$.duplicates").value(1));
        mvc.perform(get("/api/v1/admin/catalog/drafts/pending"))
                .andExpect(jsonPath("$[0].name").value("Maps"))
                .andExpect(jsonPath("$[0].questions[0].answerHtml", containsString("<table>")))
                .andExpect(jsonPath("$[0].questions[0].answerHtml", containsString("/api/v1/media/")));
        mvc.perform(post("/api/v1/admin/catalog/documents/questions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(jsonPath("$.saved").value(0));
        // The same document worded another way by the AI is still a repeat, by its own wording.
        Map<String, Object> reworded = new java.util.HashMap<>(first);
        reworded.put("questionHtml", "<p>In which order does a LinkedHashMap iterate over its entries?</p>");
        mvc.perform(post("/api/v1/admin/catalog/documents/questions").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("questions", List.of(reworded)))))
                .andExpect(jsonPath("$.saved").value(0))
                .andExpect(jsonPath("$.duplicates").value(1));
        // Read again, the document's own wording differs from the saved one, but the clearer wording gives it away.
        String again = "{\"fileName\":\"a.docx\",\"hash\":\"" + "1".repeat(64) + "\",\"questions\":[\"linked map??\"],";
        mvc.perform(post("/api/v1/admin/catalog/documents/previewed?keep=false").contentType(MediaType.APPLICATION_JSON)
                        .content(again + "\"clearer\":[\"<p>What is a LinkedHashMap?</p>\"]}"))
                .andExpect(jsonPath("$.duplicates[0].source").value("the catalog"))
                .andExpect(jsonPath("$.duplicates[0].blocked").value(true));
        mvc.perform(post("/api/v1/admin/catalog/documents/previewed?keep=false").contentType(MediaType.APPLICATION_JSON)
                        .content(again + "\"clearer\":[]}"))
                .andExpect(status().isBadRequest());

        // A learner's copy shows the picture but does not own it, so deleting the copy leaves the catalog's.
        mvc.perform(post("/api/v1/admin/catalog/subtopics/approve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + id("SELECT id FROM study_track.catalog_subtopics WHERE name = 'Maps'") + "]}"))
                .andExpect(status().is2xxSuccessful());
        mvc.perform(post("/api/v1/admin/catalog/drafts/approve").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ids\":[" + id("SELECT id FROM study_track.catalog_questions") + "]}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/catalog/topics/" + id("SELECT id FROM study_track.catalog_topics") + "/enroll"))
                .andExpect(status().is2xxSuccessful());
        assertTrue(jdbcTemplate.queryForObject("SELECT answer_html FROM study_track.questions", String.class)
                .contains("/api/v1/media/"));
        assertEquals(0, id("SELECT COUNT(*) FROM study_track.media_files WHERE question_id IS NOT NULL"));
    }

    private long id(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }

    private org.springframework.test.web.servlet.ResultActions record(String name, String hash, String questions)
            throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/documents/previewed").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fileName\":\"" + name + "\",\"hash\":\"" + hash + "\",\"questions\":" + questions + "}"))
                .andExpect(status().isOk());
    }
}
