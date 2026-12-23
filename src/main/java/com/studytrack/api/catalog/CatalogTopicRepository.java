package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CatalogTopicRepository extends JpaRepository<CatalogTopicEntity, Long> {

    List<CatalogTopicEntity> findByTrackIdOrderBySortOrderAscNameAsc(Long trackId);

    boolean existsByTrackId(Long trackId);

    /** Number of subtopics (all levels) per catalog topic, read with one grouped query. */
    @Query(value = """
            SELECT t.catalog_topic_id AS catalogTopicId, COUNT(*) AS subtopicCount
            FROM study_track.catalog_subtopics t WHERE t.catalog_topic_id IN (:catalogTopicIds) AND t.visible = TRUE
            GROUP BY t.catalog_topic_id
            """, nativeQuery = true)
    List<TopicSubtopicCount> countSubtopicsByTopic(Collection<Long> catalogTopicIds);

    /** Number of starter questions (all subtopics) per catalog topic, read with one grouped query. */
    @Query(value = """
            SELECT t.catalog_topic_id AS catalogTopicId, COUNT(*) AS questionCount
            FROM study_track.catalog_questions q JOIN study_track.catalog_subtopics t ON t.id = q.catalog_subtopic_id
            WHERE t.catalog_topic_id IN (:catalogTopicIds) AND q.status = 'PUBLISHED' AND q.hidden = FALSE AND t.visible = TRUE GROUP BY t.catalog_topic_id
            """, nativeQuery = true)
    List<TopicQuestionCount> countQuestionsByTopic(Collection<Long> catalogTopicIds);

    interface TopicSubtopicCount {
        Long getCatalogTopicId();

        long getSubtopicCount();
    }

    interface TopicQuestionCount {
        Long getCatalogTopicId();

        long getQuestionCount();
    }
}
