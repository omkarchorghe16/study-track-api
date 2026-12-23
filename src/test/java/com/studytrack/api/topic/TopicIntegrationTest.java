package com.studytrack.api.topic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TopicIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private StudyApiClient api;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.tags");
        jdbcTemplate.update("DELETE FROM study_track.users WHERE id <> 1");
        api = new StudyApiClient(mvc, objectMapper);
    }

    @Test
    void createsTopicWithLocationAndListsItWithCounts() throws Exception {
        mvc.perform(post("/api/v1/topics").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"  Java Interview \",\"description\":\"Core Java\",\"icon\":\"☕\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/v1/topics/")))
                .andExpect(jsonPath("$.name").value("Java Interview"))
                .andExpect(jsonPath("$.sortOrder").value(0))
                .andExpect(jsonPath("$.archived").value(false));
        long topicId = api.createTopic("Spring Boot");
        long subtopicId = api.createSubtopic(topicId, null, "Security");
        api.createSubtopic(topicId, subtopicId, "JWT");
        api.createItem(subtopicId, "What is CSRF", "EASY", "[]");

        mvc.perform(get("/api/v1/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Java Interview"))
                .andExpect(jsonPath("$[0].subtopicCount").value(0))
                .andExpect(jsonPath("$[1].name").value("Spring Boot"))
                .andExpect(jsonPath("$[1].sortOrder").value(1))
                .andExpect(jsonPath("$[1].subtopicCount").value(2))
                .andExpect(jsonPath("$[1].itemCount").value(1));
    }

    @Test
    void rejectsBlankNameAndDuplicateName() throws Exception {
        mvc.perform(post("/api/v1/topics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\" \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.name").exists());
        api.createTopic("Java");
        mvc.perform(post("/api/v1/topics").contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"java\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void replacesTopicAndKeepsSortOrderWhenOmitted() throws Exception {
        api.createTopic("First");
        long topicId = api.createTopic("Second");
        mvc.perform(put("/api/v1/topics/" + topicId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Renamed\",\"archived\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renamed"))
                .andExpect(jsonPath("$.archived").value(true))
                .andExpect(jsonPath("$.sortOrder").value(1));
    }

    @Test
    void deletesTopicWithItsSubtopicsAndItems() throws Exception {
        long topicId = api.createTopic("Temporary");
        long subtopicId = api.createSubtopic(topicId, null, "Subtopic");
        api.createItem(subtopicId, "Question", "HARD", "[\"temp\"]");

        mvc.perform(delete("/api/v1/topics/" + topicId)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/topics/" + topicId)).andExpect(status().isNotFound());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.subtopics", Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.questions", Integer.class));
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.question_tags", Integer.class));
    }

    @Test
    void hidesOtherUsersTopics() throws Exception {
        jdbcTemplate.update("INSERT INTO study_track.users (id, display_name, email) VALUES (2, 'Other', 'other@example.test')");
        jdbcTemplate.update("INSERT INTO study_track.topics (id, user_id, name) VALUES (900, 2, 'Not mine')");

        mvc.perform(get("/api/v1/topics")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/topics/900")).andExpect(status().isNotFound());
        mvc.perform(delete("/api/v1/topics/900")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/topics/900/subtopics")).andExpect(status().isNotFound());
    }
}
