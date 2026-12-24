package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CatalogSubtopicRepository extends JpaRepository<CatalogSubtopicEntity, Long> {

    List<CatalogSubtopicEntity> findByPendingTrueOrderByCatalogTopicIdAscSortOrderAscIdAsc();

    List<CatalogSubtopicEntity> findByCatalogTopicIdOrderBySortOrderAscIdAsc(Long catalogTopicId);
}
