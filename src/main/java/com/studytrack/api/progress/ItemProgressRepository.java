package com.studytrack.api.progress;

import com.studytrack.api.item.Difficulty;
import com.studytrack.api.item.ItemStatus;
import com.studytrack.api.item.ItemType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ItemProgressRepository extends JpaRepository<ItemProgressEntity, Long> {

    Optional<ItemProgressEntity> findByUserIdAndItemId(Long userId, Long itemId);

    /**
     * Flashcards of a topic that are due before {@code dueBefore}: reviews scheduled before then
     * (overdue first), then items never reviewed that are not DONE, in subtopic and item order.
     */
    @Query("""
            select i.id as id, i.subtopicId as subtopicId, t.name as subtopicName, i.itemType as itemType,
                   i.title as title, i.questionHtml as questionHtml, i.answerHtml as answerHtml,
                   i.notesHtml as notesHtml, i.difficulty as difficulty, p.status as status,
                   p.reviewCount as reviewCount, p.nextReviewAt as nextReviewAt, i.choiceOptions as choiceOptions,
                   i.correctOption as correctOption, i.explanationHtml as explanationHtml, p.easeFactor as easeFactor, p.intervalDays as intervalDays,
                   p.lastReviewedAt as lastReviewedAt
            from StudyItemEntity i
            join SubtopicEntity t on t.id = i.subtopicId
            left join ItemProgressEntity p on p.itemId = i.id and p.userId = :userId
            where t.topicId = :topicId
              and (p.nextReviewAt < :dueBefore
                   or (p.nextReviewAt is null and (p.id is null or p.status <> com.studytrack.api.item.ItemStatus.DONE)))
            order by case when p.nextReviewAt is null then 1 else 0 end, p.nextReviewAt,
                     t.sortOrder, t.id, i.sortOrder, i.id
            """)
    List<DueItemRow> findDueItems(Long topicId, Long userId, Instant dueBefore, Pageable pageable);

    /** Due and new flashcard counts per topic, with the same rule as {@link #findDueItems}. */
    @Query("""
            select t.topicId as topicId,
                   sum(case when p.nextReviewAt < :dueBefore then 1 else 0 end) as dueCount,
                   sum(case when p.nextReviewAt is null then 1 else 0 end) as newCount
            from StudyItemEntity i
            join SubtopicEntity t on t.id = i.subtopicId
            join TopicEntity s on s.id = t.topicId
            left join ItemProgressEntity p on p.itemId = i.id and p.userId = :userId
            where s.userId = :userId and s.archived = false
              and (p.nextReviewAt < :dueBefore
                   or (p.nextReviewAt is null and (p.id is null or p.status <> com.studytrack.api.item.ItemStatus.DONE)))
            group by t.topicId
            """)
    List<TopicDueCount> countDueItemsByTopic(Long userId, Instant dueBefore);

    interface DueItemRow {
        Long getId();

        Long getSubtopicId();

        String getSubtopicName();

        ItemType getItemType();

        String getTitle();

        String getQuestionHtml();

        String getAnswerHtml();

        String getChoiceOptions();

        Short getCorrectOption();

        String getExplanationHtml();

        java.math.BigDecimal getEaseFactor();

        Integer getIntervalDays();

        Instant getLastReviewedAt();

        String getNotesHtml();

        Difficulty getDifficulty();

        ItemStatus getStatus();

        Integer getReviewCount();

        Instant getNextReviewAt();
    }

    interface TopicDueCount {
        Long getTopicId();

        long getDueCount();

        long getNewCount();
    }
}
