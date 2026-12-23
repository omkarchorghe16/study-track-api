package com.studytrack.api.discussion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface DiscussionMessageRepository extends JpaRepository<DiscussionMessageEntity, Long> {

    List<DiscussionMessageEntity> findByUserIdAndQuestionIdOrderByIdAsc(Long userId, Long questionId);

    List<DiscussionMessageEntity> findByUserIdAndSubtopicIdOrderByIdAsc(Long userId, Long subtopicId);

    long countByUserIdAndRoleAndCreatedAtAfter(Long userId, DiscussionMessageEntity.Role role, Instant after);
}
