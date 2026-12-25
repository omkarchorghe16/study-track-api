package com.studytrack.api.catalog;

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

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MyTopicsIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;
    private long trackId;

    @BeforeEach
    void setUp() {
        jdbc.update("DELETE FROM study_track.topics");
        jdbc.update("DELETE FROM study_track.catalog_tracks");
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbc.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES ('Java', 1)");
        trackId = jdbc.queryForObject("SELECT id FROM study_track.catalog_tracks", Long.class);
    }

    @AfterEach
    void adminAgain() {
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
    }

    private org.springframework.test.web.servlet.ResultActions addCatalogTopic(String name) throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/tracks/" + trackId + "/topics")
                .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"" + name + "\"}"));
    }

    @Test
    void anAdminAddsAVisibleTopicOnce() throws Exception {
        addCatalogTopic("Kafka").andExpect(status().isCreated()).andExpect(jsonPath("$.visible").value(true));
        addCatalogTopic("kafka").andExpect(status().isConflict());
        mvc.perform(get("/api/v1/catalog/tracks/" + trackId + "/topics")).andExpect(jsonPath("$[0].name").value("Kafka"));

        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        addCatalogTopic("Redis").andExpect(status().isForbidden());
    }

    @Test
    void anyoneCanRemoveATopicAndAddItBack() throws Exception {
        addCatalogTopic("Kafka");
        long catalogTopic = jdbc.queryForObject("SELECT id FROM study_track.catalog_topics", Long.class);
        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        String enroll = "/api/v1/catalog/topics/" + catalogTopic + "/enroll";
        mvc.perform(post(enroll)).andExpect(status().isCreated());
        long own = jdbc.queryForObject("SELECT id FROM study_track.topics", Long.class);
        mvc.perform(get("/api/v1/topics/" + own)).andExpect(jsonPath("$.role").value("Java"));

        mvc.perform(post("/api/v1/topics/" + own + "/remove")).andExpect(jsonPath("$.archived").value(true));
        mvc.perform(get("/api/v1/catalog/tracks/" + trackId + "/topics"))
                .andExpect(jsonPath("$[0].copiedTopicId").doesNotExist());

        mvc.perform(post(enroll)).andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(own));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.topics", Long.class)).isOne();
    }
}
