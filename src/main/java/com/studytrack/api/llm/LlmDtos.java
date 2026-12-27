package com.studytrack.api.llm;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class LlmDtos {
    private LlmDtos() {
    }

    /**
     * One extraction call. {@code outputSchema} is the JSON Schema the answer must match; providers that
     * support structured output enforce it. For the one retry after an invalid answer,
     * {@code previousAnswer} holds that answer and {@code correction} says what was wrong with it.
     * {@code simple} asks for little thinking where the provider has a setting for it, which leaves room for the answer.
     */
    public record LlmExtractionRequest(
            String systemPrompt,
            String userPrompt,
            Map<String, Object> outputSchema,
            String previousAnswer,
            String correction,
            boolean simple) {

        public LlmExtractionRequest(String systemPrompt, String userPrompt, Map<String, Object> outputSchema,
                                    String previousAnswer, String correction) {
            this(systemPrompt, userPrompt, outputSchema, previousAnswer, correction, false);
        }

        public LlmExtractionRequest withCorrection(String answer, String correctionMessage) {
            return new LlmExtractionRequest(systemPrompt, userPrompt, outputSchema, answer, correctionMessage, simple);
        }

        public boolean isRetry() {
            return previousAnswer != null && correction != null;
        }
    }

    /** The model's text answer and the tokens the call used. */
    public record LlmExtractionResult(String text, long inputTokens, long outputTokens) {
    }

    public record LlmConnectionCheck(boolean ok, String message) {
    }

    /** Provider, model and base URL one client talks to. */
    public record LlmConnectionSettings(LlmProvider provider, String model, String baseUrl) {
    }

    /**
     * Body of PUT /settings/llm and POST /settings/llm/test. A blank {@code baseUrl} means the provider's
     * default; a missing {@code enabled} means true. API keys are not accepted here: they come from
     * {@code ANTHROPIC_API_KEY} / {@code OPENAI_API_KEY}.
     */
    public record LlmSettingsRequest(
            @NotNull LlmProvider provider,
            @NotBlank @Size(max = 100) String model,
            @Size(max = 500) String baseUrl,
            Boolean enabled) {
    }

    /** Body of PUT /settings/llm/providers: the providers to switch on; all others are switched off. */
    public record LlmProviderSwitchesRequest(@NotNull Set<LlmProvider> enabled) {
    }

    /**
     * The current user's LLM settings. {@code saved} is false while the defaults from
     * {@code application.yml} apply. {@code providers} lists every provider's defaults and whether its
     * API key is configured on the server (the key itself is never returned).
     */
    public record LlmSettingsResponse(
            LlmProvider provider,
            String model,
            String baseUrl,
            boolean enabled,
            boolean saved,
            List<LlmProviderResponse> providers,
            List<LlmProvider> fallbackOrder) {
    }

    public record LlmProviderResponse(
            LlmProvider provider,
            String defaultModel,
            String defaultBaseUrl,
            boolean apiKeyRequired,
            boolean apiKeyConfigured,
            boolean enabled) {
    }

    public record LlmConnectionTestResponse(boolean ok, String message, LlmProvider provider, String model) {
    }

    /**
     * What one model of a provider was asked today by every running copy of the API together.
     * {@code dailyLimit} and {@code remaining} are requests as the provider told at {@code toldAt}; null when it has not.
     * {@code lastFailure} is why the model could not answer, null once it answers again.
     */
    public record LlmUsageResponse(
            LlmProvider provider,
            String model,
            int requests,
            int failedRequests,
            long tokens,
            Integer dailyLimit,
            Integer remaining,
            Instant toldAt,
            LlmProviderProblem lastFailure,
            Instant lastFailedAt,
            Instant pausedUntil) {
    }
}
