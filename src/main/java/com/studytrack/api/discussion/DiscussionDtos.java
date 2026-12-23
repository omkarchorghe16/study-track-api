package com.studytrack.api.discussion;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class DiscussionDtos {
    private DiscussionDtos() {
    }

    /** Exactly one of {@code itemId} and {@code subtopicId} says what the message is about. */
    public record SendMessageRequest(Long itemId, Long subtopicId, @NotBlank @Size(max = 2000) String message) {
    }

    public record MessageResponse(Long id, String role, String content, String model, Instant createdAt) {
    }

    /**
     * {@code remainingToday} is how many more messages the user may send in the next 24 hours.
     * {@code suggestions} are follow-up questions offered with a new reply; empty otherwise.
     */
    public record DiscussionResponse(List<MessageResponse> messages, long remainingToday, List<String> suggestions) {
    }
}
