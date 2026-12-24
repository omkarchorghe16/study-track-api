package com.studytrack.api.progress;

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
class QuestionAnswerIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbc;

    private long create(String url, String json, String table) throws Exception {
        mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json)).andExpect(status().isCreated());
        return jdbc.queryForObject("SELECT MAX(id) FROM study_track." + table, Long.class);
    }

    @Test
    void anAnswerIsKeptAndStudyContinuesAtTheNextQuestion() throws Exception {
        jdbc.update("DELETE FROM study_track.topics");
        long topic = create("/api/v1/topics", "{\"name\":\"Answers\"}", "topics");
        long subtopic = create("/api/v1/subtopics", "{\"topicId\":" + topic + ",\"name\":\"Basics\"}", "subtopics");
        String question = "{\"subtopicId\":" + subtopic + ",\"itemType\":\"QUESTION\",\"difficulty\":\"EASY\",\"title\":";
        long first = create("/api/v1/items", question + "\"One?\"}", "questions");
        long second = create("/api/v1/items", question + "\"Two?\"}", "questions");
        String next = "/api/v1/topics/" + topic + "/items/next";
        String list = "/api/v1/topics/" + topic + "/items";
        mvc.perform(get(list + "?multipleChoice=true")).andExpect(jsonPath("$.totalItems").value(0));
        jdbc.update("UPDATE study_track.questions SET difficulty = 'HARD' WHERE id = ?", first);
        mvc.perform(get(list + "?multipleChoice=false")).andExpect(jsonPath("$.items[0].id").value(second));
        jdbc.update("UPDATE study_track.questions SET difficulty = 'EASY' WHERE id = ?", first);
        mvc.perform(get(next)).andExpect(jsonPath("$.itemId").value(first));

        String answers = "/api/v1/items/" + first + "/answers";
        mvc.perform(post(answers).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post(answers).contentType(MediaType.APPLICATION_JSON).content("{\"correct\":false}"))
                .andExpect(jsonPath("$.correct").value(false))
                .andExpect(jsonPath("$.status").value("LEARNING"));

        mvc.perform(get(next + "?subtopicId=" + subtopic))
                .andExpect(jsonPath("$.itemId").value(second))
                .andExpect(jsonPath("$.position").value(1));
        mvc.perform(get("/api/v1/topics/" + topic + "/items"))
                .andExpect(jsonPath("$.items[0].lastAnswerCorrect").value(false));
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.question_answers", Long.class)).isOne();
    }
}
