package com.studytrack.api.catalog;

import com.studytrack.api.llm.FakeLlmClientFactory;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogRoleIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private FakeLlmClientFactory fakeLlm;

    @BeforeEach
    void resetData() {
        jdbcTemplate.update("DELETE FROM study_track.topics");
        jdbcTemplate.update("DELETE FROM study_track.catalog_tracks");
        jdbcTemplate.update("DELETE FROM study_track.llm_settings");
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbcTemplate.update("INSERT INTO study_track.catalog_tracks (name) VALUES ('Java Developer')");
        fakeLlm.reset();
    }

    @Test
    void suggestionsLeaveOutRolesTheCatalogHas() throws Exception {
        fakeLlm.answerWith(request -> """
                {"roles":[{"name":"java developer","description":"x"},{"name":"Data Scientist","description":"Models data."},
                 {"name":"data scientist","description":"again"}]}""");

        mvc.perform(post("/api/v1/admin/catalog/roles/suggestions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Data Scientist"));
    }

    @Test
    void anAddedRoleWaitsForApprovalWithItsTopicsAndSubtopics() throws Exception {
        fakeLlm.answerWith(request -> """
                {"topics":[{"name":"Statistics","subtopics":["Probability","probability"," "]},
                 {"name":"Empty","subtopics":[]}]}""");

        add("Data Scientist").andExpect(status().isCreated())
                .andExpect(jsonPath("$.topics").value(1))
                .andExpect(jsonPath("$.subtopics").value(1));

        mvc.perform(get("/api/v1/admin/catalog/visibility"))
                .andExpect(jsonPath("$[1].name").value("Data Scientist"))
                .andExpect(jsonPath("$[1].visible").value(false))
                .andExpect(jsonPath("$[1].topics[0].visible").value(true));
        add("data scientist").andExpect(status().isConflict());
    }

    @Test
    void nothingIsSavedWhenTheAnswerHasNoTopicsOrTheUserIsNotAnAdmin() throws Exception {
        fakeLlm.answerWith(request -> "{\"topics\":[]}");
        add("Data Scientist").andExpect(status().isFailedDependency());

        jdbcTemplate.update("UPDATE study_track.users SET is_admin = FALSE WHERE id = 1");
        add("Data Scientist").andExpect(status().isForbidden());

        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.catalog_tracks", Integer.class));
    }

    private org.springframework.test.web.servlet.ResultActions add(String name) throws Exception {
        return mvc.perform(post("/api/v1/admin/catalog/roles").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"" + name + "\"}"));
    }
}
