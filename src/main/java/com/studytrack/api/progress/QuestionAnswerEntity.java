package com.studytrack.api.progress;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** One submitted answer. */
@Entity
@Table(name = "question_answers")
public class QuestionAnswerEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private Long userId;

    @Column(name = "question_id", nullable = false, updatable = false)
    private Long itemId;

    @Column(name = "is_correct", nullable = false, updatable = false)
    private boolean correct;

    @Column(name = "chosen_option", updatable = false)
    private Short chosenOption;

    @Column(name = "answered_at", nullable = false, updatable = false)
    private Instant answeredAt;

    protected QuestionAnswerEntity() {
    }

    public QuestionAnswerEntity(Long userId, Long itemId, boolean correct, Integer chosenOption, Instant answeredAt) {
        this.userId = userId;
        this.itemId = itemId;
        this.correct = correct;
        this.chosenOption = chosenOption == null ? null : chosenOption.shortValue();
        this.answeredAt = answeredAt;
    }
}
