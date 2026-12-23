package com.studytrack.api.practice;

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
@Table(name = "practice_answers", schema = "study_track")
public class PracticeAnswerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "attempt_id", nullable = false, updatable = false)
    private Long attemptId;
    @Column(name = "question_id", nullable = false, updatable = false)
    private Long itemId;
    @Column(nullable = false, updatable = false)
    private int position;
    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private PracticeResult result;
    @Column(name = "answered_at")
    private Instant answeredAt;

    protected PracticeAnswerEntity() {
    }

    PracticeAnswerEntity(Long attemptId, Long itemId, int position) {
        this.attemptId = attemptId;
        this.itemId = itemId;
        this.position = position;
    }

    void mark(PracticeResult newResult, Instant when) {
        result = newResult;
        answeredAt = when;
    }
}
