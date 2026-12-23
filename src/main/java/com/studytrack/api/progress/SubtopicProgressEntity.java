package com.studytrack.api.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "subtopic_progress")
public class SubtopicProgressEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "subtopic_id", nullable = false, updatable = false)
    private Long subtopicId;

    @Column(nullable = false)
    private boolean completed;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected SubtopicProgressEntity() {
    }

    public SubtopicProgressEntity(Long userId, Long subtopicId) {
        this.userId = userId;
        this.subtopicId = subtopicId;
    }

    public Long getSubtopicId() {
        return subtopicId;
    }

    public boolean isCompleted() {
        return completed;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    /** Marks the subtopic complete at {@code completedAt}, or clears the mark when it is null. */
    public void setCompletedAt(Instant completedAt) {
        this.completed = completedAt != null;
        this.completedAt = completedAt;
    }
}
