package com.studytrack.api.subtopic;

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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SubtopicIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private StudyApiClient api;
    private long topicId;

    @BeforeEach
    void resetData() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.tags");
        api = new StudyApiClient(mvc, objectMapper);
        topicId = api.createTopic("Spring Boot");
    }

    @Test
    void buildsTreeWithOrderedChildrenAndItemCounts() throws Exception {
        long security = api.createSubtopic(topicId, null, "Security");
        long web = api.createSubtopic(topicId, null, "Web");
        long jwt = api.createSubtopic(topicId, security, "JWT");
        api.createSubtopic(topicId, security, "OAuth2");
        api.createItem(security, "What is CSRF", "EASY", "[]");
        api.createItem(jwt, "How is a JWT signed", "MEDIUM", "[]");
        api.createItem(jwt, "Where to store a JWT", "HARD", "[]");

        mvc.perform(get("/api/v1/topics/" + topicId + "/subtopics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(security))
                .andExpect(jsonPath("$[0].itemCount").value(1))
                .andExpect(jsonPath("$[0].totalItemCount").value(3))
                .andExpect(jsonPath("$[0].children[0].name").value("JWT"))
                .andExpect(jsonPath("$[0].children[0].itemCount").value(2))
                .andExpect(jsonPath("$[0].children[1].name").value("OAuth2"))
                .andExpect(jsonPath("$[0].children[1].sortOrder").value(1))
                .andExpect(jsonPath("$[1].id").value(web))
                .andExpect(jsonPath("$[1].children.length()").value(0));
    }

    @Test
    void rejectsParentFromAnotherTopic() throws Exception {
        long otherTopic = api.createTopic("Other");
        long foreignSubtopic = api.createSubtopic(otherTopic, null, "Foreign");
        mvc.perform(post("/api/v1/subtopics").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"topicId\":" + topicId + ",\"parentId\":" + foreignSubtopic + ",\"name\":\"X\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void replacesNameAndDescription() throws Exception {
        long subtopicId = api.createSubtopic(topicId, null, "Old");
        mvc.perform(put("/api/v1/subtopics/" + subtopicId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New\",\"descriptionHtml\":\"<p>About</p>\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New"))
                .andExpect(jsonPath("$.descriptionHtml").value("<p>About</p>"))
                .andExpect(jsonPath("$.sortOrder").value(0));
    }

    @Test
    void movesSubtopicButNeverUnderItsOwnSubtree() throws Exception {
        long parent = api.createSubtopic(topicId, null, "Parent");
        long child = api.createSubtopic(topicId, parent, "Child");
        long grandchild = api.createSubtopic(topicId, child, "Grandchild");

        mvc.perform(patch("/api/v1/subtopics/" + parent + "/move").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":" + grandchild + ",\"sortOrder\":0}"))
                .andExpect(status().isBadRequest());
        mvc.perform(patch("/api/v1/subtopics/" + parent + "/move").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":" + parent + ",\"sortOrder\":0}"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/api/v1/subtopics/" + grandchild + "/move").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"parentId\":null,\"sortOrder\":5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.parentId").doesNotExist())
                .andExpect(jsonPath("$.sortOrder").value(5));
        mvc.perform(get("/api/v1/topics/" + topicId + "/subtopics"))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[1].name").value("Grandchild"));
    }

    @Test
    void deletingSubtopicDeletesSubtopicsAndItems() throws Exception {
        long parent = api.createSubtopic(topicId, null, "Parent");
        long child = api.createSubtopic(topicId, parent, "Child");
        api.createItem(child, "Question", "EASY", "[]");

        mvc.perform(delete("/api/v1/subtopics/" + parent)).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/subtopics/" + child)).andExpect(status().isNotFound());
        assertEquals(0, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.questions", Integer.class));
    }
}
