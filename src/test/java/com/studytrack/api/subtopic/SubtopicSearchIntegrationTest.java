package com.studytrack.api.subtopic;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubtopicSearchIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void findsByNameIgnoringHyphensAndSpaces() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        StudyApiClient api = new StudyApiClient(mvc, objectMapper);
        long topic = api.createTopic("Java");
        long concurrency = api.createSubtopic(topic, null, "Concurrency");
        long threads = api.createSubtopic(topic, concurrency, "Multithreading");
        api.createSubtopic(topic, threads, "Thread pools");
        api.createItem(threads, "What is a thread?", "EASY", "[]");

        mvc.perform(get("/api/v1/subtopics/search").param("q", "multi-threading"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].subtopicId").value(threads))
                .andExpect(jsonPath("$[0].path").value("Concurrency › Multithreading"))
                .andExpect(jsonPath("$[0].topicName").value("Java"))
                .andExpect(jsonPath("$[0].itemCount").value(1));
        mvc.perform(get("/api/v1/subtopics/search").param("q", "java pools"))
                .andExpect(jsonPath("$[0].name").value("Thread pools"));
        // The topic's name alone lists none: the topic itself is the answer to that.
        mvc.perform(get("/api/v1/subtopics/search").param("q", "java")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/subtopics/search").param("q", "--")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/api/v1/subtopics/search").param("q", " ")).andExpect(status().isBadRequest());
    }
}
