package com.studytrack.api.llm;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;

/**
 * Settings under {@code app.llm.*}; defaults and environment variables are in {@code application.yml}.
 * A user's saved settings (table {@code llm_settings}) choose provider, model and base URL; these are
 * the defaults. API keys exist only here, read from the environment, and are never stored or returned.
 *
 * @param fallbackOrder    providers tried one after another for every AI call; those without a key are skipped
 * @param provider         provider used when the user has saved no settings
 * @param timeout          read timeout of one LLM call (connect timeout is 10 seconds)
 * @param maxChunkTokens   largest document chunk sent in one call, estimated at 4 characters per token
 * @param maxChunksPerJob  documents that need more chunks are rejected, which caps the cost of one import
 * @param maxOutputTokens  {@code max_tokens} of one call
 * @param retryDelay       pause before the one retry of a rate-limited or failed (5xx, timeout) call
 */
@Validated
@ConfigurationProperties("app.llm")
public record LlmProperties(
        @NotNull LlmProvider provider,
        @NotNull Duration timeout,
        @Positive int maxChunkTokens,
        @Positive int maxChunksPerJob,
        @Positive int maxOutputTokens,
        @NotNull Duration retryDelay,
        @Valid @NotNull Anthropic anthropic,
        @Valid @NotNull OpenAi openai,
        @Valid @NotNull Groq groq,
        @Valid @NotNull Ollama ollama,
        @Valid @NotNull Gemini gemini,
        List<LlmProvider> fallbackOrder) {

    /** Empty means no fallback: only the provider in the user's settings is asked. */
    public LlmProperties {
        fallbackOrder = fallbackOrder == null ? List.of() : List.copyOf(fallbackOrder);
    }

    /**
     * @param effort {@code output_config.effort} sent with each call (low, medium, high, ...); blank omits it
     */
    public record Anthropic(@NotBlank String baseUrl, @NotBlank String model, String apiKey, String effort) {
    }

    public record OpenAi(@NotBlank String baseUrl, @NotBlank String model, String apiKey) {
    }

    /**
     * Groq's OpenAI-compatible API. Its own chunk and output limits keep one call (input plus
     * {@code max_completion_tokens}) inside the free tier's tokens-per-minute limit.
     *
     * @param maxChunkTokens  replaces {@code app.llm.max-chunk-tokens} for Groq imports
     * @param maxOutputTokens replaces {@code app.llm.max-output-tokens} for Groq calls
     */
    public record Groq(@NotBlank String baseUrl, @NotBlank String model, String apiKey,
                       @Positive int maxChunkTokens, @Positive int maxOutputTokens) {
    }

    /** @param contextTokens {@code num_ctx} for the model; chunk plus answer must fit */
    public record Ollama(@NotBlank String baseUrl, @NotBlank String model, @PositiveOrZero int contextTokens) {
    }

    /**
     * @param fallbackModels asked one after another when {@code model} fails, before the next provider: every model
     *                       has its own free limit
     * @param timeout        replaces {@code app.llm.timeout}, so that a model that hangs leaves time for the next one
     */
    public record Gemini(@NotBlank String baseUrl, @NotBlank String model, String apiKey,
                         List<String> fallbackModels, @NotNull Duration timeout) {
        public Gemini {
            fallbackModels = fallbackModels == null ? List.of()
                    : fallbackModels.stream().map(String::strip).filter(each -> !each.isEmpty()).toList();
        }
    }

    public String defaultModel(LlmProvider llmProvider) {
        return switch (llmProvider) {
            case ANTHROPIC -> anthropic.model();
            case OPENAI -> openai.model();
            case GROQ -> groq.model();
            case OLLAMA -> ollama.model();
            case GEMINI -> gemini.model();
        };
    }

    /** The provider's models in the order they are asked. */
    public List<String> models(LlmProvider llmProvider) {
        Stream<String> others = llmProvider == LlmProvider.GEMINI ? gemini.fallbackModels().stream() : Stream.empty();
        return Stream.concat(Stream.of(defaultModel(llmProvider)), others).distinct().toList();
    }

    /** Read timeout of one call to this provider. */
    public Duration timeout(LlmProvider llmProvider) {
        return llmProvider == LlmProvider.GEMINI ? gemini.timeout() : timeout;
    }

    public String defaultBaseUrl(LlmProvider llmProvider) {
        return switch (llmProvider) {
            case ANTHROPIC -> anthropic.baseUrl();
            case OPENAI -> openai.baseUrl();
            case GROQ -> groq.baseUrl();
            case OLLAMA -> ollama.baseUrl();
            case GEMINI -> gemini.baseUrl();
        };
    }

    /** The key from the environment, or null; Ollama needs none. */
    public String apiKey(LlmProvider llmProvider) {
        String apiKey = switch (llmProvider) {
            case ANTHROPIC -> anthropic.apiKey();
            case OPENAI -> openai.apiKey();
            case GROQ -> groq.apiKey();
            case OLLAMA -> null;
            case GEMINI -> gemini.apiKey();
        };
        return apiKey == null || apiKey.isBlank() ? null : apiKey.strip();
    }

    /** Largest document chunk for one call to this provider. */
    public int maxChunkTokens(LlmProvider llmProvider) {
        return llmProvider == LlmProvider.GROQ ? groq.maxChunkTokens() : maxChunkTokens;
    }

    /** {@code max_tokens} of one call to this provider. */
    public int maxOutputTokens(LlmProvider llmProvider) {
        return llmProvider == LlmProvider.GROQ ? groq.maxOutputTokens() : maxOutputTokens;
    }
}
