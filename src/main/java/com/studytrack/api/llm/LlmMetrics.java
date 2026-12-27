package com.studytrack.api.llm;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Locale;

/**
 * Calls to each AI model with their result and duration, and which providers have all their models paused. A call
 * that falls back counts once for every model asked.
 */
@Component
class LlmMetrics {
    private static final String CALLS = "ai.calls";
    private static final String PAUSED = "ai.provider.paused";
    private static final String SUCCESS = "success";

    private final MeterRegistry meterRegistry;

    LlmMetrics(MeterRegistry meterRegistry, LlmProviderPauses pauses, LlmProperties llmProperties) {
        this.meterRegistry = meterRegistry;
        for (LlmProvider provider : LlmProvider.values()) {
            List<LlmModel> models = llmProperties.models(provider).stream().map(name -> new LlmModel(provider, name)).toList();
            Gauge.builder(PAUSED, pauses, current -> models.stream().allMatch(current::isPaused) ? 1 : 0)
                    .tag("provider", tagOf(provider))
                    .register(meterRegistry);
        }
    }

    void recordSuccess(LlmModel model, long startedAt) {
        recordCall(model, SUCCESS, startedAt);
    }

    void recordFailure(LlmModel model, LlmException.Reason reason, long startedAt) {
        recordCall(model, tagOf(reason), startedAt);
    }

    private void recordCall(LlmModel model, String result, long startedAt) {
        meterRegistry.timer(CALLS, "provider", tagOf(model.provider()), "model", model.name(), "result", result)
                .record(Duration.ofNanos(System.nanoTime() - startedAt));
    }

    private static String tagOf(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
