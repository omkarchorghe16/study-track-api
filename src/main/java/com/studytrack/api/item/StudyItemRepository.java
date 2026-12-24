package com.studytrack.api.item;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface StudyItemRepository extends JpaRepository<StudyItemEntity, Long> {

    /**
     * Items of the given subtopics (one subtopic, or a subtopic with all its subtopics); a null difficulty, tag or status means "any". The status is the user's
     * (no progress row counts as NOT_STARTED, which the caller signals with {@code notStarted}).
     * Easy first, then medium and hard; within each by the
     * subtopic's sort order, then the item's.
     */
    @Query(value = """
            select i from StudyItemEntity i, SubtopicEntity t
            where t.id = i.subtopicId and i.subtopicId in :subtopicIds
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:multipleChoice is null or (:multipleChoice = true and i.correctOption is not null)
                   or (:multipleChoice = false and i.correctOption is null))
              and (:tag is null or exists (select 1 from i.tags t where t.name = :tag))
              and (:status is null
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.status = :status)
                   or (:notStarted = true and not exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId)))
            order by case when i.difficulty = com.studytrack.api.item.Difficulty.EASY then 0
                          when i.difficulty = com.studytrack.api.item.Difficulty.MEDIUM then 1 else 2 end,
                     t.sortOrder, t.id, i.sortOrder, i.id
            """, countQuery = """
            select count(i) from StudyItemEntity i
            where i.subtopicId in :subtopicIds
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:multipleChoice is null or (:multipleChoice = true and i.correctOption is not null)
                   or (:multipleChoice = false and i.correctOption is null))
              and (:tag is null or exists (select 1 from i.tags t where t.name = :tag))
              and (:status is null
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.status = :status)
                   or (:notStarted = true and not exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId)))
            """)
    Page<StudyItemEntity> findSubtopicItems(Collection<Long> subtopicIds, Difficulty difficulty, String tag, ItemStatus status,
                                         boolean notStarted, Boolean multipleChoice, Long userId, Pageable pageable);

    /**
     * A user's items of one topic (all its subtopics, through {@code questions.topic_id}), with the same
     * filters as {@link #findSubtopicItems}. Easy first, then medium and hard; within each by the
     * subtopic's sort order, then the item's.
     */
    @Query(value = """
            select i from StudyItemEntity i, SubtopicEntity t
            where t.id = i.subtopicId and i.topicId = :topicId and i.userId = :userId
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:multipleChoice is null or (:multipleChoice = true and i.correctOption is not null)
                   or (:multipleChoice = false and i.correctOption is null))
              and (:tag is null or exists (select 1 from i.tags tag where tag.name = :tag))
              and (:status is null
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.status = :status)
                   or (:notStarted = true and not exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId)))
            order by case when i.difficulty = com.studytrack.api.item.Difficulty.EASY then 0
                          when i.difficulty = com.studytrack.api.item.Difficulty.MEDIUM then 1 else 2 end,
                     t.sortOrder, t.id, i.sortOrder, i.id
            """, countQuery = """
            select count(i) from StudyItemEntity i
            where i.topicId = :topicId and i.userId = :userId
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:multipleChoice is null or (:multipleChoice = true and i.correctOption is not null)
                   or (:multipleChoice = false and i.correctOption is null))
              and (:tag is null or exists (select 1 from i.tags tag where tag.name = :tag))
              and (:status is null
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.status = :status)
                   or (:notStarted = true and not exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId)))
            """)
    Page<StudyItemEntity> findTopicItems(Long topicId, Difficulty difficulty, String tag, ItemStatus status,
                                           boolean notStarted, Boolean multipleChoice, Long userId, Pageable pageable);

    /** The user's answers to these items, oldest first. */
    @Query("""
            select a.itemId as itemId, a.correct as correct from QuestionAnswerEntity a
            where a.userId = :userId and a.itemId in :itemIds
            order by a.id
            """)
    List<AnswerRow> findAnswers(Long userId, Collection<Long> itemIds);

    interface AnswerRow {
        Long getItemId();

        boolean getCorrect();
    }

    /** The user's bookmarked questions and those with notes, most recently changed first. */
    @Query(value = """
            select i.id as id, i.title as title, i.difficulty as difficulty, i.notesHtml as notesHtml,
                   s.id as topicId, s.name as topicName, t.id as subtopicId, t.name as subtopicName
            from StudyItemEntity i, SubtopicEntity t, TopicEntity s
            where t.id = i.subtopicId and s.id = t.topicId and s.userId = :userId
              and (i.notesHtml is not null and i.notesHtml <> ''
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.bookmarked = true))
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:tag is null or exists (select 1 from i.tags wanted where wanted.name = :tag))
              and (:theory = false or not exists (select 1 from i.tags kind
                   where kind.name in ('multiple-choice', 'code-output', 'coding', 'scenario')))
            order by i.updatedAt desc, i.id desc
            """, countQuery = """
            select count(i) from StudyItemEntity i
            where i.userId = :userId
              and (i.notesHtml is not null and i.notesHtml <> ''
                   or exists (select 1 from ItemProgressEntity p
                              where p.itemId = i.id and p.userId = :userId and p.bookmarked = true))
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:tag is null or exists (select 1 from i.tags wanted where wanted.name = :tag))
              and (:theory = false or not exists (select 1 from i.tags kind
                   where kind.name in ('multiple-choice', 'code-output', 'coding', 'scenario')))
            """)
    Page<SavedItemRow> findSavedItems(Long userId, Difficulty difficulty, String tag, boolean theory,
                                      Pageable pageable);

    /** The user's items that have notes, grouped by topic and subtopic. */
    @Query(value = """
            select i.id as id, i.title as title, i.difficulty as difficulty, i.notesHtml as notesHtml,
                   s.id as topicId, s.name as topicName, t.id as subtopicId, t.name as subtopicName
            from StudyItemEntity i, SubtopicEntity t, TopicEntity s
            where t.id = i.subtopicId and s.id = t.topicId and s.userId = :userId
              and i.notesHtml is not null and i.notesHtml <> ''
            order by s.name, t.name, i.id
            """, countQuery = """
            select count(i) from StudyItemEntity i
            where i.userId = :userId and i.notesHtml is not null and i.notesHtml <> ''
            """)
    Page<SavedItemRow> findNotedItems(Long userId, Pageable pageable);

    interface SavedItemRow {
        Long getId();

        String getTitle();

        Difficulty getDifficulty();

        String getNotesHtml();

        Long getTopicId();

        String getTopicName();

        Long getSubtopicId();

        String getSubtopicName();
    }

    /** Questions of a topic to practise; an empty {@code subtopicIds} is replaced by {@code anySubtopic}. */
    @Query("""
            select i.id from StudyItemEntity i
            where i.userId = :userId and i.topicId = :topicId
              and i.itemType = com.studytrack.api.item.ItemType.QUESTION
              and (:difficulty is null or i.difficulty = :difficulty)
              and (:anySubtopic = true or i.subtopicId in :subtopicIds)
            """)
    List<Long> findPracticeIds(Long userId, Long topicId, boolean anySubtopic, Collection<Long> subtopicIds,
                               Difficulty difficulty);

    /** The user's progress rows for these items (items without a row are NOT_STARTED). */
    @Query("""
            select p.itemId as itemId, p.status as status, p.confidence as confidence, p.bookmarked as bookmarked,
                   p.reviewCount as reviewCount, p.lastReviewedAt as lastReviewedAt, p.nextReviewAt as nextReviewAt
            from ItemProgressEntity p
            where p.userId = :userId and p.itemId in :itemIds
            """)
    List<ItemProgressRow> findItemProgress(Long userId, Collection<Long> itemIds);

    interface ItemProgressRow {
        Long getItemId();

        ItemStatus getStatus();

        Short getConfidence();

        boolean isBookmarked();

        int getReviewCount();

        Instant getLastReviewedAt();

        Instant getNextReviewAt();
    }

    @Query("select i.id from StudyItemEntity i where i.subtopicId = :subtopicId order by i.sortOrder, i.id")
    List<Long> findItemIdsInOrder(Long subtopicId);

    @Query("select coalesce(max(i.sortOrder), -1) from StudyItemEntity i where i.subtopicId = :subtopicId")
    int findMaxSortOrder(Long subtopicId);

    /** Items of the topic whose content hash is one of {@code contentHashes}, as (hash, item id) rows. */
    @Query("""
            select i.contentHash as contentHash, min(i.id) as itemId from StudyItemEntity i
            where i.contentHash in :contentHashes
              and i.subtopicId in (select t.id from SubtopicEntity t where t.topicId = :topicId)
            group by i.contentHash
            """)
    List<ContentHashMatch> findContentHashMatches(Long topicId, Collection<String> contentHashes);

    interface ContentHashMatch {
        String getContentHash();

        Long getItemId();
    }

    /** Items of the topic with this content hash, except {@code excludedItemId}, oldest first. */
    @Query("""
            select i.id as id, i.title as title, t.id as subtopicId, t.name as subtopicName
            from StudyItemEntity i, SubtopicEntity t
            where t.id = i.subtopicId and t.topicId = :topicId and i.contentHash = :contentHash
              and i.id <> :excludedItemId
            order by i.id
            """)
    List<DuplicateRow> findDuplicates(Long topicId, String contentHash, Long excludedItemId, Pageable pageable);

    interface DuplicateRow {
        Long getId();

        String getTitle();

        Long getSubtopicId();

        String getSubtopicName();
    }
}
