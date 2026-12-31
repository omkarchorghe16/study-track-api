package com.studytrack.api.lesson;

import com.studytrack.api.llm.FakeLlmClientFactory;
import com.studytrack.api.llm.LlmException;
import com.studytrack.api.support.StudyApiClient;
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
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.ObjectMapper;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LessonIntegrationTest {
    private static final String PROMPTS = "/api/v1/admin/ai/prompts";

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FakeLlmClientFactory fakeLlm;

    private StudyApiClient api;
    private long topicId;
    private long subtopicId;
    private String firstPrompt;

    private static String lesson(String text) {
        return "{\"sections\":[{\"title\":\"In short\",\"kind\":\"TEXT\",\"text\":\"" + text + "\"}]}";
    }

    @BeforeEach
    void resetData() throws Exception {
        jdbc.update("DELETE FROM study_track.llm_settings");
        jdbc.update("DELETE FROM study_track.topics");
        jdbc.update("DELETE FROM study_track.shared_lessons");
        firstPrompt = jdbc.queryForObject("SELECT content FROM study_track.ai_prompts WHERE prompt_key = 'SUBTOPIC_LESSON'",
                String.class);
        fakeLlm.reset();
        fakeLlm.answerWith(request -> lesson("Keys and values."));
        api = new StudyApiClient(mvc, objectMapper);
        topicId = api.createTopic("Java");
        subtopicId = api.createSubtopic(topicId, api.createSubtopic(topicId, null, "Collections"), "Maps");
    }

    @AfterEach
    void restoreSharedRows() {
        jdbc.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbc.update("UPDATE study_track.ai_prompts SET content = ? WHERE prompt_key = 'SUBTOPIC_LESSON'", firstPrompt);
        jdbc.update("DELETE FROM study_track.catalog_tracks");
    }

    private String url(Long subtopic) {
        return "/api/v1/topics/" + topicId + "/lesson" + (subtopic == null ? "" : "?subtopicId=" + subtopic);
    }

    /** Reads the status until the background job has ended. */
    private ResultActions finished(String url) throws Exception {
        for (int tries = 0; tries < 200; tries++) {
            ResultActions answer = mvc.perform(get(url)).andExpect(status().isOk());
            if (!answer.andReturn().getResponse().getContentAsString().contains("\"WRITING\"")) {
                return answer;
            }
            Thread.sleep(25);
        }
        throw new AssertionError("The lesson is still being written");
    }

    private ResultActions write(String url) throws Exception {
        mvc.perform(post(url)).andExpect(status().is2xxSuccessful());
        return finished(url.replaceAll("[?&]rewrite=true", ""));
    }

    @Test
    void readingNeverAsksTheAiAndWritingAsksItOnce() throws Exception {
        mvc.perform(get(url(subtopicId))).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("NONE"))
                .andExpect(jsonPath("$.lesson").doesNotExist());
        assertThat(fakeLlm.getRequests()).isEmpty();

        write(url(subtopicId)).andExpect(jsonPath("$.state").value("READY"))
                .andExpect(jsonPath("$.lesson.subtopicId").value(subtopicId))
                .andExpect(jsonPath("$.lesson.content.sections[0].text").value("Keys and values."));
        mvc.perform(post(url(subtopicId))).andExpect(status().isOk()).andExpect(jsonPath("$.state").value("READY"));

        assertThat(fakeLlm.getRequests()).hasSize(1);
        assertThat(fakeLlm.getRequests().getFirst().systemPrompt()).startsWith(firstPrompt);
        assertThat(fakeLlm.getRequests().getFirst().userPrompt())
                .contains("<topic>Java</topic>", "<subtopic>Collections > Maps</subtopic>");
    }

    @Test
    void theAiIsToldTheRoleOfACatalogTopicButNoneForATopicOfTheUsersOwn() throws Exception {
        write(url(subtopicId));
        assertThat(fakeLlm.getRequests().getLast().userPrompt()).doesNotContain("<role>");
        assertThat(fakeLlm.getRequests().getLast().systemPrompt()).doesNotContain("role's own programming language");

        jdbc.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES ('Full-Stack Java Developer', 1)");
        jdbc.update("INSERT INTO study_track.catalog_topics (track_id, name, sort_order) "
                + "SELECT id, 'Java', 1 FROM study_track.catalog_tracks WHERE name = 'Full-Stack Java Developer'");
        jdbc.update("UPDATE study_track.topics SET catalog_topic_id = (SELECT MAX(id) FROM study_track.catalog_topics) "
                + "WHERE id = ?", topicId);
        for (Long subtopic : new Long[]{subtopicId, null}) {
            write(url(subtopic)).andExpect(jsonPath("$.state").value("READY"));
            assertThat(fakeLlm.getRequests().getLast().userPrompt())
                    .contains("<role>Full-Stack Java Developer</role>\n<topic>Java</topic>");
            assertThat(fakeLlm.getRequests().getLast().systemPrompt()).startsWith(firstPrompt)
                    .contains("role's own programming language", "Answer format");
        }
    }

    @Test
    void writingGoesOnWithoutTheCallerAndIsStartedOnlyOnce() throws Exception {
        CountDownLatch answer = new CountDownLatch(1);
        fakeLlm.answerWith(request -> {
            try {
                assertThat(answer.await(10, TimeUnit.SECONDS)).isTrue();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
            return lesson("Written meanwhile.");
        });
        try {
            mvc.perform(post(url(subtopicId))).andExpect(status().isAccepted()).andExpect(jsonPath("$.state").value("WRITING"));
            mvc.perform(post(url(subtopicId))).andExpect(status().isAccepted());
            mvc.perform(get(url(subtopicId))).andExpect(jsonPath("$.state").value("WRITING"));
            mvc.perform(get(url(null))).andExpect(jsonPath("$.state").value("NONE"));
        } finally {
            answer.countDown();
        }

        finished(url(subtopicId)).andExpect(jsonPath("$.lesson.content.sections[0].text").value("Written meanwhile."));
        assertThat(fakeLlm.getRequests()).hasSize(1);
    }

    @Test
    void theTopicAsAWholeHasItsOwnLesson() throws Exception {
        write(url(null)).andExpect(jsonPath("$.state").value("READY"))
                .andExpect(jsonPath("$.lesson.subtopicId").doesNotExist());

        mvc.perform(get(url(subtopicId))).andExpect(jsonPath("$.state").value("NONE"));
        assertThat(fakeLlm.getRequests().getFirst().userPrompt()).doesNotContain("<subtopic>");
    }

    @Test
    void aSubtopicOfAnotherTopicIsNotFound() throws Exception {
        long other = api.createSubtopic(api.createTopic("Python"), null, "Dicts");
        mvc.perform(post(url(other))).andExpect(status().isNotFound());
        mvc.perform(post(url(999999L))).andExpect(status().isNotFound());
        assertThat(fakeLlm.getRequests()).isEmpty();
    }

    @Test
    void anAdminChangesThePromptAndHasASavedLessonRewrittenWithIt() throws Exception {
        write(url(subtopicId));
        mvc.perform(get(PROMPTS)).andExpect(status().isOk()).andExpect(jsonPath("$[0].key").value("SUBTOPIC_LESSON"));
        mvc.perform(put(PROMPTS + "/SUBTOPIC_LESSON").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"  Explain it with one table and one diagram.  \"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").value("Explain it with one table and one diagram."));

        fakeLlm.answerWith(request -> lesson("Better."));
        write(url(subtopicId) + "&rewrite=true")
                .andExpect(jsonPath("$.lesson.content.sections[0].text").value("Better."));
        assertThat(fakeLlm.getRequests().getLast().systemPrompt()).startsWith("Explain it with one table and one diagram.")
                .contains("Answer format");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM study_track.shared_lessons", Integer.class)).isEqualTo(1);
    }

    @Test
    void aFailedRewriteKeepsTheSavedLesson() throws Exception {
        write(url(subtopicId));
        fakeLlm.answerWith(request -> {
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "Gemini is busy");
        });
        write(url(subtopicId) + "&rewrite=true").andExpect(jsonPath("$.state").value("FAILED"))
                .andExpect(jsonPath("$.problem").value("Gemini is busy"))
                .andExpect(jsonPath("$.lesson.content.sections[0].text").value("Keys and values."));

        fakeLlm.answerWith(request -> lesson("Better."));
        write(url(subtopicId) + "&rewrite=true").andExpect(jsonPath("$.state").value("READY"))
                .andExpect(jsonPath("$.problem").doesNotExist());
    }

    @Test
    void onlyAnAdminSeesOrChangesPromptsAndRewrites() throws Exception {
        jdbc.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        mvc.perform(get(PROMPTS)).andExpect(status().isForbidden());
        mvc.perform(put(PROMPTS + "/SUBTOPIC_LESSON").contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Something else, long enough.\"}")).andExpect(status().isForbidden());
        mvc.perform(post(url(subtopicId) + "&rewrite=true")).andExpect(status().isForbidden());
        write(url(subtopicId)).andExpect(jsonPath("$.state").value("READY"));
    }

    @Test
    void anUnknownPromptOrATooShortTextIsRefused() throws Exception {
        mvc.perform(put(PROMPTS + "/OTHER").contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Something else, long enough.\"}")).andExpect(status().isNotFound());
        mvc.perform(put(PROMPTS + "/SUBTOPIC_LESSON").contentType(MediaType.APPLICATION_JSON)
                .content("{\"content\":\"Short\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void asksOnceMoreAfterAnUnusableReplyAndSavesNothingAfterTwo() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        fakeLlm.answerWith(request -> calls.incrementAndGet() == 1 ? "not json" : lesson("Fine."));
        write(url(subtopicId)).andExpect(jsonPath("$.state").value("READY"));
        assertThat(fakeLlm.getRequests().get(1).isRetry()).isTrue();

        fakeLlm.answerWith(request -> "{\"sections\":[]}");
        write(url(null)).andExpect(jsonPath("$.state").value("FAILED")).andExpect(jsonPath("$.lesson").doesNotExist());

        fakeLlm.answerWith(request -> lesson("Fine now."));
        write(url(null)).andExpect(jsonPath("$.state").value("READY")).andExpect(jsonPath("$.problem").doesNotExist());
    }

    @Test
    void saysWhenAiIsOffOrHasNoKey() throws Exception {
        fakeLlm.failClientCreation(new LlmException(LlmException.Reason.CONFIGURATION, "GROQ_API_KEY is not set"));
        mvc.perform(post(url(subtopicId))).andExpect(status().isConflict());

        jdbc.update("INSERT INTO study_track.llm_settings (user_id, provider, model, enabled) VALUES (1, 'GROQ', 'm', FALSE)");
        mvc.perform(post(url(subtopicId))).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("AI is turned off in Settings"));
    }
}
