package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface CatalogQuestionRepository extends JpaRepository<CatalogQuestionEntity, Long> {

    long countByStatus(QuestionStatus status);

    List<CatalogQuestionEntity> findByStatusOrderByIdAsc(QuestionStatus status);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(Long catalogSubtopicId);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(Collection<Long> catalogSubtopicIds);
}
