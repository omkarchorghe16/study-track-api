package com.studytrack.api.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Where the user left off in one topic. */
@Entity
@Table(name = "resume_points")
public class StudySessionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "topic_id", nullable = false, updatable = false)
    private Long topicId;

    @Column(name = "last_subtopic_id")
    private Long lastSubtopicId;

    @Column(name = "last_question_id")
    private Long lastItemId;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudySessionEntity() {
    }

    public StudySessionEntity(Long userId, Long topicId) {
        this.userId = userId;
        this.topicId = topicId;
    }

    public Long getTopicId() {
        return topicId;
    }

    public Long getLastSubtopicId() {
        return lastSubtopicId;
    }

    public Long getLastItemId() {
        return lastItemId;
    }

    /**
     * Points the session at a subtopic and, optionally, an item in it. The time is always updated, so
     * opening the same item again makes this topic the most recent one.
     */
    public void moveTo(Long subtopicId, Long itemId, Instant openedAt) {
        this.lastSubtopicId = subtopicId;
        this.lastItemId = itemId;
        this.updatedAt = openedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
