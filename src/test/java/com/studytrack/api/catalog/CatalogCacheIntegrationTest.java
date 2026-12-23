package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Its own database: a second Spring context cannot create the tables again in the shared one.
@SpringBootTest(properties = {"app.cache.enabled=true",
        "spring.datasource.url=jdbc:h2:mem:catalog-cache;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogCacheIntegrationTest {
    @Autowired
    private MockMvc mvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void tracksAreCachedUntilAnAdminChangesOne() throws Exception {
        jdbcTemplate.update("DELETE FROM study_track.catalog_tracks");
        jdbcTemplate.update("UPDATE study_track.users SET is_admin = TRUE WHERE id = 1");
        jdbcTemplate.update("INSERT INTO study_track.catalog_tracks (name, sort_order) VALUES ('Java', 1)");
        Long trackId = jdbcTemplate.queryForObject("SELECT id FROM study_track.catalog_tracks", Long.class);

        String etag = mvc.perform(get("/api/v1/catalog/tracks")).andExpect(jsonPath("$[0].name").value("Java"))
                .andExpect(header().exists("ETag")).andReturn().getResponse().getHeader("ETag");
        mvc.perform(get("/api/v1/catalog/tracks").header("If-None-Match", etag)).andExpect(status().isNotModified());
        jdbcTemplate.update("UPDATE study_track.catalog_tracks SET name = 'Changed behind our back'");
        mvc.perform(get("/api/v1/catalog/tracks")).andExpect(jsonPath("$[0].name").value("Java"));

        mvc.perform(patch("/api/v1/admin/catalog/tracks/" + trackId).contentType(MediaType.APPLICATION_JSON)
                .content("{\"visible\":false}")).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/catalog/tracks")).andExpect(jsonPath("$.length()").value(0));
    }
}
