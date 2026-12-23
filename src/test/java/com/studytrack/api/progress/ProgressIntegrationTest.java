package com.studytrack.api.progress;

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
import org.springframework.test.web.servlet.ResultActions;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
class ProgressIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private StudyApiClient api;
    private long topicId;
    private long subtopicId;
    private long childId;
    private long firstItemId;
    private long secondItemId;
    private long childItemId;

    @BeforeEach
    void resetData() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.tags");
        jdbcTemplate.update("INSERT INTO study_track.users (id, display_name, email) SELECT 2, 'Other', 'other@study-track.local' "
                + "WHERE NOT EXISTS (SELECT 1 FROM study_track.users WHERE id = 2)");
        api = new StudyApiClient(mvc, objectMapper);
        topicId = api.createTopic("Java");
        subtopicId = api.createSubtopic(topicId, null, "Collections");
        childId = api.createSubtopic(topicId, subtopicId, "Maps");
        firstItemId = api.createItem(subtopicId, "List vs Set", "EASY", "[]");
        secondItemId = api.createItem(subtopicId, "ArrayList growth", "MEDIUM", "[]");
        childItemId = api.createItem(childId, "HashMap internals", "HARD", "[]");
    }

    @Test
    void newItemsAreNotStarted() throws Exception {
        mvc.perform(get("/api/v1/items/{id}", firstItemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progress.status").value("NOT_STARTED"))
                .andExpect(jsonPath("$.progress.reviewCount").value(0))
                .andExpect(jsonPath("$.progress.bookmarked").value(false));
    }

    @Test
    void updatesStatusConfidenceAndBookmarkPartially() throws Exception {
        patchProgress(firstItemId, "{\"status\":\"LEARNING\",\"confidence\":4}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LEARNING"))
                .andExpect(jsonPath("$.confidence").value(4));
        patchProgress(firstItemId, "{\"bookmarked\":true}")
                .andExpect(jsonPath("$.status").value("LEARNING"))
                .andExpect(jsonPath("$.confidence").value(4))
                .andExpect(jsonPath("$.bookmarked").value(true));
        patchProgress(firstItemId, "{\"confidence\":0}")
                .andExpect(jsonPath("$.confidence").doesNotExist());
        patchProgress(firstItemId, "{\"confidence\":6}").andExpect(status().isBadRequest());
        patchProgress(firstItemId, "{\"status\":\"FINISHED\"}").andExpect(status().isBadRequest());
        patchProgress(99_999, "{\"status\":\"DONE\"}").andExpect(status().isNotFound());
    }

    @Test
    void filtersSubtopicItemsByStatus() throws Exception {
        patchProgress(firstItemId, "{\"status\":\"DONE\"}").andExpect(status().isOk());
        mvc.perform(get("/api/v1/subtopics/{id}/items", subtopicId).param("status", "DONE"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(firstItemId))
                .andExpect(jsonPath("$.items[0].status").value("DONE"));
        mvc.perform(get("/api/v1/subtopics/{id}/items", subtopicId).param("status", "NOT_STARTED"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].id").value(secondItemId))
                .andExpect(jsonPath("$.items[0].status").value("NOT_STARTED"));
        patchProgress(secondItemId, "{\"bookmarked\":true}").andExpect(status().isOk());
        mvc.perform(get("/api/v1/subtopics/{id}/items", subtopicId).param("status", "NOT_STARTED"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].bookmarked").value(true));
        mvc.perform(get("/api/v1/subtopics/{id}/items", subtopicId).param("status", "LEARNING"))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void subtopicTreeAndTopicShowProgress() throws Exception {
        patchProgress(firstItemId, "{\"status\":\"DONE\"}");
        patchProgress(childItemId, "{\"status\":\"DONE\"}");
        patchProgress(secondItemId, "{\"status\":\"LEARNING\"}");
        mvc.perform(post("/api/v1/subtopics/{id}/complete", subtopicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(true))
                .andExpect(jsonPath("$.completedAt").exists());
        mvc.perform(get("/api/v1/topics/{id}/subtopics", topicId))
                .andExpect(jsonPath("$[0].doneCount").value(1))
                .andExpect(jsonPath("$[0].totalDoneCount").value(2))
                .andExpect(jsonPath("$[0].totalItemCount").value(3))
                .andExpect(jsonPath("$[0].percentDone").value(66))
                .andExpect(jsonPath("$[0].completed").value(true))
                .andExpect(jsonPath("$[0].allItemsDone").value(false))
                .andExpect(jsonPath("$[0].children[0].percentDone").value(100))
                .andExpect(jsonPath("$[0].children[0].allItemsDone").value(true))
                .andExpect(jsonPath("$[0].children[0].completed").value(false));
        mvc.perform(get("/api/v1/topics/{id}", topicId))
                .andExpect(jsonPath("$.doneItemCount").value(2))
                .andExpect(jsonPath("$.learningItemCount").value(1))
                .andExpect(jsonPath("$.percentDone").value(66))
                .andExpect(jsonPath("$.completedSubtopicCount").value(1));
        mvc.perform(delete("/api/v1/subtopics/{id}/complete", subtopicId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.completed").value(false));
        mvc.perform(get("/api/v1/topics/{id}/subtopics", topicId))
                .andExpect(jsonPath("$[0].completed").value(false));
    }

    @Test
    void reviewsScheduleTheNextReviewAndThirdSuccessMakesDone() throws Exception {
        JsonNode first = review(firstItemId, "GOOD");
        assertEquals(3, first.get("intervalDays").asLong());
        assertEquals("LEARNING", first.get("progress").get("status").asText());
        Instant reviewedAt = Instant.parse(first.get("reviewedAt").asText());
        assertEquals(reviewedAt.plus(Duration.ofDays(3)), Instant.parse(first.get("progress").get("nextReviewAt").asText()));
        assertEquals("LEARNING", review(firstItemId, "EASY").get("progress").get("status").asText());
        JsonNode third = review(firstItemId, "GOOD");
        assertEquals("DONE", third.get("progress").get("status").asText());
        assertEquals(3, third.get("progress").get("reviewCount").asInt());
        // 3 days, then EASY gives 10 and raises the ease to 2.65, so GOOD gives 10 x 2.65.
        assertEquals(27, third.get("intervalDays").asLong());
        JsonNode again = review(firstItemId, "AGAIN");
        assertEquals("LEARNING", again.get("progress").get("status").asText());
        assertEquals(1, again.get("intervalDays").asLong());
        assertEquals(4, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.flashcard_reviews WHERE question_id = ?",
                Integer.class, firstItemId));

        mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":" + firstItemId + ",\"result\":\"MAYBE\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON).content("{\"result\":\"GOOD\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dueListHasOverdueFirstThenNewItemsAndSkipsFutureAndDone() throws Exception {
        review(firstItemId, "GOOD");
        jdbcTemplate.update("UPDATE study_track.question_progress SET next_review_at = ? WHERE question_id = ?",
                Timestamp.from(Instant.now().minus(Duration.ofDays(2))), firstItemId);
        review(secondItemId, "EASY");
        patchProgress(childItemId, "{\"status\":\"DONE\"}");
        long newItemId = api.createItem(childId, "TreeMap", "MEDIUM", "[]");

        mvc.perform(get("/api/v1/reviews/due").param("topicId", String.valueOf(topicId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dueCount").value(1))
                .andExpect(jsonPath("$.newCount").value(1))
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].id").value(firstItemId))
                .andExpect(jsonPath("$.items[0].subtopicName").value("Collections"))
                .andExpect(jsonPath("$.items[0].answerHtml").exists())
                .andExpect(jsonPath("$.items[1].id").value(newItemId))
                .andExpect(jsonPath("$.items[1].status").value("NOT_STARTED"));
        mvc.perform(get("/api/v1/reviews/due").param("topicId", String.valueOf(topicId)).param("limit", "1"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.dueCount").value(1));
        mvc.perform(get("/api/v1/reviews/due").param("topicId", "99999")).andExpect(status().isNotFound());
    }

    @Test
    void savesAndReadsTheResumePoint() throws Exception {
        mvc.perform(get("/api/v1/sessions/resume")).andExpect(status().isNoContent());
        saveSession("{\"topicId\":" + topicId + ",\"itemId\":" + childItemId + "}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtopicId").value(childId))
                .andExpect(jsonPath("$.subtopicName").value("Maps"))
                .andExpect(jsonPath("$.itemTitle").value("HashMap internals"));
        long otherTopicId = api.createTopic("Spring");
        long otherSubtopicId = api.createSubtopic(otherTopicId, null, "Beans");
        saveSession("{\"topicId\":" + otherTopicId + ",\"subtopicId\":" + otherSubtopicId + "}").andExpect(status().isOk());

        mvc.perform(get("/api/v1/sessions/resume"))
                .andExpect(jsonPath("$.topicName").value("Spring"))
                .andExpect(jsonPath("$.itemId").doesNotExist());
        mvc.perform(get("/api/v1/sessions/resume").param("topicId", String.valueOf(topicId)))
                .andExpect(jsonPath("$.itemId").value(childItemId));

        mvc.perform(delete("/api/v1/items/{id}", childItemId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/sessions/resume").param("topicId", String.valueOf(topicId)))
                .andExpect(jsonPath("$.subtopicId").value(childId))
                .andExpect(jsonPath("$.itemId").doesNotExist());

        saveSession("{\"topicId\":" + topicId + ",\"subtopicId\":" + otherSubtopicId + "}")
                .andExpect(status().isBadRequest());
        saveSession("{\"topicId\":" + topicId + ",\"subtopicId\":" + childId + ",\"itemId\":" + firstItemId + "}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void otherUsersRecordsAreNotFound() throws Exception {
        jdbcTemplate.update("INSERT INTO study_track.topics (id, user_id, name) VALUES (9001, 2, 'Theirs')");
        jdbcTemplate.update("INSERT INTO study_track.subtopics (id, topic_id, name) VALUES (9001, 9001, 'Their subtopic')");
        jdbcTemplate.update("INSERT INTO study_track.questions (id, subtopic_id, topic_id, user_id, question_type, title) VALUES (9001, 9001, 9001, 2, 'NOTE', 'Theirs')");
        patchProgress(9001, "{\"status\":\"DONE\"}").andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/subtopics/9001/complete")).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON)
                .content("{\"itemId\":9001,\"result\":\"GOOD\"}")).andExpect(status().isNotFound());
        saveSession("{\"topicId\":9001}").andExpect(status().isNotFound());
    }

    @Test
    void statsOverviewSumsProgressAndCountsTodaysReviews() throws Exception {
        patchProgress(childItemId, "{\"status\":\"DONE\"}");
        review(firstItemId, "AGAIN");
        review(firstItemId, "HARD");
        String body = mvc.perform(get("/api/v1/stats/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.doneItems").value(1))
                .andExpect(jsonPath("$.learningItems").value(1))
                .andExpect(jsonPath("$.notStartedItems").value(1))
                .andExpect(jsonPath("$.percentDone").value(33))
                .andExpect(jsonPath("$.totalSubtopics").value(2))
                .andExpect(jsonPath("$.reviewsToday").value(2))
                .andExpect(jsonPath("$.currentStreakDays").value(1))
                .andExpect(jsonPath("$.newItems").value(1))
                .andExpect(jsonPath("$.topics[0].name").value("Java"))
                .andExpect(jsonPath("$.topics[0].newCount").value(1))
                .andExpect(jsonPath("$.reviewsPerDay.length()").value(30))
                .andReturn().getResponse().getContentAsString();
        JsonNode days = objectMapper.readTree(body).get("reviewsPerDay");
        assertEquals(2, days.get(29).get("reviewCount").asLong());
        assertTrue(days.get(0).get("date").asText().compareTo(days.get(29).get("date").asText()) < 0);
    }

    private ResultActions patchProgress(long itemId, String json) throws Exception {
        return mvc.perform(patch("/api/v1/items/{id}/progress", itemId)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions saveSession(String json) throws Exception {
        return mvc.perform(put("/api/v1/sessions").contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private JsonNode review(long itemId, String result) throws Exception {
        String body = mvc.perform(post("/api/v1/reviews").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"itemId\":" + itemId + ",\"result\":\"" + result + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }
}
