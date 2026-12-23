package com.studytrack.api.subtopic;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class SubtopicDtos {
    private SubtopicDtos() {
    }

    /** A missing {@code sortOrder} puts the subtopic after its siblings. A null {@code parentId} makes it top-level. */
    public record CreateSubtopicRequest(
            @NotNull Long topicId,
            Long parentId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 200_000) String descriptionHtml,
            @Min(0) Integer sortOrder) {
    }

    /** Replaces name and description. A missing {@code sortOrder} keeps the current position; use move to re-parent. */
    public record ReplaceSubtopicRequest(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 200_000) String descriptionHtml,
            @Min(0) Integer sortOrder) {
    }

    /** A null {@code parentId} moves the subtopic to the top level. */
    public record MoveSubtopicRequest(Long parentId, @NotNull @Min(0) Integer sortOrder) {
    }

    public record SubtopicResponse(
            Long id,
            Long topicId,
            Long parentId,
            String name,
            String descriptionHtml,
            int sortOrder,
            Instant createdAt,
            Instant updatedAt) {
    }

    /**
     * One node of the subtopic tree. {@code itemCount}/{@code doneCount} count the subtopic's own items and
     * the {@code total*} fields add those of all its subtopics. {@code percentDone} uses the totals,
     * rounded down. {@code completed} is the user's own "mark complete"; {@code allItemsDone} is the
     * hint that every item in the subtopic and its subtopics is DONE.
     */
    public record SubtopicNodeResponse(
            Long id,
            Long parentId,
            String name,
            String descriptionHtml,
            int sortOrder,
            long itemCount,
            long totalItemCount,
            long doneCount,
            long totalDoneCount,
            int percentDone,
            boolean completed,
            boolean allItemsDone,
            DifficultyCounts difficultyCounts,
            List<SubtopicNodeResponse> children) {
    }

    /** Questions of each difficulty, and how many of them are DONE, including all subtopics below. */
    public record DifficultyCounts(long easy, long easyDone, long medium, long mediumDone, long hard, long hardDone) {
        static final DifficultyCounts NONE = new DifficultyCounts(0, 0, 0, 0, 0, 0);

        DifficultyCounts plus(DifficultyCounts other) {
            return new DifficultyCounts(easy + other.easy, easyDone + other.easyDone, medium + other.medium,
                    mediumDone + other.mediumDone, hard + other.hard, hardDone + other.hardDone);
        }
    }

    /** A subtopic found by name; {@code path} is its parents and itself, {@code itemCount} its own questions. */
    public record SubtopicMatchResponse(Long subtopicId, String name, String path, Long topicId, String topicName,
                                        long itemCount) {
    }
}
