package com.studytrack.api.llm;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;

/**
 * Calls to each AI provider with their result and duration, and which providers are paused for the day. A call that
 * falls back counts once for every provider asked.
 */
@Component
class LlmMetrics {
    private static final String CALLS = "ai.calls";
    private static final String PAUSED = "ai.provider.paused";
    private static final String SUCCESS = "success";

    private final MeterRegistry meterRegistry;

    LlmMetrics(MeterRegistry meterRegistry, LlmProviderPauses pauses) {
        this.meterRegistry = meterRegistry;
        for (LlmProvider provider : LlmProvider.values()) {
            Gauge.builder(PAUSED, pauses, current -> current.isPaused(provider) ? 1 : 0)
                    .tag("provider", tagOf(provider))
                    .register(meterRegistry);
        }
    }

    void recordSuccess(LlmProvider provider, long startedAt) {
        recordCall(provider, SUCCESS, startedAt);
    }

    void recordFailure(LlmProvider provider, LlmException.Reason reason, long startedAt) {
        recordCall(provider, tagOf(reason), startedAt);
    }

    private void recordCall(LlmProvider provider, String result, long startedAt) {
        meterRegistry.timer(CALLS, "provider", tagOf(provider), "result", result)
                .record(Duration.ofNanos(System.nanoTime() - startedAt));
    }

    private static String tagOf(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
