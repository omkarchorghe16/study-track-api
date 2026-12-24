package com.studytrack.api.catalog;

import com.studytrack.api.llm.FakeLlmClientFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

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
    void rolesAreSavedFirstAndTheirTopicsWrittenInTheBackground() throws Exception {
        CountDownLatch release = new CountDownLatch(1);
        fakeLlm.answerWith(request -> {
            await(release);
            return """
                    {"topics":[{"name":"Statistics","subtopics":["Probability","probability"," "]},
                     {"name":"Empty","subtopics":[]}]}""";
        });

        add("Data Scientist").andExpect(status().isCreated())
                .andExpect(jsonPath("$[0].status").value("PENDING"));

        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].name").value("Data Scientist"))
                .andExpect(jsonPath("$[1].department").value("Data and AI"))
                .andExpect(jsonPath("$[1].topicsStatus").value("PENDING"))
                .andExpect(jsonPath("$[1].visible").value(false))
                .andExpect(jsonPath("$[1].topics").isEmpty());
        mvc.perform(patch("/api/v1/admin/catalog/tracks/" + trackId("Data Scientist"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"visible\":true}"))
                .andExpect(status().isConflict());

        release.countDown();
        waitUntilNothingPending();
        mvc.perform(get("/api/v1/admin/catalog/roles/progress")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].topics[0].name").value("Statistics"))
                .andExpect(jsonPath("$[1].topics.length()").value(1));
        add("data scientist").andExpect(status().isCreated()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void aRoleWhoseTopicsFailStaysSavedAndCanBeRetried() throws Exception {
        fakeLlm.answerWith(request -> "{\"topics\":[]}");
        add("Data Scientist").andExpect(status().isCreated());
        waitUntilNothingPending();
        mvc.perform(get("/api/v1/admin/catalog/roles/progress"))
                .andExpect(jsonPath("$[0].status").value("FAILED"))
                .andExpect(jsonPath("$[0].message").value("The AI gave no topics"));

        fakeLlm.answerWith(request -> "{\"topics\":[{\"name\":\"Statistics\",\"subtopics\":[\"Bayes\"]}]}");
        mvc.perform(post("/api/v1/admin/catalog/roles/" + trackId("Data Scientist") + "/topics"))
                .andExpect(status().isAccepted());
        waitUntilNothingPending();
        mvc.perform(get("/api/v1/admin/catalog/roles/progress")).andExpect(jsonPath("$").isEmpty());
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

        fakeLlm.answerWith(request -> "{\"topics\":[{\"name\":\"Claims\",\"subtopics\":[\"Intake\"]}]}");
        mvc.perform(post("/api/v1/admin/catalog/roles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[{\"name\":\"Claims Analyst\",\"department\":\"Insurance\"}]}"))
                .andExpect(status().isCreated());
        waitUntilNothingPending();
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

    private void waitUntilNothingPending() throws InterruptedException {
        for (int tries = 0; tries < 200; tries++) {
            Integer pending = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM study_track.catalog_tracks WHERE topics_status = 'PENDING'", Integer.class);
            if (pending == 0) {
                return;
            }
            Thread.sleep(25);
        }
        fail("The topics were not written in time");
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await(5, TimeUnit.SECONDS);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }
}
