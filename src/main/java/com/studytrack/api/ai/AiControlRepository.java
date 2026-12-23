package com.studytrack.api.ai;

import com.studytrack.api.ai.AiDtos.TopicAiResponse;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.time.LocalDate;
import java.util.List;

/** Settings, per-topic switches and daily usage, read with plain SQL. */
@Repository
public class AiControlRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public AiControlRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    int readSetting(String name, int otherwise) {
        return jdbc.queryForList("select setting_value from study_track.app_settings where name = :name",
                new MapSqlParameterSource("name", name), Integer.class).stream().findFirst().orElse(otherwise);
    }

    void writeSetting(String name, int value) {
        MapSqlParameterSource parameters = new MapSqlParameterSource("name", name).addValue("value", value);
        if (jdbc.update("update study_track.app_settings set setting_value = :value where name = :name", parameters) == 0) {
            jdbc.update("insert into study_track.app_settings (name, setting_value) values (:name, :value)", parameters);
        }
    }

    boolean isTopicEnabled(long topicId) {
        return jdbc.queryForList("select ai_enabled from study_track.topics where id = :id",
                new MapSqlParameterSource("id", topicId), Boolean.class).stream().findFirst().orElse(true);
    }

    List<TopicAiResponse> listTopics(long userId) {
        return jdbc.query("select id, name, ai_enabled from study_track.topics where user_id = :userId order by name",
                new MapSqlParameterSource("userId", userId), (row, number) -> new TopicAiResponse(row.getLong("id"),
                        row.getString("name"), row.getBoolean("ai_enabled")));
    }

    boolean setTopicEnabled(long userId, long topicId, boolean enabled) {
        return jdbc.update("update study_track.topics set ai_enabled = :enabled where id = :id and user_id = :userId",
                new MapSqlParameterSource("enabled", enabled).addValue("id", topicId).addValue("userId", userId)) == 1;
    }

    int readUsage(long userId, LocalDate day) {
        return jdbc.queryForList("select calls from study_track.ai_usage where user_id = :userId and usage_date = :day",
                usage(userId, day), Integer.class).stream().findFirst().orElse(0);
    }

    /** Adds one call unless that would pass the limit; returns whether it was added. */
    boolean addUsage(long userId, LocalDate day, int limit) {
        if (limit <= 0) {
            return false;
        }
        String add = "update study_track.ai_usage set calls = calls + 1 "
                + "where user_id = :userId and usage_date = :day and calls < :limit";
        MapSqlParameterSource parameters = usage(userId, day).addValue("limit", limit);
        if (jdbc.update(add, parameters) == 1) {
            return true;
        }
        try {
            jdbc.update("insert into study_track.ai_usage (user_id, usage_date, calls) values (:userId, :day, 1)",
                    parameters);
            return true;
        } catch (DuplicateKeyException exception) {
            // Another call created the day's row first, or the limit is reached.
            return jdbc.update(add, parameters) == 1;
        }
    }

    private static MapSqlParameterSource usage(long userId, LocalDate day) {
        return new MapSqlParameterSource("userId", userId).addValue("day", Date.valueOf(day));
    }
}
