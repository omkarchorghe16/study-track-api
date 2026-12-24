package com.studytrack.api.catalog;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class QuestionBankIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    private Long topicId;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM study_track.catalog_tracks");
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbc.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES ('Java', 1)");
        Long trackId = jdbc.queryForObject("SELECT id FROM study_track.catalog_tracks", Long.class);
        jdbc.update("INSERT INTO study_track.catalog_topics (track_id, name, sort_order) VALUES (?, 'Core', 1)", trackId);
        topicId = jdbc.queryForObject("SELECT id FROM study_track.catalog_topics", Long.class);
        jdbc.update("INSERT INTO study_track.catalog_subtopics (catalog_topic_id, name, sort_order) "
                + "VALUES (?, 'Collections', 1)", topicId);
        jdbc.update("INSERT INTO study_track.catalog_subtopics (catalog_topic_id, parent_id, name, sort_order) "
                + "SELECT catalog_topic_id, id, 'Maps', 1 FROM study_track.catalog_subtopics");
    }

    private ResultActions send(String json) throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/questions/import").contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private static String entry(String subtopic, String type, String question, String extra) {
        return "{\"track\":\"java\",\"topic\":\"Core\",\"subtopic\":\"" + subtopic + "\",\"type\":\"" + type
                + "\",\"difficulty\":\"EASY\",\"question\":\"" + question + "\",\"answer\":\"Yes.\"" + extra + "}";
    }

    @Test
    void goodEntriesArePublishedAndTheOthersAreReported() throws Exception {
        String good = entry("Collections>Maps", "MULTIPLE_CHOICE", "Which one?",
                ",\"options\":[\"A\",\"B\"],\"correctOption\":1");
        String printed = entry("Collections › Maps", "CODE_OUTPUT", "What prints?", ",\"code\":\"print(1)\"");
        String unknown = entry("Lists", "THEORY", "Where?", "");
        String noOption = entry("Collections > Maps", "MULTIPLE_CHOICE", "And?", "");

        send("[" + good + "," + printed + "," + good + "," + unknown + "," + noOption + ",null]")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.received").value(6))
                .andExpect(jsonPath("$.added").value(2))
                .andExpect(jsonPath("$.duplicates").value(1))
                .andExpect(jsonPath("$.rejected.length()").value(3));

        assertThat(jdbc.queryForList("SELECT question FROM study_track.catalog_questions WHERE status = 'PUBLISHED'",
                String.class)).containsExactlyInAnyOrder("Which one?", "What prints?\n\n```\nprint(1)\n```");
        send("[" + good + "]").andExpect(jsonPath("$.added").value(0)).andExpect(jsonPath("$.duplicates").value(1));
    }

    @Test
    void thePromptNamesTheSubtopicsThatNeedQuestionsAndWhatIsAlreadyAsked() throws Exception {
        send("[" + entry("Collections > Maps", "THEORY", "What is a map?", "") + "]").andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/catalog/topics/" + topicId + "/import-prompt"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtopics").value(1))
                .andExpect(jsonPath("$.prompt").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("track: Java\ntopic: Core"),
                        org.hamcrest.Matchers.containsString("- Collections > Maps"),
                        org.hamcrest.Matchers.containsString("already asked: What is a map?"))));
    }

    @Test
    void onlyAnAdminMayImport() throws Exception {
        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        send("[]").andExpect(status().isForbidden());
    }
}
