package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CatalogTrackRepository extends JpaRepository<CatalogTrackEntity, Long> {

    List<CatalogTrackEntity> findAllByOrderBySortOrderAscNameAsc();

    /** Number of topics per track, read with one grouped query. */
    @Query(value = """
            SELECT s.track_id AS trackId, COUNT(*) AS topicCount
            FROM study_track.catalog_topics s WHERE s.track_id IN (:trackIds) AND s.visible GROUP BY s.track_id
            """, nativeQuery = true)
    List<TrackTopicCount> countTopicsByTrack(Collection<Long> trackIds);

    interface TrackTopicCount {
        Long getTrackId();

        long getTopicCount();
    }
}
