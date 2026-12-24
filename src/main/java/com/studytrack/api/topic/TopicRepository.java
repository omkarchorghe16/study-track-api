package com.studytrack.api.topic;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface TopicRepository extends JpaRepository<TopicEntity, Long> {

    /** The user's topics, those from a role they picked first, then by their own order. */
    @Query(value = """
            SELECT t.* FROM study_track.topics t
            LEFT JOIN study_track.catalog_topics c ON c.id = t.catalog_topic_id
            LEFT JOIN study_track.user_preferred_roles p ON p.track_id = c.track_id AND p.user_id = t.user_id
            WHERE t.user_id = :userId
            ORDER BY CASE WHEN p.track_id IS NULL THEN 1 ELSE 0 END, t.sort_order, t.name
            """, nativeQuery = true)
    List<TopicEntity> findByUserIdPreferredFirst(Long userId);

    Optional<TopicEntity> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);

    List<TopicEntity> findByUserIdAndCatalogTopicIdIn(Long userId, Collection<Long> catalogTopicIds);

    boolean existsByUserIdAndNameIgnoreCaseAndIdNot(Long userId, String name, Long id);

    @Query("select coalesce(max(s.sortOrder), -1) from TopicEntity s where s.userId = :userId")
    int findMaxSortOrder(Long userId);

    /** Subtopic and item totals per topic, read with grouped queries instead of one per topic. */
    @Query(value = """
            SELECT t.topic_id AS topicId, COUNT(*) AS subtopicCount
            FROM study_track.subtopics t WHERE t.topic_id IN (:topicIds) GROUP BY t.topic_id
            """, nativeQuery = true)
    List<TopicCount> countSubtopicsByTopic(Collection<Long> topicIds);

    /** Item totals per topic with the user's DONE and LEARNING counts (no progress row = NOT_STARTED). */
    @Query(value = """
            SELECT t.topic_id AS topicId, COUNT(*) AS itemCount,
                   SUM(CASE WHEN p.status = 'DONE' THEN 1 ELSE 0 END) AS doneCount,
                   SUM(CASE WHEN p.status = 'LEARNING' THEN 1 ELSE 0 END) AS learningCount
            FROM study_track.questions i JOIN study_track.subtopics t ON t.id = i.subtopic_id
            LEFT JOIN study_track.question_progress p ON p.question_id = i.id AND p.user_id = :userId
            WHERE t.topic_id IN (:topicIds) GROUP BY t.topic_id
            """, nativeQuery = true)
    List<TopicItemCount> countItemsByTopic(Collection<Long> topicIds, Long userId);

    /** Subtopics the user marked complete, per topic. */
    @Query(value = """
            SELECT t.topic_id AS topicId, COUNT(*) AS subtopicCount
            FROM study_track.subtopic_progress tp JOIN study_track.subtopics t ON t.id = tp.subtopic_id
            WHERE t.topic_id IN (:topicIds) AND tp.user_id = :userId AND tp.completed = TRUE
            GROUP BY t.topic_id
            """, nativeQuery = true)
    List<TopicCount> countCompletedSubtopicsByTopic(Collection<Long> topicIds, Long userId);

    interface TopicCount {
        Long getTopicId();

        long getSubtopicCount();
    }

    interface TopicItemCount {
        Long getTopicId();

        long getItemCount();

        long getDoneCount();

        long getLearningCount();
    }
}
