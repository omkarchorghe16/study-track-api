package com.studytrack.api.report;

import com.studytrack.api.report.ReportDtos.ReportResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class ReportRepository {
    private final NamedParameterJdbcTemplate jdbc;

    public ReportRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    void add(long userId, long itemId, String note) {
        jdbc.update("insert into study_track.question_reports (user_id, question_id, note) "
                        + "values (:userId, :itemId, :note)",
                new MapSqlParameterSource("userId", userId).addValue("itemId", itemId).addValue("note", note));
    }

    List<ReportResponse> listOpen() {
        return jdbc.query("select r.id, r.question_id, q.title, r.note, r.created_at from study_track.question_reports r "
                        + "join study_track.questions q on q.id = r.question_id where r.resolved_at is null "
                        + "order by r.id desc limit 200",
                (row, number) -> new ReportResponse(row.getLong("id"), row.getLong("question_id"), row.getString("title"),
                        row.getString("note"), row.getTimestamp("created_at").toInstant()));
    }

    boolean resolve(long id) {
        return jdbc.update("update study_track.question_reports set resolved_at = current_timestamp "
                + "where id = :id and resolved_at is null", new MapSqlParameterSource("id", id)) == 1;
    }
}
