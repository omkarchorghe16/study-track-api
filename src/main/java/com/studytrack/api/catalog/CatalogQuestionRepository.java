package com.studytrack.api.catalog;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface CatalogQuestionRepository extends JpaRepository<CatalogQuestionEntity, Long>,
        JpaSpecificationExecutor<CatalogQuestionEntity> {

    long countByStatus(QuestionStatus status);

    interface SubtopicCount {
        Long getSubtopicId();

        Long getQuestions();
    }

    /** Questions of each subtopic, those waiting for approval included. */
    @Query("select q.catalogSubtopicId as subtopicId, count(q) as questions from CatalogQuestionEntity q "
            + "group by q.catalogSubtopicId")
    List<SubtopicCount> countBySubtopic();

    List<CatalogQuestionEntity> findByStatusOrderByIdAsc(QuestionStatus status);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(Long catalogSubtopicId);

    List<CatalogQuestionEntity> findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(Collection<Long> catalogSubtopicIds);
}
