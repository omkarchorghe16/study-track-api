package com.studytrack.api.ai;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public final class AiDtos {
    private AiDtos() {
    }

    public record FeatureResponse(AiFeature feature, String label, boolean enabled) {
    }

    public record TopicAiResponse(Long topicId, String name, boolean aiEnabled) {
    }

    public record AiControlsResponse(List<FeatureResponse> features, int dailyLimit, int usedToday,
                                     List<TopicAiResponse> topics) {
    }

    public record EnabledRequest(@NotNull Boolean enabled) {
    }

    public record DailyLimitRequest(@NotNull @Min(0) @Max(100000) Integer dailyLimit) {
    }
}
