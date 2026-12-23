package com.studytrack.api.discussion;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.studytrack.api.llm.FakeLlmClientFactory;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DiscussionIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private FakeLlmClientFactory fakeLlm;
    @Autowired
    private ObjectMapper objectMapper;

    private StudyApiClient api;
    private long itemId;

    @BeforeEach
    void resetData() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.llm_settings");
        fakeLlm.reset();
        api = new StudyApiClient(mvc, objectMapper);
        fakeLlm.answerWith(request -> "{\"reply\":\"A <stack> frame.\"}");
        long topicId = api.createTopic("Java");
        long subtopicId = api.createSubtopic(topicId, null, "Memory");
        itemId = api.createItem(subtopicId, "Stack", "EASY", "[]");
    }

    @Test
    void repliesAreKeptAndCanBeSavedToTheNotes() throws Exception {
        ask("Explain simpler").andExpect(status().isOk())
                .andExpect(jsonPath("$.messages.length()").value(2))
                .andExpect(jsonPath("$.messages[1].content").value("A <stack> frame."))
                .andExpect(jsonPath("$.remainingToday").value(29));
        assertTrue(fakeLlm.getRequests().getFirst().userPrompt().contains("Question: Stack"));

        Long replyId = jdbcTemplate.queryForObject(
                "SELECT id FROM study_track.discussion_messages WHERE role = 'ASSISTANT'", Long.class);
        mvc.perform(post("/api/v1/discussions/messages/" + replyId + "/notes")).andExpect(status().isNoContent());
        String notes = jdbcTemplate.queryForObject("SELECT notes_html FROM study_track.questions WHERE id = ?",
                String.class, itemId);
        assertTrue(notes.contains("A &lt;stack&gt; frame."), notes);
        mvc.perform(get("/api/v1/discussions?itemId=" + itemId)).andExpect(jsonPath("$.messages.length()").value(2));
    }

    @Test
    void failedCallsAreNotCountedAndTheDailyLimitStopsFurtherMessages() throws Exception {
        fakeLlm.answerWith(request -> {
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "Groq is busy");
        });
        ask("Hello").andExpect(status().isFailedDependency());
        mvc.perform(get("/api/v1/discussions?itemId=" + itemId))
                .andExpect(jsonPath("$.messages.length()").value(0))
                .andExpect(jsonPath("$.remainingToday").value(30));

        for (int i = 0; i < 30; i++) {
            jdbcTemplate.update("INSERT INTO study_track.discussion_messages (user_id, question_id, role, content) "
                    + "VALUES (1, ?, 'USER', 'x')", itemId);
        }
        ask("One more").andExpect(status().isTooManyRequests());
        mvc.perform(get("/api/v1/discussions")).andExpect(status().isBadRequest());
    }

    private ResultActions ask(String message) throws Exception {
        return mvc.perform(post("/api/v1/discussions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":" + itemId + ",\"message\":\"" + message + "\"}"));
    }
}
