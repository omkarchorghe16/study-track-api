package com.studytrack.api.item;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class ItemDtos {
    private ItemDtos() {
    }

    /**
     * Body of create and replace. HTML fields hold editor output. Tags are trimmed, lower-cased and
     * de-duplicated; unknown tags are created. A missing {@code difficulty} means MEDIUM; a missing
     * {@code sortOrder} puts a new item last, or keeps an existing item's position.
     */
    public record ItemRequest(
            @NotNull Long subtopicId,
            @NotNull ItemType itemType,
            @NotBlank @Size(max = 300) String title,
            @Size(max = 500_000) String questionHtml,
            @Size(max = 500_000) String answerHtml,
            @Size(max = 500_000) String notesHtml,
            Difficulty difficulty,
            @Size(max = 20) List<@NotBlank @Size(max = 50) String> tags,
            @Min(0) Integer sortOrder,
            @Size(max = 6) List<@NotBlank @Size(max = 500) String> choices,
            Integer correctOption,
            @Size(max = 500_000) String explanationHtml) {
    }

    /** One item in full. {@code previousItemId}/{@code nextItemId} are its neighbours in the subtopic, or null. */
    public record ItemResponse(
            Long id,
            Long subtopicId,
            Long topicId,
            ItemType itemType,
            String title,
            String questionHtml,
            String answerHtml,
            String notesHtml,
            Difficulty difficulty,
            ItemSource source,
            List<String> tags,
            int sortOrder,
            Long previousItemId,
            Long nextItemId,
            ItemProgressResponse progress,
            Instant createdAt,
            Instant updatedAt,
            List<String> choices,
            Integer correctOption,
            String explanationHtml) {
    }

    /**
     * The current user's progress on one item. Items never touched are NOT_STARTED with no reviews.
     * {@code confidence} is 1-5 or absent; {@code nextReviewAt} is absent until the first flashcard review.
     */
    public record ItemProgressResponse(
            ItemStatus status,
            Integer confidence,
            boolean bookmarked,
            int reviewCount,
            Instant lastReviewedAt,
            Instant nextReviewAt) {

        public static final ItemProgressResponse NOT_STARTED =
                new ItemProgressResponse(ItemStatus.NOT_STARTED, null, false, 0, null, null);
    }

    public record ItemSummaryResponse(
            Long id,
            Long subtopicId,
            ItemType itemType,
            String title,
            Difficulty difficulty,
            List<String> tags,
            int sortOrder,
            boolean hasAnswer,
            ItemStatus status,
            boolean bookmarked,
            Instant updatedAt,
            @Schema(description = "Whether the latest submitted answer was right; null when never answered")
            Boolean lastAnswerCorrect) {
    }

    public record NextItemResponse(
            @Schema(description = "The first question not answered or done; null when none is left") Long itemId,
            @Schema(description = "Its place in the unfiltered list, from 0") Integer position) {
    }

    /** A bookmarked question or one with notes, with where it lives. */
    public record SavedItemResponse(Long id, String title, Difficulty difficulty, boolean bookmarked, String notesHtml,
                                    Long topicId, String topicName, Long subtopicId, String subtopicName) {
    }

    public record SavedPageResponse(List<SavedItemResponse> items, int page, int size, long totalItems, int totalPages) {
    }

    /** A page of a subtopic's items; {@code page} starts at 0. */
    public record ItemPageResponse(
            List<ItemSummaryResponse> items,
            int page,
            int size,
            long totalItems,
            int totalPages) {
    }

    /**
     * Body of POST /items/duplicate-check: the item being written. {@code itemId} is the item being
     * edited, which is not reported as its own duplicate.
     */
    public record DuplicateCheckRequest(
            @NotNull Long subtopicId,
            @NotBlank @Size(max = 300) String title,
            @Size(max = 500_000) String questionHtml,
            Long itemId) {
    }

    /** An existing item of the same topic with the same question (same content hash). */
    public record DuplicateItemResponse(Long id, String title, Long subtopicId, String subtopicName) {
    }
}
