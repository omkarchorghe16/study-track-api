package com.studytrack.api;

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
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminOnlyChangesIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void notAnAdmin() {
        jdbc.update("DELETE FROM study_track.topics");
        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
    }

    @AfterEach
    void adminAgain() {
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
    }

    private void forbidden(MockHttpServletRequestBuilder request) throws Exception {
        mvc.perform(request).andExpect(status().isForbidden());
    }

    @Test
    void anotherUserMayAddButNotEditOrDelete() throws Exception {
        mvc.perform(post("/api/v1/topics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"Mine\"}"))
                .andExpect(status().isCreated());
        long topic = jdbc.queryForObject("SELECT id FROM study_track.topics", Long.class);
        mvc.perform(post("/api/v1/subtopics").contentType(MediaType.APPLICATION_JSON)
                .content("{\"topicId\":" + topic + ",\"name\":\"Part\"}")).andExpect(status().isCreated());
        long subtopic = jdbc.queryForObject("SELECT id FROM study_track.subtopics", Long.class);

        forbidden(put("/api/v1/topics/" + topic).contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"New\"}"));
        forbidden(delete("/api/v1/topics/" + topic));
        forbidden(put("/api/v1/subtopics/" + subtopic).contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"New\"}"));
        forbidden(delete("/api/v1/subtopics/" + subtopic));
    }
}
