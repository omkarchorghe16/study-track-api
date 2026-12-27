package com.studytrack.api.catalog;

import com.studytrack.api.llm.FakeLlmClientFactory;
import com.studytrack.api.llm.LlmException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogRoleIntegrationTest {
    private static final String TOPICS = """
            {"topics":[{"name":"Statistics","subtopics":["Probability","probability"," ","Bayes"]},
             {"name":"Empty","subtopics":[]}]}""";
    private static final String QUESTIONS = """
            {"questions":[{"type":"THEORY","difficulty":"EASY","question":"What is a prior?",
             "shortAnswer":"A belief before the data.","explanation":"It is updated."}]}""";
    @Autowired
    private MockMvc mvc;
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
        jdbcTemplate.update("INSERT INTO study_track.catalog_tracks (name) VALUES ('Java Developer')");
        fakeLlm.reset();
    }

    /** All test classes share one database, and they run in any order. */
    @AfterEach
    void makeTheUserAdminAgain() {
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
    }

    @Test
    void offeredRolesLeaveOutTheOnesTheCatalogHas() throws Exception {
        jdbcTemplate.update("INSERT INTO study_track.catalog_tracks (name) VALUES ('data scientist')");

        mvc.perform(get("/api/v1/admin/catalog/roles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Full-Stack Java Developer"))
                .andExpect(jsonPath("$[0].department").value("Software development"))
                .andExpect(jsonPath("$[?(@.name == 'Data Scientist')]").isEmpty())
                .andExpect(jsonPath("$[?(@.name == 'Data Analyst')].department").value("Data and AI"));
    }

    @Test
    void addingARoleSavesItWithoutAskingTheAi() throws Exception {
        add("Data Scientist").andExpect(status().isCreated()).andExpect(jsonPath("$[0].name").value("Data Scientist"));

        assertEquals(0, fakeLlm.getRequests().size());
        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].topicsStatus").value("PENDING"))
                .andExpect(jsonPath("$[1].visible").value(false))
                .andExpect(jsonPath("$[1].topics").isEmpty());
        mvc.perform(post("/api/v1/admin/catalog/tracks/approve").contentType(MediaType.APPLICATION_JSON)
                .content("{\"ids\":[" + trackId("Data Scientist") + "]}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/admin/catalog/visibility")).andExpect(jsonPath("$[1].visible").value(true));
        add("data scientist").andExpect(status().isCreated()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void startingARoleWritesItsTopicsAndThenTheirQuestions() throws Exception {
        add("Data Scientist");
        fakeLlm.answerWith(request -> request.systemPrompt().equals(topicsPrompt()) ? TOPICS : QUESTIONS);

        start(trackId("Data Scientist"));
        waitUntilIdle();

        mvc.perform(get("/api/v1/admin/catalog/writing"))
                .andExpect(jsonPath("$[1].topics[0].subtopics.length()").value(2))
                .andExpect(jsonPath("$[1].topics[0].subtopics[0].name").value("Probability"))
                .andExpect(jsonPath("$[1].topics[0].subtopics[0].questions").value(1));
    }

    @Test
    void topicsAloneCanBeWrittenAndWaitForApproval() throws Exception {
        add("Data Scientist");
        fakeLlm.answerWith(request -> TOPICS);

        mvc.perform(post("/api/v1/admin/catalog/writing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"trackId\":" + trackId("Data Scientist") + ",\"topicsOnly\":true}"))
                .andExpect(status().is2xxSuccessful());
        waitUntilIdle();

        assertEquals(1, fakeLlm.getRequests().size());
        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].topics[0].visible").value(false));
        mvc.perform(get("/api/v1/admin/catalog/subtopics/pending")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void aRoleWithTopicsGetsOnlyTheOnesItIsMissing() throws Exception {
        add("Data Scientist");
        fakeLlm.answerWith(request -> TOPICS);
        start(trackId("Data Scientist"));
        waitUntilIdle();
        String count = "SELECT COUNT(*) FROM study_track.catalog_topics WHERE track_id = ?";
        int before = jdbcTemplate.queryForObject(count, Integer.class, trackId("Data Scientist"));
        fakeLlm.answerWith(request -> """
                {"topics":[{"name":"Model Monitoring","subtopics":["Drift"]}]}""");

        mvc.perform(post("/api/v1/admin/catalog/writing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"trackId\":" + trackId("Data Scientist") + ",\"topicsOnly\":true}"))
                .andExpect(status().is2xxSuccessful());
        waitUntilIdle();

        assertEquals(before + 1, jdbcTemplate.queryForObject(count, Integer.class, trackId("Data Scientist")));
    }

    @Test
    void whatFailedStaysPendingAndTheNextStartWritesOnlyThat() throws Exception {
        add("Data Scientist");
        fakeLlm.answerWith(request -> {
            if (request.systemPrompt().equals(topicsPrompt())) {
                return TOPICS;
            }
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "Every AI provider is paused");
        });
        start(trackId("Data Scientist"));
        waitUntilIdle();
        mvc.perform(get("/api/v1/admin/catalog/writing"))
                .andExpect(jsonPath("$[1].topics[0].subtopics[0].questions").value(0))
                .andExpect(jsonPath("$[1].message").value("Bayes: Every AI provider is paused"));

        fakeLlm.reset();
        // A question of its own each time: a topic does not take the same one twice.
        fakeLlm.answerWith(request -> QUESTIONS.replace("a prior", "a prior, part " + fakeLlm.getRequests().size()));
        start(trackId("Data Scientist"));
        waitUntilIdle();

        mvc.perform(get("/api/v1/admin/catalog/writing"))
                .andExpect(jsonPath("$[1].message").doesNotExist())
                .andExpect(jsonPath("$[1].topics[0].subtopics[1].questions").value(1));
        assertEquals(2, fakeLlm.getRequests().size());
    }

    @Test
    void topicsThatFailAreReportedAndNothingElseIsAsked() throws Exception {
        add("Data Scientist");
        fakeLlm.answerWith(request -> "{\"topics\":[]}");

        start(trackId("Data Scientist"));
        waitUntilIdle();

        mvc.perform(get("/api/v1/admin/catalog/writing")).andExpect(jsonPath("$[1].message").value("The AI gave no topics"));
        assertEquals(1, fakeLlm.getRequests().size());
    }

    @Test
    void onlyAnAdminAddsRoles() throws Exception {
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        add("Data Scientist").andExpect(status().isForbidden());

        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.catalog_tracks", Integer.class));
    }

    @Test
    void suggestionsLeaveOutExistingRolesAndASuggestedRoleKeepsItsDepartment() throws Exception {
        fakeLlm.answerWith(request -> """
                {"roles":[{"name":"java developer","department":"Software development"},
                 {"name":"data scientist","department":"Wrong"},
                 {"name":"Claims Analyst","department":"Insurance"},
                 {"name":"claims analyst","department":"Insurance"},{"name":" ","department":""}]}""");

        mvc.perform(post("/api/v1/admin/catalog/roles/suggestions").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"roles in insurance\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Data Scientist"))
                .andExpect(jsonPath("$[0].department").value("Data and AI"))
                .andExpect(jsonPath("$[1].department").value("Insurance"));

        mvc.perform(post("/api/v1/admin/catalog/roles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[{\"name\":\"Claims Analyst\",\"department\":\"Insurance\"}]}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].department").value("Insurance"));
    }

    private org.springframework.test.web.servlet.ResultActions add(String name) throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/roles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"roles\":[{\"name\":\"" + name + "\"}]}"));
    }

    private Long trackId(String name) {
        return jdbcTemplate.queryForObject("SELECT id FROM study_track.catalog_tracks WHERE name = ?", Long.class, name);
    }

    private void start(Long trackId) throws Exception {
        mvc.perform(post("/api/v1/admin/catalog/writing").contentType(MediaType.APPLICATION_JSON)
                .content("{\"trackId\":" + trackId + "}")).andExpect(status().isAccepted());
    }

    private void waitUntilIdle() throws Exception {
        for (int tries = 0; tries < 200; tries++) {
            String body = mvc.perform(get("/api/v1/admin/catalog/writing")).andReturn().getResponse()
                    .getContentAsString();
            if (!body.contains("\"running\":true")) {
                return;
            }
            Thread.sleep(25);
        }
        fail("The writing did not finish in time");
    }

    private String topicsPrompt() {
        return CatalogRolePrompt.buildTopicsRequest("Data Scientist", null).systemPrompt();
    }
}
