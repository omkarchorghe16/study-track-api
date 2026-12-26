package com.studytrack.api.practice;

import com.studytrack.api.item.Difficulty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class PracticeDtos {
    private PracticeDtos() {
    }

    /** No {@code subtopicIds} means the whole topic; no {@code minutes} means no time limit. */
    public record StartPracticeRequest(
            @NotNull Long topicId,
            List<Long> subtopicIds,
            Difficulty difficulty,
            @Min(1) @Max(50) int count,
            @Min(1) @Max(180) Integer minutes) {
    }

    public record PracticeAnswerRequest(@NotNull PracticeResult result) {
    }

    public record PracticeQuestionResponse(Long itemId, String title, Difficulty difficulty, String subtopicName,
                                           PracticeResult result) {
    }

    /**
     * {@code secondsLeft} is missing without a time limit. {@code scorePercent} counts a CORRECT answer as 1,
     * PARTLY as a half and everything else, unanswered included, as 0.
     */
    public record AttemptResponse(
            Long id,
            Long topicId,
            String topicName,
            Difficulty difficulty,
            Integer minutes,
            Instant startedAt,
            Instant finishedAt,
            Long secondsLeft,
            int scorePercent,
            List<PracticeQuestionResponse> questions) {
    }
}
