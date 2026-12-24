package com.studytrack.api.catalog;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Its own database and context, because seeding is off in the other tests. */
@SpringBootTest(properties = {"app.catalog.seed-on-startup=true",
        "spring.datasource.url=jdbc:h2:mem:catalog-seeder;MODE=PostgreSQL;DB_CLOSE_DELAY=-1"})
@ActiveProfiles("test")
class CatalogSeederTest {
    @Autowired
    private CatalogSeeder catalogSeeder;
    @Autowired
    private JdbcTemplate jdbc;

    private int count(String sql) {
        return jdbc.queryForObject(sql, Integer.class);
    }

    @Test
    void aNewRoleWaitsForApprovalAndItsQuestionsArePublished() throws Exception {
        String tracks = "SELECT COUNT(*) FROM study_track.catalog_tracks";
        String drafts = "SELECT COUNT(*) FROM study_track.catalog_questions WHERE status = 'DRAFT'";
        String hidden = "SELECT COUNT(*) FROM study_track.catalog_tracks WHERE NOT visible";
        int allTracks = count(tracks);
        assertThat(count(drafts)).isZero();
        assertThat(count(hidden)).isZero();

        Long scrum = jdbc.queryForObject(
                "SELECT id FROM study_track.catalog_tracks WHERE name = 'Scrum Master'", Long.class);
        jdbc.update("DELETE FROM study_track.catalog_tracks WHERE id = ?", scrum);
        jdbc.update("UPDATE study_track.catalog_tracks SET visible = FALSE WHERE name = 'Product Owner'");
        catalogSeeder.run(new DefaultApplicationArguments());

        assertThat(count(tracks)).isEqualTo(allTracks);
        assertThat(count(drafts)).isZero();
        // Product Owner, hidden by hand, and Scrum Master, which is new again.
        assertThat(count(hidden)).isEqualTo(2);
    }
}
