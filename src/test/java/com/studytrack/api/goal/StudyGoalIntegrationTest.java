package com.studytrack.api.goal;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudyGoalIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void plansQuestionsPerDayAndListsTheWeakSubtopics() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.study_goals");
        StudyApiClient api = new StudyApiClient(mvc, objectMapper);
        long subtopicId = api.createSubtopic(api.createTopic("Java"), null, "Generics");
        long first = api.createItem(subtopicId, "One", "EASY", "[]");
        api.createItem(subtopicId, "Two", "EASY", "[]");
        api.createItem(subtopicId, "Three", "EASY", "[]");
        mvc.perform(get("/api/v1/study-goal")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/stats/weak-areas")).andExpect(jsonPath("$.length()").value(0));

        mvc.perform(patch("/api/v1/items/" + first + "/progress").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"LEARNING\"}")).andExpect(status().isOk());
        setGoal(LocalDate.now().plusDays(3))
                .andExpect(jsonPath("$.questionsLeft").value(3))
                .andExpect(jsonPath("$.questionsPerDay").value(1));
        mvc.perform(get("/api/v1/stats/weak-areas"))
                .andExpect(jsonPath("$[0].subtopicName").value("Generics"))
                .andExpect(jsonPath("$[0].weakness").value(50));
        setGoal(LocalDate.now().minusDays(3)).andExpect(status().isBadRequest());
        mvc.perform(delete("/api/v1/study-goal")).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/stats/activity?days=7")).andExpect(jsonPath("$.length()").value(7));
        mvc.perform(get("/api/v1/stats/activity?days=0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/items/notes")).andExpect(jsonPath("$.totalItems").value(0));
        jdbcTemplate.update("UPDATE study_track.questions SET notes_html = '<p>n</p>' WHERE id = ?", first);
        mvc.perform(get("/api/v1/items/notes")).andExpect(jsonPath("$.items[0].notesHtml").value("<p>n</p>"));
    }

    private org.springframework.test.web.servlet.ResultActions setGoal(LocalDate date) throws Exception {
        return mvc.perform(put("/api/v1/study-goal").contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetDate\":\"" + date + "\"}"));
    }
}
