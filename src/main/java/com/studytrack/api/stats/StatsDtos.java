package com.studytrack.api.stats;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.util.List;

public final class StatsDtos {
    private StatsDtos() {
    }

    /**
     * Dashboard numbers for the current user. Days are calendar days in {@code app.time-zone}.
     * {@code currentStreakDays} counts days in a row with at least one review, ending today (or
     * yesterday when nothing was reviewed yet today); {@code longestStreakDays} looks back one year.
     */
    public record StatsOverviewResponse(
            long totalItems,
            long doneItems,
            long learningItems,
            long notStartedItems,
            int percentDone,
            long totalSubtopics,
            long completedSubtopics,
            long dueToday,
            long newItems,
            long reviewsToday,
            int currentStreakDays,
            int longestStreakDays,
            List<TopicProgressResponse> topics,
            List<DailyReviewCount> reviewsPerDay) {
    }

    /** One topic's progress; {@code dueCount}/{@code newCount} are today's flashcards. */
    public record TopicProgressResponse(
            Long id,
            String name,
            String icon,
            boolean archived,
            long subtopicCount,
            long completedSubtopicCount,
            long itemCount,
            long doneItemCount,
            long learningItemCount,
            int percentDone,
            long dueCount,
            long newCount) {
    }

    /** Reviews on one day; the list has one entry per day of the last 30, oldest first, zeros included. */
    public record DailyReviewCount(LocalDate date, long reviewCount, int studySeconds) {
    }

    /** Sent about once a minute, so more than a few minutes at once is refused. */
    public record StudyTimeRequest(@Min(1) @Max(300) int seconds) {
    }

    /** {@code weakness} is 0 to 100; see {@link WeakAreaRepository} for what counts. */
    public record WeakAreaResponse(Long topicId, String topicName, Long subtopicId, String subtopicName, int weakness,
                                   long signalCount) {
    }
}
