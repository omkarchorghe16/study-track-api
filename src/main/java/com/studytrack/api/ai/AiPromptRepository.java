package com.studytrack.api.ai;

import com.studytrack.api.ai.AiPromptDtos.AiPromptResponse;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** The prompts an admin can edit; rows are added by migrations only. */
@Repository
public class AiPromptRepository {
    private static final RowMapper<AiPromptResponse> PROMPT = (row, number) -> new AiPromptResponse(
            row.getString("prompt_key"), row.getString("name"), row.getString("description"), row.getString("content"),
            row.getTimestamp("updated_at").toInstant());

    private final NamedParameterJdbcTemplate jdbc;

    public AiPromptRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<AiPromptResponse> listPrompts() {
        return jdbc.query("select prompt_key, name, description, content, updated_at from study_track.ai_prompts order by name",
                PROMPT);
    }

    Optional<AiPromptResponse> findPrompt(String key) {
        return jdbc.query("select prompt_key, name, description, content, updated_at from study_track.ai_prompts "
                + "where prompt_key = :key", new MapSqlParameterSource("key", key), PROMPT).stream().findFirst();
    }

    boolean updateContent(String key, String content, Instant at) {
        return jdbc.update("update study_track.ai_prompts set content = :content, updated_at = :at where prompt_key = :key",
                new MapSqlParameterSource("key", key).addValue("content", content).addValue("at", Timestamp.from(at))) == 1;
    }
}
