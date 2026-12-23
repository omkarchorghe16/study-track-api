package com.studytrack.api;

import com.studytrack.api.llm.FakeLlmClientFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Catalog management and sync, AI switches and limit, grading, reports, filters and multiple choice editing. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:content;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ContentAndLearningIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FakeLlmClientFactory llm;

    private long catalogTopicId;
    private long catalogSubtopicId;

    @BeforeEach
    void setUp() {
        llm.reset();
        for (String table : new String[] {"topics", "catalog_tracks", "app_settings", "ai_usage", "tags"}) {
            jdbc.update("DELETE FROM study_track." + table);
        }
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbc.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES ('Java', 1)");
        jdbc.update("INSERT INTO study_track.catalog_topics (track_id, name, sort_order) "
                + "SELECT id, 'Core', 1 FROM study_track.catalog_tracks");
        catalogTopicId = id("SELECT id FROM study_track.catalog_topics");
        jdbc.update("INSERT INTO study_track.catalog_subtopics (catalog_topic_id, name, sort_order) "
                + "VALUES (?, 'Maps', 1)", catalogTopicId);
        catalogSubtopicId = id("SELECT id FROM study_track.catalog_subtopics");
        question("What is a map?", "PUBLISHED");
    }

    private void question(String text, String state) {
        jdbc.update("INSERT INTO study_track.catalog_questions (catalog_subtopic_id, question, answer, difficulty, "
                + "status) VALUES (?, ?, 'Keys to values.', 'EASY', ?)", catalogSubtopicId, text, state);
    }

    private long id(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request.contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private long enroll() throws Exception {
        mvc.perform(post("/api/v1/catalog/topics/" + catalogTopicId + "/enroll")).andExpect(status().isCreated());
        return id("SELECT MAX(id) FROM study_track.questions");
    }

    @Test
    void newCatalogQuestionsReachAnAddedTopicOnce() throws Exception {
        enroll();
        question("What is a set?", "DRAFT");
        mvc.perform(get("/api/v1/admin/catalog/drafts/count")).andExpect(jsonPath("$.drafts").value(1));
        mvc.perform(post("/api/v1/admin/catalog/drafts/approve-all")).andExpect(jsonPath("$.approved").value(1))
                .andExpect(jsonPath("$.addedToMyTopics").value(1));
        question("What is a queue?", "PUBLISHED");

        mvc.perform(post("/api/v1/catalog/topics/" + catalogTopicId + "/sync")).andExpect(jsonPath("$.added").value(1));
        mvc.perform(post("/api/v1/catalog/sync")).andExpect(jsonPath("$.added").value(0));
    }

    @Test
    void hiddenAndDeletedContentIsNotCopied() throws Exception {
        question("What is a set?", "PUBLISHED");
        long first = id("SELECT MIN(id) FROM study_track.catalog_questions");
        send(patch("/api/v1/admin/catalog/questions/" + first), "{\"visible\":false}").andExpect(status().isNoContent());
        send(put("/api/v1/admin/catalog/questions/" + first),
                "{\"difficulty\":\"HARD\",\"question\":\"Fixed?\",\"answer\":\"Yes.\"}").andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/catalog/topics/" + catalogTopicId + "/content"))
                .andExpect(jsonPath("$[0].questions[0].visible").value(false))
                .andExpect(jsonPath("$[0].questions[0].question").value("Fixed?"));
        enroll();
        assertThat(id("SELECT COUNT(*) FROM study_track.questions")).isEqualTo(1);

        send(patch("/api/v1/admin/catalog/subtopics/" + catalogSubtopicId), "{\"visible\":false}")
                .andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/catalog/topics/" + catalogTopicId + "/subtopics"))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/api/v1/admin/catalog/questions/" + first)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/v1/admin/catalog/subtopics/" + catalogSubtopicId)).andExpect(status().isNoContent());
        assertThat(id("SELECT COUNT(*) FROM study_track.catalog_questions")).isZero();
        assertThat(id("SELECT COUNT(*) FROM study_track.questions")).isEqualTo(1);
    }

    @Test
    void gradingObeysTheSwitchesAndTheDailyLimit() throws Exception {
        long item = enroll();
        llm.answerWith(request -> "{\"result\":\"PARTLY\",\"feedback\":\"Mention keys.\"}");
        send(put("/api/v1/admin/ai/daily-limit"), "{\"dailyLimit\":1}").andExpect(status().isNoContent());

        send(post("/api/v1/items/" + item + "/grade"), "{\"answer\":\"a thing\"}")
                .andExpect(jsonPath("$.result").value("PARTLY"));
        send(post("/api/v1/items/" + item + "/grade"), "{\"answer\":\"again\"}").andExpect(status().isTooManyRequests());

        send(put("/api/v1/admin/ai/daily-limit"), "{\"dailyLimit\":50}");
        send(put("/api/v1/admin/ai/features/GRADING"), "{\"enabled\":false}");
        send(post("/api/v1/items/" + item + "/grade"), "{\"answer\":\"x\"}").andExpect(status().isConflict());
        send(put("/api/v1/admin/ai/features/GRADING"), "{\"enabled\":true}");
        long topic = id("SELECT id FROM study_track.topics");
        send(put("/api/v1/admin/ai/topics/" + topic), "{\"enabled\":false}").andExpect(status().isNoContent());
        send(post("/api/v1/items/" + item + "/grade"), "{\"answer\":\"x\"}").andExpect(status().isConflict());
        mvc.perform(get("/api/v1/admin/ai")).andExpect(jsonPath("$.usedToday").value(1))
                .andExpect(jsonPath("$.topics[0].aiEnabled").value(false));
    }

    @Test
    void aReportStaysUntilAnAdminClosesIt() throws Exception {
        long item = enroll();
        send(post("/api/v1/items/" + item + "/reports"), "{\"note\":\"Wrong.\"}").andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/reports")).andExpect(jsonPath("$[0].note").value("Wrong."));
        long report = id("SELECT MAX(id) FROM study_track.question_reports");
        mvc.perform(post("/api/v1/admin/reports/" + report + "/resolve")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/reports")).andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void optionsCanBeEditedAndQuestionsFilteredByKindAndDifficulty() throws Exception {
        long item = enroll();
        long subtopic = id("SELECT subtopic_id FROM study_track.questions");
        String edit = "{\"subtopicId\":" + subtopic + ",\"itemType\":\"QUESTION\",\"title\":\"What is a map?\","
                + "\"answerHtml\":\"<p>Keys.</p>\",\"notesHtml\":\"<p>n</p>\",\"difficulty\":\"EASY\",";
        send(put("/api/v1/items/" + item), edit + "\"choices\":[\"A list\",\"A lookup\"],\"correctOption\":1}")
                .andExpect(jsonPath("$.choices[1]").value("A lookup"))
                .andExpect(jsonPath("$.tags[0]").value("multiple-choice"));

        mvc.perform(get("/api/v1/items/saved?kind=MULTIPLE_CHOICE")).andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/items/saved?kind=THEORY")).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/items/search?q=map&difficulty=HARD")).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/items/search?q=map&kind=MULTIPLE_CHOICE&difficulty=EASY"))
                .andExpect(jsonPath("$.totalItems").value(1));

        // Leaving the options out keeps them; an empty list removes them.
        send(put("/api/v1/items/" + item), edit + "\"tags\":[]}").andExpect(jsonPath("$.choices.length()").value(2));
        send(put("/api/v1/items/" + item), edit + "\"choices\":[\"only\"],\"correctOption\":0}")
                .andExpect(status().isBadRequest());
        send(put("/api/v1/items/" + item), edit + "\"choices\":[],\"tags\":[\"multiple-choice\"]}")
                .andExpect(jsonPath("$.choices.length()").value(0))
                .andExpect(jsonPath("$.tags.length()").value(0));
        mvc.perform(get("/api/v1/items/search?q=map&kind=THEORY")).andExpect(jsonPath("$.totalItems").value(1));
    }
}
