package com.studytrack.api.stats;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "study_time")
public class StudyTimeEntity {
    private static final int SECONDS_A_DAY = 24 * 60 * 60;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "study_date", nullable = false)
    private LocalDate studyDate;

    @Column(nullable = false)
    private int seconds;

    protected StudyTimeEntity() {
    }

    public StudyTimeEntity(Long userId, LocalDate studyDate) {
        this.userId = userId;
        this.studyDate = studyDate;
    }

    public void add(int more) {
        seconds = Math.min(SECONDS_A_DAY, seconds + more);
    }

    public LocalDate getStudyDate() {
        return studyDate;
    }

    public int getSeconds() {
        return seconds;
    }
}
