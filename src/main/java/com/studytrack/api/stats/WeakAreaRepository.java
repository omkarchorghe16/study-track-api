package com.studytrack.api.stats;

import com.studytrack.api.subtopic.SubtopicEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;

/**
 * How badly each subtopic is going, from three signals: practice marks (wrong 100, partly 50), flashcard ratings
 * (again 100, hard 50) and questions marked still learning (50). Good answers count as 0 and pull the average down.
 */
public interface WeakAreaRepository extends Repository<SubtopicEntity, Long> {

    @Query(value = """
            SELECT s.id AS topicId, s.name AS topicName, t.id AS subtopicId, t.name AS subtopicName,
                   ROUND(AVG(signals.weight)) AS weakness, COUNT(*) AS signalCount
            FROM (
                SELECT a.question_id AS question_id,
                       CASE a.result WHEN 'WRONG' THEN 100.0 WHEN 'PARTLY' THEN 50.0 ELSE 0.0 END AS weight
                FROM study_track.practice_answers a
                JOIN study_track.practice_attempts p ON p.id = a.attempt_id
                WHERE p.user_id = :userId AND a.result IS NOT NULL
                UNION ALL
                SELECT r.question_id, CASE r.result WHEN 'AGAIN' THEN 100.0 WHEN 'HARD' THEN 50.0 ELSE 0.0 END
                FROM study_track.flashcard_reviews r WHERE r.user_id = :userId
                UNION ALL
                SELECT g.question_id, 50.0 FROM study_track.question_progress g
                WHERE g.user_id = :userId AND g.status = 'LEARNING'
            ) signals
            JOIN study_track.questions q ON q.id = signals.question_id
            JOIN study_track.subtopics t ON t.id = q.subtopic_id
            JOIN study_track.topics s ON s.id = t.topic_id
            WHERE s.user_id = :userId
            GROUP BY s.id, s.name, t.id, t.name
            HAVING AVG(signals.weight) > 0
            ORDER BY weakness DESC, signalCount DESC, t.id
            LIMIT 5
            """, nativeQuery = true)
    List<WeakAreaRow> findWeakest(Long userId);

    interface WeakAreaRow {
        Long getTopicId();

        String getTopicName();

        Long getSubtopicId();

        String getSubtopicName();

        Number getWeakness();

        long getSignalCount();
    }
}
