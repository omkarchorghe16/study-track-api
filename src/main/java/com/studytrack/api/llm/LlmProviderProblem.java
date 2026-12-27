package com.studytrack.api.llm;

/** Why an AI provider could not answer, apart from failures that concern one prompt only. */
public enum LlmProviderProblem {
    /** It said that the day's limit is used up. */
    DAY_LIMIT,
    /** Overloaded, too many requests in a short time, or not reachable; it usually passes soon. */
    BUSY,
    /** Wrong or missing key, or unknown model or address. */
    SETTINGS;

    /** Null when the failure says nothing about the provider itself. */
    static LlmProviderProblem of(LlmException failure) {
        if (failure.isDayLimit()) {
            return DAY_LIMIT;
        }
        return switch (failure.getReason()) {
            case UNAVAILABLE -> BUSY;
            case CONFIGURATION -> SETTINGS;
            default -> null;
        };
    }
}
