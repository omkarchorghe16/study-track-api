package com.studytrack.api.catalog;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogIntegrationTest {
    private static final String CATALOG_CSV = """
            track,topic,subtopic_path
            Full-Stack Java Developer,Core Java,Collections > HashMap
            Full-Stack Java Developer,Core Java,Collections > TreeMap
            Full-Stack Java Developer,Core Java,Multithreading
            Full-Stack Java Developer,Spring Boot,
            Python Developer,Python Core,Generators
            ,Orphan topic,Subtopic
            """;

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private CatalogImportService catalogImportService;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.catalog_tracks");
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbcTemplate.update("DELETE FROM study_track.users WHERE id <> 1");
    }

    /** All test classes share one database, and they run in any order. */
    @AfterEach
    void makeTheUserAdminAgain() {
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
    }

    @Test
    void hiddenTracksAndTopicsLeaveTheCatalogButStayOnTheAdminList() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isOk());
        Long trackId = jdbcTemplate.queryForObject(
                "SELECT id FROM study_track.catalog_tracks WHERE name = 'Python Developer'", Long.class);
        Long topicId = jdbcTemplate.queryForObject(
                "SELECT id FROM study_track.catalog_topics WHERE name = 'Core Java'", Long.class);

        hide("/api/v1/admin/catalog/tracks/" + trackId);
        hide("/api/v1/admin/catalog/topics/" + topicId);

        mvc.perform(get("/api/v1/catalog/tracks"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].topicCount").value(1));
        mvc.perform(get("/api/v1/catalog/topics/" + topicId + "/subtopics")).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/catalog/topics/" + topicId + "/enroll")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/catalog/tracks/" + trackId + "/topics")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/admin/catalog/visibility")).andExpect(jsonPath("$.length()").value(2));

        jdbcTemplate.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        mvc.perform(get("/api/v1/admin/catalog/visibility")).andExpect(status().isForbidden());
    }

    private void hide(String path) throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch(path)
                        .contentType("application/json").content("{\"visible\":false}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void adminImportAddsTracksTopicsAndSubtopicsAndReportsBadRows() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rowsRead").value(6))
                .andExpect(jsonPath("$.tracksAdded").value(2))
                .andExpect(jsonPath("$.topicsAdded").value(3))
                .andExpect(jsonPath("$.subtopicsAdded").value(5))
                .andExpect(jsonPath("$.questionsAdded").value(0))
                .andExpect(jsonPath("$.rejectedRowCount").value(1))
                .andExpect(jsonPath("$.rejectedRows[0]").value("Line 7: needs a track and a topic"));

        mvc.perform(get("/api/v1/catalog/tracks"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Full-Stack Java Developer"))
                .andExpect(jsonPath("$[0].topicCount").value(2))
                .andExpect(jsonPath("$[1].name").value("Python Developer"));
    }

    @Test
    void importingTheSameFileAgainAddsNothingAndMatchesNamesIgnoringCase() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isOk());

        mvc.perform(importRequest(CATALOG_CSV.replace("Core Java", "core java")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tracksAdded").value(0))
                .andExpect(jsonPath("$.topicsAdded").value(0))
                .andExpect(jsonPath("$.subtopicsAdded").value(0));
    }

    @Test
    void nonAdminCannotImport() throws Exception {
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");

        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isForbidden());
        mvc.perform(get("/api/v1/users/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.admin").value(false));
    }

    @Test
    void unreadableCsvIsABadRequest() throws Exception {
        mvc.perform(importRequest("Java,\"Core Java,Collections\n")).andExpect(status().isBadRequest());
    }

    @Test
    void browsesTopicsAndSubtopicTreeInCsvOrder() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isOk());
        long trackId = readTrackId("Full-Stack Java Developer");

        String topicsBody = mvc.perform(get("/api/v1/catalog/tracks/" + trackId + "/topics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Core Java"))
                .andExpect(jsonPath("$[0].subtopicCount").value(4))
                .andExpect(jsonPath("$[1].name").value("Spring Boot"))
                .andExpect(jsonPath("$[1].subtopicCount").value(0))
                .andReturn().getResponse().getContentAsString();
        long coreJavaId = objectMapper.readTree(topicsBody).get(0).get("id").asLong();

        mvc.perform(get("/api/v1/catalog/topics/" + coreJavaId + "/subtopics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Collections"))
                .andExpect(jsonPath("$[0].children[0].name").value("HashMap"))
                .andExpect(jsonPath("$[0].children[1].name").value("TreeMap"))
                .andExpect(jsonPath("$[1].name").value("Multithreading"))
                .andExpect(jsonPath("$[1].children.length()").value(0));
        mvc.perform(get("/api/v1/catalog/tracks/999999/topics")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/catalog/topics/999999/subtopics")).andExpect(status().isNotFound());
    }

    @Test
    void enrollCopiesTheTopicWithItsSubtopicTreeAndCannotBeRepeated() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isOk());
        long coreJavaId = readCoreJavaId();

        String body = mvc.perform(post("/api/v1/catalog/topics/" + coreJavaId + "/enroll"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.startsWith("/api/v1/topics/")))
                .andExpect(jsonPath("$.name").value("Core Java"))
                .andExpect(jsonPath("$.subtopicCount").value(4))
                .andReturn().getResponse().getContentAsString();
        long topicId = objectMapper.readTree(body).get("id").asLong();

        mvc.perform(get("/api/v1/topics/" + topicId + "/subtopics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Collections"))
                .andExpect(jsonPath("$[0].children[1].name").value("TreeMap"))
                .andExpect(jsonPath("$[1].name").value("Multithreading"));
        mvc.perform(get("/api/v1/catalog/tracks/" + readTrackId("Full-Stack Java Developer") + "/topics"))
                .andExpect(jsonPath("$[0].copiedTopicId").value(topicId))
                .andExpect(jsonPath("$[1].copiedTopicId").doesNotExist());
        mvc.perform(post("/api/v1/catalog/topics/" + coreJavaId + "/enroll")).andExpect(status().isConflict());
    }

    @Test
    void enrollIsRefusedWhenTheUserHasATopicWithTheSameName() throws Exception {
        mvc.perform(importRequest(CATALOG_CSV)).andExpect(status().isOk());
        mvc.perform(post("/api/v1/topics").contentType("application/json").content("{\"name\":\"Core Java\"}"))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/v1/catalog/topics/" + readCoreJavaId() + "/enroll"))
                .andExpect(status().isConflict());
    }

    @Test
    void twoRolesHaveTheirOwnTopicOfOneNameAndBothCanBeAdded() throws Exception {
        String csv = "track,topic,subtopic_path\nBackend,Testing,Unit\nFrontend,Testing,Components\n";
        mvc.perform(importRequest(csv)).andExpect(status().isOk());
        List<Long> ids = jdbcTemplate.queryForList(
                "SELECT id FROM study_track.catalog_topics WHERE name = 'Testing' ORDER BY id", Long.class);

        mvc.perform(post("/api/v1/catalog/topics/" + ids.get(0) + "/enroll"))
                .andExpect(jsonPath("$.name").value("Testing"));
        mvc.perform(post("/api/v1/catalog/topics/" + ids.get(1) + "/enroll"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Testing (Frontend)"));
    }

    @Test
    void questionRowsAreImportedOnceAndRejectedWhenIncomplete() throws Exception {
        String csv = """
                track,topic,subtopic_path,question,answer,difficulty
                Java,Core Java,Collections > HashMap,What is a HashMap?,A hash table.,easy
                Java,Core Java,Collections > HashMap,  what   is a hashmap?,Duplicate with other spacing.,EASY
                Java,Core Java,Collections,Needs no path check?,Has a path.,
                Java,Core Java,,Question without a subtopic?,No path.,EASY
                Java,Core Java,Collections,Bad level?,Answer.,IMPOSSIBLE
                """;

        mvc.perform(importRequest(csv))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questionsAdded").value(2))
                .andExpect(jsonPath("$.rejectedRowCount").value(2))
                .andExpect(jsonPath("$.rejectedRows[0]").value("Line 5: a question needs a subtopic_path"))
                .andExpect(jsonPath("$.rejectedRows[1]").value("Line 6: difficulty must be EASY, MEDIUM or HARD"));
        mvc.perform(importRequest(csv))
                .andExpect(jsonPath("$.questionsAdded").value(0));
    }

    @Test
    void enrollCopiesStarterQuestionsAsCatalogItemsWithFormattedHtml() throws Exception {
        String csv = """
                track,topic,subtopic_path,question,answer,difficulty
                Java,Core Java,Collections > HashMap,How does a HashMap work?,"It uses `hashCode`.

                - buckets
                - trees",MEDIUM
                Java,Core Java,Multithreading,What is a deadlock?,Threads wait for each other.,HARD
                """;
        mvc.perform(importRequest(csv)).andExpect(status().isOk());
        String topicsBody = mvc.perform(get("/api/v1/catalog/tracks/" + readTrackId("Java") + "/topics"))
                .andExpect(jsonPath("$[0].questionCount").value(2))
                .andReturn().getResponse().getContentAsString();
        long coreJavaId = objectMapper.readTree(topicsBody).get(0).get("id").asLong();

        String body = mvc.perform(post("/api/v1/catalog/topics/" + coreJavaId + "/enroll"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemCount").value(2))
                .andReturn().getResponse().getContentAsString();
        long topicId = objectMapper.readTree(body).get("id").asLong();

        assertEquals(2, jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM study_track.questions WHERE topic_id = ? AND source = 'CATALOG'",
                Integer.class, topicId));
        String answerHtml = jdbcTemplate.queryForObject("""
                SELECT q.answer_html FROM study_track.questions q WHERE q.topic_id = ? AND q.difficulty = 'MEDIUM'
                """, String.class, topicId);
        assertTrue(answerHtml.contains("<code>hashCode</code>") && answerHtml.contains("<li>buckets</li>"), answerHtml);
        assertEquals("HashMap", jdbcTemplate.queryForObject("""
                SELECT t.name FROM study_track.questions q JOIN study_track.subtopics t ON t.id = q.subtopic_id
                WHERE q.topic_id = ? AND q.difficulty = 'MEDIUM'
                """, String.class, topicId));
    }

    @Test
    void findsQuestionsByWordsInAnyOrderOnePageAtATime() throws Exception {
        mvc.perform(importRequest("Searched role,Searched topic,Zebra part,How does a walrus sleep?,On ice."))
                .andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/catalog/questions").param("search", "walrus zebra SEARCHED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalItems").value(1))
                .andExpect(jsonPath("$.items[0].path").value("Zebra part"))
                .andExpect(jsonPath("$.items[0].question").value("How does a walrus sleep?"));
        mvc.perform(get("/api/v1/admin/catalog/questions").param("search", "walrus giraffe"))
                .andExpect(jsonPath("$.totalItems").value(0));
        mvc.perform(get("/api/v1/admin/catalog/questions").param("search", "walrus").param("page", "1"))
                .andExpect(jsonPath("$.items").isEmpty());
        mvc.perform(get("/api/v1/admin/catalog/questions")).andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void listsEverySubtopicWithItsPathAndQuestions() throws Exception {
        mvc.perform(importRequest("Listed role,Listed topic,Outer > Inner,What is it?,A test.")).andExpect(status().isOk());

        mvc.perform(get("/api/v1/admin/catalog/subtopics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.role == 'Listed role' && @.path == 'Outer')].leaf").value(false))
                .andExpect(jsonPath("$[?(@.role == 'Listed role' && @.path == 'Outer › Inner')].questions").value(1));
    }

    @Test
    void anAdminUploadShowsWhatItAddsAndWhatItNames() throws Exception {
        mvc.perform(importRequest("Upload role,Upload topic,Basics,What is it?,A test.")).andExpect(status().isOk());
        String hidden = "SELECT COUNT(*) FROM study_track.catalog_tracks WHERE name = 'Upload role' AND NOT visible";
        assertEquals(0, jdbcTemplate.queryForObject(hidden, Integer.class));

        jdbcTemplate.update("UPDATE study_track.catalog_tracks SET visible = FALSE WHERE name = 'Upload role'");
        mvc.perform(importRequest("upload role,Upload topic,Basics,,")).andExpect(status().isOk());
        assertEquals(0, jdbcTemplate.queryForObject(hidden, Integer.class));
    }

    @Test
    void servesACsvTemplate() throws Exception {
        mvc.perform(get("/api/v1/catalog/template.csv"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("catalog-template.csv")))
                .andExpect(content().string(org.hamcrest.Matchers.startsWith("track,topic,subtopic_path")))
                .andDo(result -> mvc.perform(importRequest(result.getResponse().getContentAsString()))
                        .andExpect(jsonPath("$.rejectedRowCount").value(0))
                        .andExpect(jsonPath("$.questionsAdded").value(3)));
    }

    @Test
    void shippedSeedFilesImportWithoutRejectedRowsAndQuestionsStayUnderExistingSubtopics() throws IOException {
        Resource[] seedFiles = new PathMatchingResourcePatternResolver().getResources("classpath:catalog/*.csv");
        List<Resource> sortedFiles = Arrays.stream(seedFiles).sorted(Comparator.comparing(Resource::getFilename)).toList();
        int subtopicFiles = 0;
        int questionsAdded = 0;
        for (Resource seedFile : sortedFiles) {
            CatalogImportResponse result = catalogImportService.importCatalogCsv(seedFile.getContentAsByteArray());
            assertEquals(0, result.rejectedRowCount(), seedFile.getFilename() + ": " + result.rejectedRows());
            if (seedFile.getFilename().endsWith("-questions.csv")) {
                assertEquals(0, result.subtopicsAdded() + result.topicsAdded() + result.tracksAdded(),
                        seedFile.getFilename() + " refers to a track, topic or subtopic the subtopic files lack");
                assertTrue(result.questionsAdded() > 0, seedFile.getFilename());
                questionsAdded += result.questionsAdded();
            } else {
                assertEquals(1, result.tracksAdded(), seedFile.getFilename());
                subtopicFiles++;
            }
        }
        assertTrue(subtopicFiles >= 7);
        assertTrue(questionsAdded >= 100);
    }

    private org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder importRequest(String csv) {
        return multipart("/api/v1/admin/catalog/import")
                .file(new MockMultipartFile("file", "catalog.csv", "text/csv", csv.getBytes(StandardCharsets.UTF_8)));
    }

    private long readTrackId(String name) throws Exception {
        String body = mvc.perform(get("/api/v1/catalog/tracks")).andReturn().getResponse().getContentAsString();
        for (JsonNode track : objectMapper.readTree(body)) {
            if (track.get("name").asText().equals(name)) {
                return track.get("id").asLong();
            }
        }
        throw new AssertionError("No track " + name);
    }

    private long readCoreJavaId() throws Exception {
        String body = mvc.perform(get("/api/v1/catalog/tracks/" + readTrackId("Full-Stack Java Developer") + "/topics"))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get(0).get("id").asLong();
    }
}
