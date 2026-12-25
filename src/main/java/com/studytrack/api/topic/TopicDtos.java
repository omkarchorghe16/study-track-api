package com.studytrack.api.topic;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class TopicDtos {
    private TopicDtos() {
    }

    /**
     * Body of create and replace. A missing {@code sortOrder} on create puts the topic last; on
     * replace it keeps the current position. A missing {@code archived} means false.
     */
    public record TopicRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @Size(max = 16) String icon,
            @Min(0) Integer sortOrder,
            Boolean archived) {
    }

    /**
     * A topic with the current user's progress. {@code percentDone} is DONE items / all items, rounded
     * down (0 when there are no items); {@code completedSubtopicCount} counts subtopics with every item done.
     */
    public record TopicResponse(
            Long id,
            String name,
            String description,
            String icon,
            int sortOrder,
            boolean archived,
            long subtopicCount,
            long completedSubtopicCount,
            long itemCount,
            long doneItemCount,
            long learningItemCount,
            int percentDone,
            Instant createdAt,
            Instant updatedAt,
            @Schema(description = "The role the topic was added from; missing for the user's own topics")
            String role) {
    }
}
