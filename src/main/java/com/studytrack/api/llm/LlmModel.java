package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;

import java.time.ZoneId;

/** One model of a provider. Free limits are per model, so use and pauses are kept per model too. */
record LlmModel(LlmProvider provider, String name) {
    /** Gemini's daily quota starts again at midnight there. */
    private static final ZoneId GEMINI_ZONE = ZoneId.of("America/Los_Angeles");

    static LlmModel of(LlmConnectionSettings connection) {
        return new LlmModel(connection.provider(), connection.model());
    }

    /** Where the provider's day ends; {@code appZone} when it does not say. */
    ZoneId dayZone(ZoneId appZone) {
        return provider == LlmProvider.GEMINI ? GEMINI_ZONE : appZone;
    }
}
