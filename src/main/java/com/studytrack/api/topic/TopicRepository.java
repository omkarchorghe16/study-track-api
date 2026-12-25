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

    java.util.Optional<TopicEntity> findByUserIdAndNameIgnoreCase(Long userId, String name);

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

    /** Subtopics with at least one question, all of them (and of the subtopics below) done, per topic. */
    @Query(value = """
            WITH RECURSIVE tree(root_id, id) AS (
                SELECT id, id FROM study_track.subtopics WHERE topic_id IN (:topicIds)
                UNION ALL
                SELECT tree.root_id, t.id FROM tree JOIN study_track.subtopics t ON t.parent_id = tree.id
            )
            SELECT done.topicId AS topicId, COUNT(*) AS subtopicCount
            FROM (
                SELECT t.topic_id AS topicId, t.id AS id
                FROM tree JOIN study_track.subtopics t ON t.id = tree.root_id
                JOIN study_track.questions i ON i.subtopic_id = tree.id
                LEFT JOIN study_track.question_progress p ON p.question_id = i.id AND p.user_id = :userId
                GROUP BY t.topic_id, t.id
                HAVING COUNT(*) = SUM(CASE WHEN p.status = 'DONE' THEN 1 ELSE 0 END)
            ) done
            GROUP BY done.topicId
            """, nativeQuery = true)
    List<TopicCount> countCompletedSubtopicsByTopic(Collection<Long> topicIds, Long userId);

    /** The role (catalog track) each topic was added from; topics of the user's own are missing. */
    @Query(value = """
            SELECT t.id AS topicId, r.name AS role
            FROM study_track.topics t
            JOIN study_track.catalog_topics c ON c.id = t.catalog_topic_id
            JOIN study_track.catalog_tracks r ON r.id = c.track_id
            WHERE t.id IN (:topicIds)
            """, nativeQuery = true)
    List<TopicRole> findRoles(Collection<Long> topicIds);

    interface TopicRole {
        Long getTopicId();

        String getRole();
    }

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
