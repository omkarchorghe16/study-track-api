package com.studytrack.api.catalog;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.assertj.core.api.Assertions.assertThat;
import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.llm.FakeLlmClientFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogDraftIntegrationTest {
    private static final String ANSWER = """
            {"questions":[
              {"type":"MULTIPLE_CHOICE","difficulty":"EASY","question":"Which is a map?","shortAnswer":"HashMap.",
               "explanation":"It stores keys.","codeExample":"new HashMap<>();","options":["ArrayList","HashMap"],"correctOption":1},
              {"type":"MULTIPLE_CHOICE","difficulty":"HARD","question":"What does the following Java program print?","shortAnswer":"x","explanation":"",
               "codeExample":"","options":[],"correctOption":-1}
            ]}""";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private FakeLlmClientFactory fakeLlm;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.catalog_tracks");
        jdbcTemplate.update("DELETE FROM study_track.llm_settings");
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        fakeLlm.reset();
        fakeLlm.answerWith(request -> ANSWER);
    }

    @Test
    void missingSubtopicsAreAddedOnce() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Collections\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        long topic = id("SELECT id FROM study_track.catalog_topics");
        fakeLlm.answerWith(request -> "{\"subtopics\":[\"Records\",\"records\",\" \"]}");

        mvc.perform(post("/api/v1/admin/catalog/topics/" + topic + "/subtopics/missing"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/v1/admin/catalog/topics/" + topic + "/subtopics/missing"))
                .andExpect(jsonPath("$").isEmpty());

        // It waits, hidden from learners, until it is approved.
        mvc.perform(get("/api/v1/admin/catalog/topics/" + topic + "/content"))
                .andExpect(jsonPath("$[1].pending").value(true))
                .andExpect(jsonPath("$[1].visible").value(false));
        long added = id("SELECT id FROM study_track.catalog_subtopics WHERE name = 'Records'");
        mvc.perform(post("/api/v1/catalog/topics/" + topic + "/enroll")).andExpect(status().is2xxSuccessful());
        assertThat(id("SELECT COUNT(*) FROM study_track.subtopics WHERE name = 'Records'")).isZero();

        mvc.perform(get("/api/v1/admin/catalog/subtopics/pending"))
                .andExpect(jsonPath("$[0].name").value("Records"))
                .andExpect(jsonPath("$[0].topic").value("Core Java"));
        mvc.perform(post("/api/v1/admin/catalog/subtopics/approve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[" + added + "]}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/catalog/subtopics/pending")).andExpect(jsonPath("$").isEmpty());
        assertThat(id("SELECT COUNT(*) FROM study_track.subtopics WHERE name = 'Records'")).isOne();
    }

    @Test
    void generatedQuestionsReachTheAddedTopicOnceApproved() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Collections > HashMap\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        long topicId = id("SELECT id FROM study_track.catalog_topics");
        long leafId = id("SELECT id FROM study_track.catalog_subtopics WHERE name = 'HashMap'");
        mvc.perform(post("/api/v1/catalog/topics/" + topicId + "/enroll")).andExpect(status().is2xxSuccessful());

        mvc.perform(post("/api/v1/admin/catalog/subtopics/" + leafId + "/drafts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].path").value("Collections › HashMap"));
        assertThat(id("SELECT COUNT(*) FROM study_track.questions")).isZero();
        mvc.perform(get("/api/v1/admin/catalog/drafts/pending"))
                .andExpect(jsonPath("$[0].name").value("HashMap"))
                .andExpect(jsonPath("$[0].questions.length()").value(1));
        long draftId = id("SELECT id FROM study_track.catalog_questions");
        mvc.perform(post("/api/v1/admin/catalog/drafts/approve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[" + draftId + "]}")).andExpect(jsonPath("$.approved").value(1));

        mvc.perform(get("/api/v1/admin/catalog/topics/" + topicId + "/coverage"))
                .andExpect(jsonPath("$[0].published").value(1))
                .andExpect(jsonPath("$[0].drafts").value(0));
        String answer = jdbcTemplate.queryForObject("SELECT answer_html FROM study_track.questions", String.class);
        assertTrue(answer.contains("Correct answer: B) HashMap"));
        mvc.perform(get("/api/v1/items/" + id("SELECT id FROM study_track.questions")))
                .andExpect(jsonPath("$.choices[1]").value("HashMap"))
                .andExpect(jsonPath("$.correctOption").value(1));
        mvc.perform(get("/api/v1/admin/catalog/topics/" + topicId + "/drafts")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void theOptionsOfAMultipleChoiceQuestionCanBeCorrected() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Maps\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        mvc.perform(post("/api/v1/admin/catalog/subtopics/" + id("SELECT id FROM study_track.catalog_subtopics") + "/drafts"))
                .andExpect(status().isOk());
        String question = "/api/v1/admin/catalog/questions/" + id("SELECT id FROM study_track.catalog_questions");
        String text = "\"difficulty\":\"EASY\",\"question\":\"Which is a map?\",\"answer\":\"TreeMap.\"";

        mvc.perform(put(question).contentType(MediaType.APPLICATION_JSON)
                .content("{" + text + ",\"options\":[\"TreeMap\",\"A  linked\\nlist\",\"Set\"],\"correctOption\":0}"))
                .andExpect(status().isNoContent());
        // Without options, the ones there stay.
        mvc.perform(put(question).contentType(MediaType.APPLICATION_JSON).content("{" + text + "}"))
                .andExpect(status().isNoContent());

        mvc.perform(get(question))
                .andExpect(jsonPath("$.options.length()").value(3))
                .andExpect(jsonPath("$.options[1]").value("A linked list"))
                .andExpect(jsonPath("$.correctOption").value(0));
        for (String wrong : new String[]{"\"options\":[\"A\",\"B\"],\"correctOption\":2", "\"options\":[\"A\",\"B\"]",
                "\"options\":[\"A\"],\"correctOption\":0", "\"options\":[\"A\",\" A\"],\"correctOption\":0",
                "\"options\":[\"A\",\" \"],\"correctOption\":0", "\"correctOption\":1"}) {
            mvc.perform(put(question).contentType(MediaType.APPLICATION_JSON).content("{" + text + "," + wrong + "}"))
                    .andExpect(status().isBadRequest());
        }
        mvc.perform(get(question)).andExpect(jsonPath("$.options[0]").value("TreeMap"));

        jdbcTemplate.update("UPDATE study_track.catalog_questions SET question_type = 'THEORY', options = NULL, correct_option = NULL");
        mvc.perform(put(question).contentType(MediaType.APPLICATION_JSON)
                .content("{" + text + ",\"options\":[\"A\",\"B\"],\"correctOption\":0}")).andExpect(status().isBadRequest());
    }

    @Test
    void theAiIsToldTheRoleAndTheLanguageOfTheCode() throws Exception {
        String csv = "track,topic,subtopic_path\nFull-Stack Java Developer,Data Structures,Trees\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());

        mvc.perform(post("/api/v1/admin/catalog/subtopics/" + id("SELECT id FROM study_track.catalog_subtopics") + "/drafts"))
                .andExpect(status().isOk());

        assertThat(fakeLlm.getRequests()).singleElement().satisfies(request -> {
            assertThat(request.userPrompt())
                    .startsWith("Role: Full-Stack Java Developer\nTopic: Data Structures\nSubtopic: Trees");
            assertThat(request.systemPrompt()).contains("Code is in the role's own programming language");
        });
    }

    @Test
    void generatingSavesNoMoreThanAskedFor() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Collections\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        long leafId = id("SELECT id FROM study_track.catalog_subtopics");

        mvc.perform(post("/api/v1/admin/catalog/subtopics/" + leafId + "/drafts").param("count", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        // Asked again, the same answer adds nothing: the topic has that question already.
        mvc.perform(post("/api/v1/admin/catalog/subtopics/" + leafId + "/drafts").param("count", "5"))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void anAdminAddsASubtopicRenamesAndDeletesACatalogTopic() throws Exception {
        String csv = "track,topic,subtopic_path\nJava,Core Java,Collections\n";
        mvc.perform(multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "c.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8))))
                .andExpect(status().isOk());
        long topicId = id("SELECT id FROM study_track.catalog_topics");
        mvc.perform(post("/api/v1/catalog/topics/" + topicId + "/enroll")).andExpect(status().is2xxSuccessful());
        String url = "/api/v1/admin/catalog/topics/" + topicId;

        mvc.perform(post(url + "/subtopics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Streams\"}"))
                .andExpect(status().isCreated());
        mvc.perform(post(url + "/subtopics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"streams\"}"))
                .andExpect(status().isConflict());
        assertThat(id("SELECT COUNT(*) FROM study_track.subtopics WHERE name = 'Streams'")).isOne();

        mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Java basics\"}"))
                .andExpect(status().isNoContent());
        assertThat(id("SELECT COUNT(*) FROM study_track.topics WHERE name = 'Java basics'")).isOne();

        mvc.perform(delete(url)).andExpect(status().isNoContent());
        assertThat(id("SELECT COUNT(*) FROM study_track.catalog_subtopics")).isZero();
        assertThat(id("SELECT COUNT(*) FROM study_track.topics WHERE name = 'Java basics'")).isOne();
    }

    private long id(String sql) {
        return jdbcTemplate.queryForObject(sql, Long.class);
    }
}
