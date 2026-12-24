package com.studytrack.api.progress;

import java.util.Map;
import com.studytrack.api.item.Difficulty;
import com.studytrack.api.item.ItemDtos.ItemProgressResponse;
import com.studytrack.api.item.ItemStatus;
import com.studytrack.api.item.ItemType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class ProgressDtos {
    private ProgressDtos() {
    }

    /**
     * Partial update of an item's progress: missing fields stay unchanged. {@code confidence} is 1-5;
     * 0 clears it.
     */
    public record UpdateItemProgressRequest(
            ItemStatus status,
            @Min(0) @Max(5) Integer confidence,
            Boolean bookmarked) {
    }

    public record SubtopicCompletionResponse(Long subtopicId, boolean completed, Instant completedAt) {
    }

    public record ReviewRequest(@NotNull Long itemId, @NotNull ReviewResult result) {
    }

    /** The logged review and the item's progress after it ({@code nextReviewAt} set by the scheduler). */
    public record ReviewResponse(Long itemId, ReviewResult result, Instant reviewedAt, long intervalDays,
                                 ItemProgressResponse progress) {
    }

    /** One flashcard. {@code status} is NOT_STARTED and {@code nextReviewAt} absent for new items. */
    public record DueItemResponse(
            Long id,
            Long subtopicId,
            String subtopicName,
            ItemType itemType,
            String title,
            String questionHtml,
            String answerHtml,
            String notesHtml,
            Difficulty difficulty,
            ItemStatus status,
            int reviewCount,
            Instant nextReviewAt,
            List<String> choices,
            Integer correctOption,
            String explanationHtml,
            Map<ReviewResult, Long> nextIntervals) {
    }

    /**
     * Flashcards for today. {@code dueCount} counts scheduled reviews due today or earlier and
     * {@code newCount} items never reviewed (not DONE); {@code items} holds at most {@code limit} of them.
     */
    public record DueItemsResponse(Long topicId, long dueCount, long newCount, List<DueItemResponse> items) {
    }

    /** Opening a topic, subtopic or item saves it as the place to continue; the item must be in the subtopic. */
    public record SaveSessionRequest(@NotNull Long topicId, Long subtopicId, Long itemId) {
    }

    /** Where to continue. Subtopic and item are absent when none was opened yet, or they were deleted. */
    public record ResumeResponse(
            Long topicId,
            String topicName,
            String topicIcon,
            Long subtopicId,
            String subtopicName,
            Long itemId,
            String itemTitle,
            Instant updatedAt) {
    }

    /** A multiple choice question takes {@code chosenOption}; any other says whether the user got it right. */
    public record AnswerRequest(Boolean correct, @Min(0) Integer chosenOption) {
    }

    public record AnswerResponse(Long itemId, boolean correct, Integer chosenOption, Instant answeredAt,
                                 ItemStatus status) {
    }
}
