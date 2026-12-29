package com.studytrack.api.catalog;

import com.studytrack.api.llm.FakeLlmClientFactory;
import org.junit.jupiter.api.AfterEach;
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
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
    @Autowired
    private FakeLlmClientFactory fakeLlm;
    private Long topicId;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM study_track.catalog_tracks");
        jdbc.update("DELETE FROM study_track.llm_settings");
        fakeLlm.reset();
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

    /** All test classes share one database, and they run in any order. */
    @AfterEach
    void makeTheUserAdminAgain() {
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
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
    void questionsForApprovalStayHiddenWithTheTopicsAndSubtopicsTheyAdd() throws Exception {
        String known = entry("Collections > Maps", "THEORY", "What is a map?", "");
        String added = entry("Streams", "THEORY", "What is a stream?", "").replace("Core", "Functional Java");
        String tooDeep = entry("Streams > Collectors", "THEORY", "What is a collector?", "");
        String noRole = entry("Streams", "THEORY", "Which role?", "").replace("java", "Cobol");

        mvc.perform(post("/api/v1/admin/catalog/questions/import?awaitApproval=true").contentType(MediaType.APPLICATION_JSON)
                        .content("[" + known + "," + added + "," + tooDeep + "," + noRole + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.added").value(2))
                .andExpect(jsonPath("$.rejected.length()").value(2));

        assertThat(jdbc.queryForList("SELECT question FROM study_track.catalog_questions WHERE status = 'DRAFT'",
                String.class)).containsExactlyInAnyOrder("What is a map?", "What is a stream?");
        assertThat(jdbc.queryForObject("SELECT visible FROM study_track.catalog_topics WHERE name = 'Functional Java'",
                Boolean.class)).isFalse();
        assertThat(jdbc.queryForObject("SELECT pending FROM study_track.catalog_subtopics WHERE name = 'Streams'",
                Boolean.class)).isTrue();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.catalog_tracks", Long.class)).isEqualTo(1);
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
    void previewMarksNewRepeatedAndBrokenEntriesAndSavesNothing() throws Exception {
        String first = entry("Collections > Maps", "THEORY", "What is the difference between HashMap and TreeMap?", "");
        String reworded = entry("Collections > Maps", "THEORY", "Explain the difference between TreeMap and HashMap.", "");

        mvc.perform(post("/api/v1/admin/catalog/questions/preview").contentType(MediaType.APPLICATION_JSON)
                        .content("[" + first + "," + reworded + "," + entry("Lists", "THEORY", "Where?", "") + "]"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].status").value("NEW"))
                .andExpect(jsonPath("$[1].status").value("DUPLICATE"))
                .andExpect(jsonPath("$[2].status").value("INVALID"));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.catalog_questions", Long.class)).isZero();
    }

    @Test
    void questionsAreReadFromADocument() throws Exception {
        fakeLlm.answerWith(request -> "{\"questions\":[{\"subtopic\":\"Collections > Maps\",\"type\":\"THEORY\","
                + "\"difficulty\":\"EASY\",\"question\":\"What is a map?\",\"options\":[],\"correctOption\":0,"
                + "\"answer\":\"Pairs.\",\"explanation\":\"\",\"code\":\"\"}]}");

        mvc.perform(multipart("/api/v1/admin/catalog/topics/" + topicId + "/questions/extract")
                        .file(new MockMultipartFile("file", "notes.txt", "text/plain", "A map holds pairs.".getBytes())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parts").value(1))
                .andExpect(jsonPath("$.questions[0].track").value("Java"))
                .andExpect(jsonPath("$.questions[0].topic").value("Core"));
    }

    @Test
    void onlyAnAdminMayImport() throws Exception {
        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        send("[]").andExpect(status().isForbidden());
    }
}
