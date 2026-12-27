package com.studytrack.api.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class AiPromptDtos {
    private AiPromptDtos() {
    }

    public record AiPromptResponse(String key, String name, String description, String content, Instant updatedAt) {
    }

    public record AiPromptRequest(@NotBlank @Size(min = 20, max = 8000) String content) {
    }
}
