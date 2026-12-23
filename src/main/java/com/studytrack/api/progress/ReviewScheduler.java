package com.studytrack.api.progress;

import java.util.Map;
import java.util.EnumMap;
import com.studytrack.api.item.ItemStatus;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;

/**
 * Spaced repetition after SM-2: every item has an ease, and a good answer multiplies the gap by it.
 * <ul>
 *   <li>First review: AGAIN 1 day, HARD 2, GOOD 3, EASY 6.</li>
 *   <li>Later: AGAIN 1 day; HARD 1.2 x the last gap; GOOD ease x; EASY ease x 1.3; at most a year.</li>
 *   <li>Ease starts at 2.5, falls with AGAIN and HARD, rises with EASY, and stays between 1.3 and 3.0.</li>
 *   <li>The third GOOD/EASY in a row makes the item DONE; AGAIN and HARD make it LEARNING.</li>
 * </ul>
 */
@Component
public class ReviewScheduler {
    static final int SUCCESSES_FOR_DONE = 3;
    private static final long MAX_INTERVAL_DAYS = 365;
    private static final double MIN_EASE = 1.3;
    private static final double MAX_EASE = 3.0;

    /**
     * @param result              the rating just given
     * @param earlierSuccessRun   GOOD/EASY results in a row just before this one
     * @param currentStatus       the item's status before this review
     * @param ease                the item's ease before this review
     * @param previousDays        the gap that led to this review; 0 for the first
     * @param reviewedAt          when the rating was given
     */
    public ScheduledReview scheduleReview(ReviewResult result, int earlierSuccessRun, ItemStatus currentStatus,
                                          double ease, long previousDays, Instant reviewedAt) {
        long intervalDays = intervalAfter(result, ease, previousDays);
        double nextEase = switch (result) {
            case AGAIN -> ease - 0.2;
            case HARD -> ease - 0.15;
            case GOOD -> ease;
            case EASY -> ease + 0.15;
        };
        return new ScheduledReview(reviewedAt.plus(Duration.ofDays(intervalDays)),
                nextStatus(result, earlierSuccessRun, currentStatus), intervalDays,
                Math.round(Math.clamp(nextEase, MIN_EASE, MAX_EASE) * 100) / 100.0);
    }

    /** The gap in days each rating would give, shown on the rating buttons. */
    public Map<ReviewResult, Long> previewIntervals(double ease, long previousDays) {
        Map<ReviewResult, Long> days = new EnumMap<>(ReviewResult.class);
        for (ReviewResult result : ReviewResult.values()) {
            days.put(result, intervalAfter(result, ease, previousDays));
        }
        return days;
    }

    private static long intervalAfter(ReviewResult result, double ease, long previousDays) {
        boolean first = previousDays <= 0;
        long days = switch (result) {
            case AGAIN -> 1;
            case HARD -> first ? 2 : Math.max(2, Math.round(previousDays * 1.2));
            case GOOD -> first ? 3 : Math.max(previousDays + 1, Math.round(previousDays * ease));
            case EASY -> first ? 6 : Math.max(previousDays + 2, Math.round(previousDays * ease * 1.3));
        };
        return Math.min(days, MAX_INTERVAL_DAYS);
    }

    private ItemStatus nextStatus(ReviewResult result, int earlierSuccessRun, ItemStatus currentStatus) {
        if (!result.isSuccess()) {
            return ItemStatus.LEARNING;
        }
        if (currentStatus == ItemStatus.DONE || earlierSuccessRun + 1 >= SUCCESSES_FOR_DONE) {
            return ItemStatus.DONE;
        }
        return ItemStatus.LEARNING;
    }

    /** When the item is due next, its new status, the gap in days and the new ease. */
    public record ScheduledReview(Instant nextReviewAt, ItemStatus status, long intervalDays, double ease) {
    }
}
