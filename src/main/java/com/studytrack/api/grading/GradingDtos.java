package com.studytrack.api.grading;

import com.studytrack.api.practice.PracticeResult;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class GradingDtos {
    private GradingDtos() {
    }

    public record GradeRequest(@NotBlank @Size(max = 4000) String answer) {
    }

    /** A suggestion to the learner, who still marks the question themself. */
    public record GradeResponse(PracticeResult result, String feedback) {
    }
}
