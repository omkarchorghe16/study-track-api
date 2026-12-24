package com.studytrack.api.goal;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StudyGoalRepository extends JpaRepository<StudyGoalEntity, Long> {

    /** The user's questions that are not DONE yet. */
    @Query("""
            select count(i) from StudyItemEntity i
            where i.userId = :userId and i.itemType = com.studytrack.api.item.ItemType.QUESTION
              and i.topicId not in (select t.id from TopicEntity t where t.archived = true)
              and not exists (select 1 from ItemProgressEntity p where p.itemId = i.id and p.userId = :userId
                              and p.status = com.studytrack.api.item.ItemStatus.DONE)
            """)
    long countQuestionsLeft(Long userId);
}
