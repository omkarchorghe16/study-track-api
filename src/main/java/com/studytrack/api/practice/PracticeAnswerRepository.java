package com.studytrack.api.practice;

import com.studytrack.api.item.Difficulty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PracticeAnswerRepository extends JpaRepository<PracticeAnswerEntity, Long> {

    Optional<PracticeAnswerEntity> findByAttemptIdAndItemId(Long attemptId, Long itemId);

    /** The tests' questions in the order they are asked. */
    @Query("""
            select a.attemptId as attemptId, a.itemId as itemId, i.title as title, i.difficulty as difficulty,
                   t.name as subtopicName, a.result as result
            from PracticeAnswerEntity a, StudyItemEntity i, SubtopicEntity t
            where i.id = a.itemId and t.id = i.subtopicId and a.attemptId in :attemptIds
            order by a.attemptId, a.position
            """)
    List<QuestionRow> findQuestions(List<Long> attemptIds);

    interface QuestionRow {
        Long getAttemptId();

        Long getItemId();

        String getTitle();

        Difficulty getDifficulty();

        String getSubtopicName();

        PracticeResult getResult();
    }
}
