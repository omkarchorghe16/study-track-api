package com.studytrack.api.progress;

import com.studytrack.api.item.ItemStatus;
import com.studytrack.api.progress.ReviewScheduler.ScheduledReview;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ReviewSchedulerTest {
    private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");
    private final ReviewScheduler scheduler = new ReviewScheduler();

    private ScheduledReview review(ReviewResult result, int run, ItemStatus status, double ease, long previous) {
        return scheduler.scheduleReview(result, run, status, ease, previous, NOW);
    }

    @Test
    void againComesBackTomorrowAsLearningAndLowersTheEase() {
        ScheduledReview review = review(ReviewResult.AGAIN, 2, ItemStatus.DONE, 2.5, 40);
        assertEquals(NOW.plus(Duration.ofDays(1)), review.nextReviewAt());
        assertEquals(ItemStatus.LEARNING, review.status());
        assertEquals(2.3, review.ease());
    }

    @Test
    void theFirstReviewGivesFixedGaps() {
        assertEquals(2, review(ReviewResult.HARD, 0, ItemStatus.NOT_STARTED, 2.5, 0).intervalDays());
        assertEquals(3, review(ReviewResult.GOOD, 0, ItemStatus.NOT_STARTED, 2.5, 0).intervalDays());
        assertEquals(6, review(ReviewResult.EASY, 0, ItemStatus.NOT_STARTED, 2.5, 0).intervalDays());
    }

    @Test
    void laterGapsGrowFromTheLastOne() {
        assertEquals(12, review(ReviewResult.HARD, 0, ItemStatus.LEARNING, 2.5, 10).intervalDays());
        assertEquals(25, review(ReviewResult.GOOD, 0, ItemStatus.LEARNING, 2.5, 10).intervalDays());
        assertEquals(33, review(ReviewResult.EASY, 0, ItemStatus.LEARNING, 2.5, 10).intervalDays());
        assertEquals(365, review(ReviewResult.EASY, 0, ItemStatus.LEARNING, 3.0, 200).intervalDays());
    }

    @Test
    void easeStaysWithinItsBounds() {
        assertEquals(1.3, review(ReviewResult.AGAIN, 0, ItemStatus.LEARNING, 1.3, 5).ease());
        assertEquals(3.0, review(ReviewResult.EASY, 0, ItemStatus.LEARNING, 2.95, 5).ease());
    }

    @Test
    void thirdSuccessInARowMakesTheItemDone() {
        assertEquals(ItemStatus.LEARNING, review(ReviewResult.GOOD, 1, ItemStatus.LEARNING, 2.5, 3).status());
        assertEquals(ItemStatus.DONE, review(ReviewResult.EASY, 2, ItemStatus.LEARNING, 2.5, 3).status());
        assertEquals(ItemStatus.DONE, review(ReviewResult.GOOD, 0, ItemStatus.DONE, 2.5, 3).status());
    }
}
