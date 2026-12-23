package com.studytrack.api.subtopic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface SubtopicRepository extends JpaRepository<SubtopicEntity, Long> {

    List<SubtopicEntity> findByTopicIdOrderBySortOrderAscIdAsc(Long topicId);

    @Query("""
            select t from SubtopicEntity t
            where t.id = :subtopicId
              and t.topicId in (select s.id from TopicEntity s where s.userId = :userId)
            """)
    Optional<SubtopicEntity> findOwnedSubtopic(Long subtopicId, Long userId);

    @Query("""
            select coalesce(max(t.sortOrder), -1) from SubtopicEntity t
            where t.topicId = :topicId
              and ((:parentId is null and t.parentId is null) or t.parentId = :parentId)
            """)
    int findMaxSortOrder(Long topicId, Long parentId);

    /** Own item count per subtopic of the topic, with how many of them the user has DONE. */
    @Query(value = """
            SELECT i.subtopic_id AS subtopicId, COUNT(*) AS itemCount,
                   SUM(CASE WHEN p.status = 'DONE' THEN 1 ELSE 0 END) AS doneCount
            FROM study_track.questions i JOIN study_track.subtopics t ON t.id = i.subtopic_id
            LEFT JOIN study_track.question_progress p ON p.question_id = i.id AND p.user_id = :userId
            WHERE t.topic_id = :topicId GROUP BY i.subtopic_id
            """, nativeQuery = true)
    List<SubtopicItemCount> countItemsBySubtopic(Long topicId, Long userId);

    /** Subtopics of the topic the user marked complete. */
    @Query(value = """
            SELECT tp.subtopic_id FROM study_track.subtopic_progress tp JOIN study_track.subtopics t ON t.id = tp.subtopic_id
            WHERE t.topic_id = :topicId AND tp.user_id = :userId AND tp.completed = TRUE
            """, nativeQuery = true)
    List<Long> findCompletedSubtopicIds(Long topicId, Long userId);

    interface SubtopicItemCount {
        Long getSubtopicId();

        long getItemCount();

        long getDoneCount();
    }
}
