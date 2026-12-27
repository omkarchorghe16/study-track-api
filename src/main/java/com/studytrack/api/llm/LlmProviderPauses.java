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
 * Providers that failed and are not called for a while: until tomorrow when the day's limit is used up or the key or
 * model is wrong, else (busy, unreachable) for a minute. Kept in memory, so a restart tries them again, and so
 * does saving the provider switches.
 */
@Component
class LlmProviderPauses {
    static final Duration SHORT_PAUSE = Duration.ofMinutes(1);
    private static final Logger log = LoggerFactory.getLogger(LlmProviderPauses.class);

    private final Map<LlmProvider, Instant> pausedUntil = new ConcurrentHashMap<>();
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

    boolean isPaused(LlmProvider provider) {
        return findPausedUntil(provider) != null;
    }

    /** When the provider is asked again, or null when it is not paused. */
    Instant findPausedUntil(LlmProvider provider) {
        Instant until = pausedUntil.get(provider);
        return until != null && clock.instant().isBefore(until) ? until : null;
    }

    /** Failures that concern only one prompt or request leave the provider in use. */
    void record(LlmProvider provider, LlmException failure) {
        boolean configuration = failure.getReason() == LlmException.Reason.CONFIGURATION;
        if (!on || !configuration && failure.getReason() != LlmException.Reason.UNAVAILABLE) {
            return;
        }
        Instant until = configuration || failure.isDayLimit()
                ? LocalDate.now(clock).plusDays(1).atStartOfDay(clock.getZone()).toInstant()
                : clock.instant().plus(SHORT_PAUSE);
        pausedUntil.put(provider, until);
        log.warn("AI provider paused: provider={} until={} dayLimit={}", provider, until, failure.isDayLimit());
    }

    void clear() {
        pausedUntil.clear();
    }
}
