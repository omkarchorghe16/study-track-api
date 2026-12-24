package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Picked roles are saved per user and put their topics first. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:preferred-roles;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
@AutoConfigureMockMvc
class PreferredRoleIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void pickedRolesAreSavedAndTheirTopicsComeFirst() throws Exception {
        long java = addRole("Java role", "Java basics");
        long python = addRole("Python role", "Python basics");
        mvc.perform(post("/api/v1/catalog/topics/" + java + "/enroll")).andExpect(status().isCreated());
        mvc.perform(post("/api/v1/catalog/topics/" + python + "/enroll")).andExpect(status().isCreated());
        long pythonTrack = jdbcTemplate.queryForObject(
                "SELECT track_id FROM study_track.catalog_topics WHERE id = ?", Long.class, python);
        mvc.perform(get("/api/v1/topics")).andExpect(jsonPath("$[0].name").value("Java basics"));

        mvc.perform(put("/api/v1/catalog/preferred-roles/" + pythonTrack)).andExpect(status().isNoContent());
        mvc.perform(put("/api/v1/catalog/preferred-roles/" + pythonTrack)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/catalog/preferred-roles"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0]").value((int) pythonTrack));
        mvc.perform(get("/api/v1/topics")).andExpect(jsonPath("$[0].name").value("Python basics"));
        mvc.perform(get("/api/v1/stats/overview")).andExpect(jsonPath("$.topics[0].name").value("Python basics"));

        mvc.perform(delete("/api/v1/catalog/preferred-roles/" + pythonTrack)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/catalog/preferred-roles")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(put("/api/v1/catalog/preferred-roles/999999")).andExpect(status().isNotFound());
    }

    /** A role with one topic; returns the catalog topic's id. */
    private long addRole(String role, String topic) {
        jdbcTemplate.update("INSERT INTO study_track.catalog_tracks (name) VALUES (?)", role);
        jdbcTemplate.update("INSERT INTO study_track.catalog_topics (track_id, name) "
                + "SELECT id, ? FROM study_track.catalog_tracks WHERE name = ?", topic, role);
        return jdbcTemplate.queryForObject("SELECT id FROM study_track.catalog_topics WHERE name = ?", Long.class, topic);
    }
}
