package com.studytrack.api.practice;

import com.fasterxml.jackson.databind.JsonNode;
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

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PracticeIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private long topicId;
    private long parentId;

    @BeforeEach
    void resetData() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        StudyApiClient api = new StudyApiClient(mvc, objectMapper);
        topicId = api.createTopic("Java");
        parentId = api.createSubtopic(topicId, null, "Collections");
        long child = api.createSubtopic(topicId, parentId, "Maps");
        long other = api.createSubtopic(topicId, null, "Threads");
        api.createItem(parentId, "List", "EASY", "[]");
        api.createItem(child, "Map", "HARD", "[]");
        api.createItem(other, "Thread", "EASY", "[]");
    }

    @Test
    void asksOnlyTheChosenSubtreeScoresTheMarksAndClosesTheTest() throws Exception {
        String body = start("{\"topicId\":" + topicId + ",\"subtopicIds\":[" + parentId + "],\"count\":10,\"minutes\":5}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.questions.length()").value(2))
                .andExpect(jsonPath("$.secondsLeft").isNumber())
                .andReturn().getResponse().getContentAsString();
        JsonNode attempt = objectMapper.readTree(body);
        String url = "/api/v1/practice/" + attempt.get("id").asLong();

        mark(url, attempt.get("questions").get(0).get("itemId").asLong(), "CORRECT")
                .andExpect(jsonPath("$.scorePercent").value(50));
        mark(url, attempt.get("questions").get(1).get("itemId").asLong(), "PARTLY")
                .andExpect(jsonPath("$.scorePercent").value(75));
        mvc.perform(post(url + "/finish")).andExpect(jsonPath("$.finishedAt").isNotEmpty());
        mark(url, attempt.get("questions").get(0).get("itemId").asLong(), "WRONG").andExpect(status().isConflict());
    }

    @Test
    void refusesAChoiceWithoutQuestions() throws Exception {
        start("{\"topicId\":" + topicId + ",\"difficulty\":\"MEDIUM\",\"count\":5}").andExpect(status().isBadRequest());
    }

    private org.springframework.test.web.servlet.ResultActions start(String json) throws Exception {
        return mvc.perform(post("/api/v1/practice").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private org.springframework.test.web.servlet.ResultActions mark(String url, long itemId, String result) throws Exception {
        return mvc.perform(put(url + "/answers/" + itemId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"result\":\"" + result + "\"}"));
    }
}
