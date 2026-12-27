package com.studytrack.api.item;

import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.support.StudyApiClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ItemIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    private StudyApiClient api;
    private long topicId;
    private long subtopicId;

    @BeforeEach
    void resetData() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.tags");
        api = new StudyApiClient(mvc, objectMapper);
        topicId = api.createTopic("Java");
        subtopicId = api.createSubtopic(topicId, null, "Collections");
    }

    @Test
    void savedListHoldsBookmarksAndNotesAndSubtopicTreeCountsByDifficulty() throws Exception {
        long topicId = api.createTopic("Saved");
        long parent = api.createSubtopic(topicId, null, "Parent");
        long child = api.createSubtopic(topicId, parent, "Child");
        long bookmarked = api.createItem(child, "Bookmarked", "HARD", "[]");
        api.createItem(parent, "Plain", "EASY", "[]");
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/items/" + bookmarked + "/progress")
                        .contentType("application/json").content("{\"bookmarked\":true,\"status\":\"DONE\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/items/saved"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Bookmarked"))
                .andExpect(jsonPath("$.items[0].subtopicName").value("Child"))
                .andExpect(jsonPath("$.items[0].bookmarked").value(true));
        mvc.perform(get("/api/v1/topics/" + topicId + "/subtopics"))
                .andExpect(jsonPath("$[0].difficultyCounts.easy").value(1))
                .andExpect(jsonPath("$[0].difficultyCounts.easyDone").value(0))
                .andExpect(jsonPath("$[0].difficultyCounts.hard").value(1))
                .andExpect(jsonPath("$[0].difficultyCounts.hardDone").value(1));
    }

    @Test
    void aSearchFindsQuestionsAndTheirSubtopicsByAnyWordsInAnyOrder() throws Exception {
        long maps = api.createSubtopic(topicId, subtopicId, "Maps");
        long threads = api.createSubtopic(topicId, null, "Threads");
        api.createItem(maps, "How does HashMap resize?", "EASY", "[]");
        api.createItem(maps, "What is a TreeMap?", "EASY", "[]");
        api.createItem(threads, "Is HashMap safe to share?", "HARD", "[]");
        String items = "/api/v1/topics/" + topicId + "/items";

        mvc.perform(get(items).param("search", " RESIZE  hashmap ")).andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("How does HashMap resize?"));
        // The names of the subtopics count too, also of those above.
        mvc.perform(get(items).param("search", "treemap collections")).andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get(items).param("search", "hashmap").param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.totalItems").value(2)).andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.items[0].title").value("Is HashMap safe to share?"));
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items").param("includeSubtopics", "true")
                .param("search", "hashmap")).andExpect(jsonPath("$.totalItems").value(1));

        mvc.perform(get(items + "/subtopic-ids").param("search", "hashmap")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get(items + "/subtopic-ids").param("search", "hashmap").param("difficulty", "HARD"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0]").value(threads));
        mvc.perform(get(items + "/subtopic-ids").param("search", "100%")).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get(items + "/subtopic-ids").param("search", " ")).andExpect(status().isBadRequest());
    }

    @Test
    void createsItemWithDerivedColumnsAndNormalisedTags() throws Exception {
        String body = mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON).content("""
                        {"subtopicId":%d,"itemType":"QUESTION","title":"HashMap internals",
                         "questionHtml":"<p>How does a <b>HashMap</b> work?</p>",
                         "answerHtml":"<p>Buckets   and <code>hashCode</code>.</p>",
                         "tags":[" Java ","maps","java"]}
                        """.formatted(subtopicId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.topicId").value(topicId))
                .andExpect(jsonPath("$.difficulty").value("MEDIUM"))
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.tags.length()").value(2))
                .andExpect(jsonPath("$.tags[0]").value("java"))
                .andExpect(jsonPath("$.tags[1]").value("maps"))
                .andReturn().getResponse().getContentAsString();
        long itemId = api.readJson(body).get("id").asLong();

        Map<String, Object> row = jdbcTemplate.queryForMap(
                "SELECT answer_plain_text, content_hash FROM study_track.questions WHERE id = ?", itemId);
        assertEquals("Buckets and hashCode.", row.get("ANSWER_PLAIN_TEXT"));
        assertEquals(64, row.get("CONTENT_HASH").toString().length());
        assertEquals(2, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.tags", Integer.class));
    }

    @Test
    void sameQuestionWithDifferentFormattingHasSameHash() throws Exception {
        long first = api.createItem(subtopicId, "Same", "EASY", "[]");
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON).content("""
                        {"subtopicId":%d,"itemType":"QUESTION","title":"Other title","questionHtml":"<h2>SAME?</h2>"}
                        """.formatted(subtopicId)))
                .andExpect(status().isCreated());
        long other = api.createItem(subtopicId, "Different", "EASY", "[]");
        String firstHash = hashOf(first);
        assertEquals(1, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_track.questions WHERE content_hash = ? AND id <> ?", Integer.class, firstHash, first));
        assertNotEquals(firstHash, hashOf(other));
    }

    @Test
    void listsPagesFilteredByDifficultyAndTag() throws Exception {
        api.createItem(subtopicId, "One", "EASY", "[\"jvm\"]");
        api.createItem(subtopicId, "Two", "HARD", "[\"jvm\"]");
        api.createItem(subtopicId, "Three", "HARD", "[]");

        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?size=2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(2))
                .andExpect(jsonPath("$.items[0].title").value("One"))
                .andExpect(jsonPath("$.items[0].hasAnswer").value(true))
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?difficulty=HARD&tag=JVM"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Two"));
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?difficulty=IMPOSSIBLE"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?size=500"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void subtopicListCanIncludeItemsOfAllSubtopicsAtEveryDepth() throws Exception {
        long hashMap = api.createSubtopic(topicId, subtopicId, "HashMap");
        long internals = api.createSubtopic(topicId, hashMap, "Internals");
        long sibling = api.createSubtopic(topicId, null, "Streams");
        api.createItem(subtopicId, "Own question", "EASY", "[]");
        api.createItem(hashMap, "Sub question", "EASY", "[]");
        api.createItem(internals, "Deep question", "HARD", "[]");
        api.createItem(sibling, "Other subtopic", "EASY", "[]");

        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items"))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?includeSubtopics=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(3))
                .andExpect(jsonPath("$.items[0].title").value("Own question"))
                .andExpect(jsonPath("$.items[1].title").value("Sub question"))
                .andExpect(jsonPath("$.items[2].title").value("Deep question"));
        mvc.perform(get("/api/v1/subtopics/" + hashMap + "/items?includeSubtopics=true"))
                .andExpect(jsonPath("$.totalItems").value(2));
        mvc.perform(get("/api/v1/subtopics/" + subtopicId + "/items?includeSubtopics=true&difficulty=HARD"))
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].title").value("Deep question"));
        mvc.perform(get("/api/v1/subtopics/" + internals + "/items?includeSubtopics=true"))
                .andExpect(jsonPath("$.totalItems").value(1));
        mvc.perform(get("/api/v1/subtopics/901/items?includeSubtopics=true")).andExpect(status().isNotFound());
    }

    @Test
    void listsItemsOfAllSubtopicsInTheTopic() throws Exception {
        long streams = api.createSubtopic(topicId, null, "Streams");
        api.createItem(subtopicId, "List vs set", "EASY", "[\"jvm\"]");
        api.createItem(streams, "What is a stream?", "HARD", "[]");
        long otherTopic = api.createTopic("Spring");
        api.createItem(api.createSubtopic(otherTopic, null, "Beans"), "Not here", "EASY", "[]");

        mvc.perform(get("/api/v1/topics/" + topicId + "/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(2))
                .andExpect(jsonPath("$.items[0].title").value("List vs set"))
                .andExpect(jsonPath("$.items[0].subtopicId").value(subtopicId))
                .andExpect(jsonPath("$.items[1].title").value("What is a stream?"))
                .andExpect(jsonPath("$.items[1].subtopicId").value(streams));
        mvc.perform(get("/api/v1/topics/" + topicId + "/items?difficulty=HARD"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].title").value("What is a stream?"));
        mvc.perform(get("/api/v1/topics/" + topicId + "/items?status=NOT_STARTED&size=1"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/v1/topics/999999/items")).andExpect(status().isNotFound());
    }

    @Test
    void questionsStoreTheirTopicAndOwnerAndFollowAMoveToAnotherTopic() throws Exception {
        long itemId = api.createItem(subtopicId, "Where am I?", "EASY", "[]");
        assertEquals(topicId, topicOf(itemId));
        assertEquals(1L, jdbcTemplate.queryForObject("SELECT user_id FROM study_track.questions WHERE id = ?",
                Long.class, itemId));

        long otherTopic = api.createTopic("Spring");
        long otherSubtopic = api.createSubtopic(otherTopic, null, "Beans");
        mvc.perform(put("/api/v1/items/" + itemId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subtopicId\":" + otherSubtopic + ",\"itemType\":\"NOTE\",\"title\":\"Where am I?\"}"))
                .andExpect(status().isOk());

        assertEquals(otherTopic, topicOf(itemId));
        mvc.perform(get("/api/v1/topics/" + topicId + "/items")).andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/topics/" + otherTopic + "/items")).andExpect(jsonPath("$.totalItems").value(1));
    }

    private long topicOf(long itemId) {
        return jdbcTemplate.queryForObject("SELECT topic_id FROM study_track.questions WHERE id = ?", Long.class, itemId);
    }

    @Test
    void getReturnsPreviousAndNextInSubtopicOrder() throws Exception {
        long first = api.createItem(subtopicId, "First", "EASY", "[]");
        long second = api.createItem(subtopicId, "Second", "EASY", "[]");
        long third = api.createItem(subtopicId, "Third", "EASY", "[]");

        mvc.perform(get("/api/v1/items/" + second))
                .andExpect(jsonPath("$.previousItemId").value(first))
                .andExpect(jsonPath("$.nextItemId").value(third));
        mvc.perform(get("/api/v1/items/" + first)).andExpect(jsonPath("$.previousItemId").doesNotExist());
    }

    @Test
    void replaceMovesItemToAnotherSubtopicAndReplacesTags() throws Exception {
        long itemId = api.createItem(subtopicId, "Movable", "EASY", "[\"old\"]");
        long otherSubtopic = api.createSubtopic(topicId, null, "Streams");
        api.createItem(otherSubtopic, "Existing", "EASY", "[]");

        mvc.perform(put("/api/v1/items/" + itemId).contentType(MediaType.APPLICATION_JSON).content("""
                        {"subtopicId":%d,"itemType":"NOTE","title":"Moved","notesHtml":"<p>n</p>","tags":["new"]}
                        """.formatted(otherSubtopic)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtopicId").value(otherSubtopic))
                .andExpect(jsonPath("$.itemType").value("NOTE"))
                .andExpect(jsonPath("$.answerHtml").doesNotExist())
                .andExpect(jsonPath("$.sortOrder").value(1))
                .andExpect(jsonPath("$.tags[0]").value("new"))
                .andExpect(jsonPath("$.previousItemId").exists());
    }

    @Test
    void rejectsMissingTypeAndUnknownSubtopic() throws Exception {
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subtopicId\":" + subtopicId + ",\"title\":\"No type\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.itemType").exists());
        mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subtopicId\":999999,\"itemType\":\"NOTE\",\"title\":\"Orphan\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void deletesItemAndHidesOtherUsersItems() throws Exception {
        long itemId = api.createItem(subtopicId, "Doomed", "EASY", "[\"x\"]");
        mvc.perform(delete("/api/v1/items/" + itemId)).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/items/" + itemId)).andExpect(status().isNotFound());

        jdbcTemplate.update("MERGE INTO study_track.users (id, display_name, email) KEY (id) VALUES (2, 'Other', 'other@example.test')");
        jdbcTemplate.update("INSERT INTO study_track.topics (id, user_id, name) VALUES (901, 2, 'Theirs')");
        jdbcTemplate.update("INSERT INTO study_track.subtopics (id, topic_id, name) VALUES (901, 901, 'Theirs')");
        jdbcTemplate.update("INSERT INTO study_track.questions (id, subtopic_id, topic_id, user_id, question_type, title) VALUES (901, 901, 901, 2, 'NOTE', 'Theirs')");
        mvc.perform(get("/api/v1/items/901")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/subtopics/901/items")).andExpect(status().isNotFound());
    }

    private String hashOf(long itemId) {
        return jdbcTemplate.queryForObject("SELECT content_hash FROM study_track.questions WHERE id = ?", String.class, itemId);
    }

    @Test
    void duplicateCheckFindsSameQuestionInTheTopicButNotTheItemItself() throws Exception {
        long otherSubtopic = api.createSubtopic(topicId, null, "Maps");
        String created = mvc.perform(post("/api/v1/items").contentType(MediaType.APPLICATION_JSON).content("""
                        {"subtopicId":%d,"itemType":"QUESTION","title":"HashMap","questionHtml":"<p>How does a HashMap work?</p>"}
                        """.formatted(otherSubtopic)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long existing = api.readJson(created).get("id").asLong();
        long otherTopicSubtopic = api.createSubtopic(api.createTopic("Python"), null, "Dicts");

        String check = """
                {"subtopicId":%d,"title":"Another title","questionHtml":"<h2>how does a   <b>hashmap</b> WORK?</h2>"%s}
                """;
        mvc.perform(post("/api/v1/items/duplicate-check").contentType(MediaType.APPLICATION_JSON)
                        .content(check.formatted(subtopicId, "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(existing))
                .andExpect(jsonPath("$[0].title").value("HashMap"))
                .andExpect(jsonPath("$[0].subtopicName").value("Maps"));
        mvc.perform(post("/api/v1/items/duplicate-check").contentType(MediaType.APPLICATION_JSON)
                        .content(check.formatted(subtopicId, ",\"itemId\":" + existing)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/v1/items/duplicate-check").contentType(MediaType.APPLICATION_JSON)
                        .content(check.formatted(otherTopicSubtopic, "")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(post("/api/v1/items/duplicate-check").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"subtopicId\":%d,\"title\":\" \"}".formatted(subtopicId)))
                .andExpect(status().isBadRequest());
    }
}
