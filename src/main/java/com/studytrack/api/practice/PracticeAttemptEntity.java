package com.studytrack.api.practice;

import com.studytrack.api.item.Difficulty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "practice_attempts", schema = "study_track")
public class PracticeAttemptEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;
    @Column(name = "topic_id", nullable = false, updatable = false)
    private Long topicId;
    @Enumerated(EnumType.STRING)
    @Column(length = 10, updatable = false)
    private Difficulty difficulty;
    @Column(name = "time_limit_minutes", updatable = false)
    private Integer timeLimitMinutes;
    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;
    @Column(name = "finished_at")
    private Instant finishedAt;

    protected PracticeAttemptEntity() {
    }

    PracticeAttemptEntity(Long userId, Long topicId, Difficulty difficulty, Integer timeLimitMinutes, Instant startedAt) {
        this.userId = userId;
        this.topicId = topicId;
        this.difficulty = difficulty;
        this.timeLimitMinutes = timeLimitMinutes;
        this.startedAt = startedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getTopicId() {
        return topicId;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    public Integer getTimeLimitMinutes() {
        return timeLimitMinutes;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    void finish(Instant when) {
        if (finishedAt == null) {
            finishedAt = when;
        }
    }
}
