package com.studytrack.api.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Models that failed and are not called for a while: until tomorrow when the day's limit is used up or the key or
 * model is wrong, for five minutes when they did not answer in time, else (busy, unreachable) for a minute. Kept in memory, so a restart tries them again, and so
 * does saving the provider switches.
 */
@Component
class LlmProviderPauses {
    static final Duration SHORT_PAUSE = Duration.ofMinutes(1);
    /** Longer, as every try costs the whole timeout. */
    static final Duration TIMEOUT_PAUSE = Duration.ofMinutes(5);
    private static final Logger log = LoggerFactory.getLogger(LlmProviderPauses.class);

    private final Map<LlmModel, Instant> pausedUntil = new ConcurrentHashMap<>();
    private final boolean on;
    private final Clock clock;

    @Autowired
    LlmProviderPauses(@Value("${app.llm.pause-failed-providers:true}") boolean on,
                      @Value("${app.time-zone:UTC}") String zone) {
        this(on, Clock.system(ZoneId.of(zone)));
    }

    LlmProviderPauses(boolean on, Clock clock) {
        this.on = on;
        this.clock = clock;
    }

    boolean isPaused(LlmModel model) {
        return findPausedUntil(model) != null;
    }

    /** When the model is asked again, or null when it is not paused. */
    Instant findPausedUntil(LlmModel model) {
        Instant until = pausedUntil.get(model);
        return until != null && clock.instant().isBefore(until) ? until : null;
    }

    /** Failures that concern only one prompt or request leave the model in use. */
    void record(LlmModel model, LlmException failure) {
        boolean configuration = failure.getReason() == LlmException.Reason.CONFIGURATION;
        if (!on || !configuration && failure.getReason() != LlmException.Reason.UNAVAILABLE) {
            return;
        }
        ZoneId zone = model.dayZone(clock.getZone());
        Instant until = configuration || failure.isDayLimit()
                ? LocalDate.ofInstant(clock.instant(), zone).plusDays(1).atStartOfDay(zone).toInstant()
                : clock.instant().plus(LlmErrors.isTimeout(failure) ? TIMEOUT_PAUSE : SHORT_PAUSE);
        pausedUntil.put(model, until);
        log.warn("AI model paused: provider={} model={} until={} dayLimit={}", model.provider(), model.name(), until, failure.isDayLimit());
    }

    void clear() {
        pausedUntil.clear();
    }
}
