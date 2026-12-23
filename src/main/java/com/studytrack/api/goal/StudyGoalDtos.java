package com.studytrack.api.goal;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

/** Request and response of the study goal. */
public final class StudyGoalDtos {
    private StudyGoalDtos() {
    }

    public record StudyGoalRequest(@NotNull LocalDate targetDate) {
    }

    /** {@code daysLeft} counts days after today, 0 on or after the target date. */
    public record StudyGoalResponse(LocalDate targetDate, long daysLeft, long questionsLeft, long questionsPerDay) {
    }
}
