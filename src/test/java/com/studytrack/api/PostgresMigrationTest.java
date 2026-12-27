package com.studytrack.api;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.sql.Connection;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Starts the application the way production does (Flyway migrates, Hibernate only validates) on a throwaway
 * PostgreSQL 16, so a migration or entity that H2 accepts and PostgreSQL does not fails here. Skipped without Docker.
 */
@Tag("postgres")
@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class PostgresMigrationTest {
    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:16-alpine");

    private static final String COLUMNS = "SELECT LOWER(table_name) || '.' || LOWER(column_name) "
            + "FROM information_schema.columns WHERE LOWER(table_schema) = 'study_track'";

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void everyMigrationIsApplied() throws Exception {
        int files = new PathMatchingResourcePatternResolver()
                .getResources("classpath:db/migration/V*.sql").length;
        Integer applied = jdbc.queryForObject(
                "SELECT COUNT(*) FROM flyway_schema_history WHERE success AND version IS NOT NULL", Integer.class);
        assertThat(applied).isEqualTo(files);
    }

    @Test
    void theShippedLessonPromptIsReplacedByTheDeeperOne() {
        assertThat(jdbc.queryForObject("SELECT content FROM study_track.ai_prompts WHERE prompt_key = 'SUBTOPIC_LESSON'",
                String.class)).contains("Level 4: Architect");
    }

    @Test
    void theH2TestSchemaHasTheSameColumnsAsTheMigrations() throws Exception {
        DriverManagerDataSource h2 = new DriverManagerDataSource(
                "jdbc:h2:mem:schema-parity;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "sa", "");
        try (Connection connection = h2.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("test-schema.sql"));
        }
        Set<String> migrated = new TreeSet<>(jdbc.queryForList(COLUMNS, String.class));
        Set<String> mirrored = new TreeSet<>(new JdbcTemplate(h2).queryForList(COLUMNS, String.class));
        // Full-text search uses a PostgreSQL tsvector column; H2 has no such type.
        migrated.remove("questions.search_vector");
        assertThat(mirrored).isNotEmpty().containsExactlyElementsOf(migrated);
    }
}
