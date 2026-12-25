package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CatalogQuestionRepository extends JpaRepository<CatalogQuestionEntity, Long> {

    long countByStatus(QuestionStatus status);

    interface SubtopicCount {
        Long getSubtopicId();

        Long getQuestions();
    }

    @Query("select q.catalogSubtopicId as subtopicId, count(q) as questions from CatalogQuestionEntity q "
            + "where q.status = com.studytrack.api.catalog.QuestionStatus.PUBLISHED group by q.catalogSubtopicId")
    List<SubtopicCount> countPublishedBySubtopic();

    List<CatalogQuestionEntity> findByStatusOrderByIdAsc(QuestionStatus status);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(Long catalogSubtopicId);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(Collection<Long> catalogSubtopicIds);
}
