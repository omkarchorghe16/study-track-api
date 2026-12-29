package com.studytrack.api.lesson;

import com.studytrack.api.llm.FakeLlmClientFactory;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogLessonIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FakeLlmClientFactory fakeLlm;

    private StudyApiClient api;

    @BeforeEach
    void resetData() {
        jdbc.update("DELETE FROM study_track.topics");
        jdbc.update("DELETE FROM study_track.shared_lessons");
        jdbc.update("DELETE FROM study_track.catalog_tracks");
        fakeLlm.reset();
        api = new StudyApiClient(mvc, objectMapper);
    }

    @AfterEach
    void restoreSharedRows() {
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbc.update("DELETE FROM study_track.catalog_tracks");
    }

    /** A topic "Governance" with a subtopic "Risk" in a role of its own; returns the topic's id. */
    private long addGovernanceTo(String role) {
        jdbc.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES (?, 1)", role);
        jdbc.update("INSERT INTO study_track.catalog_topics (track_id, name, sort_order) "
                + "SELECT id, 'Governance', 1 FROM study_track.catalog_tracks WHERE name = ?", role);
        Long topicId = jdbc.queryForObject("SELECT MAX(id) FROM study_track.catalog_topics", Long.class);
        jdbc.update("INSERT INTO study_track.catalog_subtopics (catalog_topic_id, name, sort_order) VALUES (?, 'Risk', 1)", topicId);
        return topicId;
    }

    private long subtopicOf(long catalogTopicId) {
        return jdbc.queryForObject("SELECT id FROM study_track.catalog_subtopics WHERE catalog_topic_id = ?", Long.class,
                catalogTopicId);
    }

    private static String url(long catalogTopicId) {
        return "/api/v1/admin/catalog/topics/" + catalogTopicId + "/lessons";
    }

    private ResultActions save(String url, String text) throws Exception {
        return mvc.perform(put(url).contentType(MediaType.APPLICATION_JSON).content(
                "{\"provider\":\"ANTHROPIC\",\"model\":\"sample-model\",\"content\":{\"sections\":[{\"title\":\"In short\","
                        + "\"kind\":\"TEXT\",\"text\":\"" + text + "\"}]}}"));
    }

    /** A copy of the catalog topic in the user's topics, under any name. */
    private long copyOf(long catalogTopicId, String name) throws Exception {
        long topicId = api.createTopic(name);
        jdbc.update("UPDATE study_track.topics SET catalog_topic_id = ? WHERE id = ?", catalogTopicId, topicId);
        return topicId;
    }

    @Test
    void topicsOfTheSameNameInTwoRolesHaveTheirOwnLessons() throws Exception {
        long enterprise = addGovernanceTo("Enterprise Architect");
        long data = addGovernanceTo("Data Architect");
        save(url(enterprise), "For the enterprise.").andExpect(status().isOk()).andExpect(jsonPath("$.saved").value(true));
        save(url(enterprise) + "?subtopicId=" + subtopicOf(enterprise), "Its risks.").andExpect(status().isOk())
                .andExpect(jsonPath("$.path").value("Risk"));

        long own = copyOf(enterprise, "Governance (Enterprise Architect)");
        long ownRisk = api.createSubtopic(own, null, "Risk");
        long other = copyOf(data, "Governance");
        mvc.perform(get("/api/v1/topics/" + own + "/lesson")).andExpect(jsonPath("$.state").value("READY"))
                .andExpect(jsonPath("$.lesson.model").value("sample-model"))
                .andExpect(jsonPath("$.lesson.content.sections[0].text").value("For the enterprise."));
        mvc.perform(get("/api/v1/topics/" + own + "/lesson?subtopicId=" + ownRisk))
                .andExpect(jsonPath("$.lesson.content.sections[0].text").value("Its risks."));
        mvc.perform(get("/api/v1/topics/" + other + "/lesson")).andExpect(jsonPath("$.state").value("NONE"));
        assertThat(fakeLlm.getRequests()).isEmpty();
    }

    @Test
    void savingAgainReplacesTheLessonAndTheListSaysWhatIsMissing() throws Exception {
        long topic = addGovernanceTo("Enterprise Architect");
        save(url(topic), "First.").andExpect(status().isOk());
        save(url(topic), "Second.").andExpect(status().isOk());

        assertThat(jdbc.queryForList("SELECT content FROM study_track.shared_lessons", String.class)).singleElement()
                .asString().contains("Second.");
        mvc.perform(get(url(topic))).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].saved").value(true)).andExpect(jsonPath("$[0].path").doesNotExist())
                .andExpect(jsonPath("$[1].saved").value(false)).andExpect(jsonPath("$[1].path").value("Risk"));
    }

    @Test
    void refusesAnEmptyLessonAnUnknownPlaceAndAnyoneButAnAdmin() throws Exception {
        long topic = addGovernanceTo("Enterprise Architect");
        long elsewhere = subtopicOf(addGovernanceTo("Data Architect"));
        save(url(topic), "").andExpect(status().isBadRequest());
        save(url(topic) + "?subtopicId=" + elsewhere, "Text.").andExpect(status().isNotFound());
        save(url(999999), "Text.").andExpect(status().isNotFound());

        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        save(url(topic), "Text.").andExpect(status().isForbidden());
        mvc.perform(get(url(topic))).andExpect(status().isForbidden());
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.shared_lessons", Long.class)).isZero();
    }
}
