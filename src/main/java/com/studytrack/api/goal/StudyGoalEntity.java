package com.studytrack.api.goal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "study_goals", schema = "study_track")
public class StudyGoalEntity {
    @Id
    @Column(name = "user_id")
    private Long userId;
    @Column(name = "target_date", nullable = false)
    private LocalDate targetDate;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected StudyGoalEntity() {
    }

    StudyGoalEntity(Long userId) {
        this.userId = userId;
    }

    public LocalDate getTargetDate() {
        return targetDate;
    }

    void aimFor(LocalDate date, Instant when) {
        targetDate = date;
        updatedAt = when;
    }
}
