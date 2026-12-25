package com.studytrack.api.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Providers that failed today (limit used up, unreachable, server or key error) and are not called again until
 * tomorrow. Kept in memory, so a restart tries them again, and so does saving the provider switches.
 */
@Component
class LlmProviderPauses {
    private static final Logger log = LoggerFactory.getLogger(LlmProviderPauses.class);

    private final Map<LlmProvider, LocalDate> pausedOn = new ConcurrentHashMap<>();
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
        return LocalDate.now(clock).equals(pausedOn.get(provider));
    }

    /** Failures that concern only one prompt or request leave the provider in use. */
    void record(LlmProvider provider, LlmException.Reason reason) {
        if (on && (reason == LlmException.Reason.UNAVAILABLE || reason == LlmException.Reason.CONFIGURATION)) {
            pausedOn.put(provider, LocalDate.now(clock));
            log.warn("AI provider paused for the rest of the day: provider={}", provider);
        }
    }

    void clear() {
        pausedOn.clear();
    }
}
