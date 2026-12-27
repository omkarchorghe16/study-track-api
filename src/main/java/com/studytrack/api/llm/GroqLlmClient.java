package com.studytrack.api.llm;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;

/**
 * Groq's OpenAI-compatible Chat Completions API (base URL {@code https://api.groq.com/openai}). Requests and
 * answers have the OpenAI shape; the differences are handled here:
 * <ul>
 *   <li>A rate-limited call (HTTP 429, usually the free tier's tokens per minute) waits for the
 *       {@code Retry-After} time and is sent again, up to {@value #MAX_RATE_LIMIT_WAITS} times, so a long document is
 *       processed slowly instead of failing. A wait over {@value #MAX_WAIT_SECONDS} s means a longer limit (such as
 *       the day's) and fails at once, so the next provider is asked.</li>
 *   <li>When the model's output does not match the JSON Schema, Groq answers HTTP 400
 *       {@code json_validate_failed} instead of returning the text. That is sent once more (generation varies),
 *       then reported as {@link LlmException.Reason#INVALID_ANSWER}, so the import skips this part only.</li>
 *   <li>Model ids contain a slash ({@code openai/gpt-oss-120b}), so the connection test looks the model up
 *       in {@code GET /v1/models} instead of calling {@code GET /v1/models/{model}}.</li>
 * </ul>
 */
public class GroqLlmClient extends OpenAiLlmClient {
    static final int MAX_RATE_LIMIT_WAITS = 3;
    static final long MAX_WAIT_SECONDS = 60;
    private static final Duration DEFAULT_WAIT = Duration.ofSeconds(10);

    /** Waits between rate-limited attempts; tests pass one that does not sleep. */
    @FunctionalInterface
    interface RateLimitPause {
        void pauseFor(Duration wait) throws InterruptedException;
    }

    private final RateLimitPause rateLimitPause;

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ModelList(List<ModelEntry> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record ModelEntry(String id) {
    }

    /** {@code restClient} must already carry the base URL, timeouts and the bearer token. */
    public GroqLlmClient(RestClient restClient, String model, int maxOutputTokens) {
        this(restClient, model, maxOutputTokens, wait -> Thread.sleep(wait.toMillis()));
    }

    GroqLlmClient(RestClient restClient, String model, int maxOutputTokens, RateLimitPause rateLimitPause) {
        super(restClient, "Groq", model, maxOutputTokens);
        this.rateLimitPause = rateLimitPause;
    }

    /** Only the gpt-oss models take the setting. */
    @Override
    protected String reasoningEffort(LlmExtractionRequest request) {
        return request.simple() && getModel().startsWith("openai/gpt-oss") ? "low" : null;
    }

    @Override
    protected ChatResponse sendChatRequest(ChatRequest body) {
        int waits = 0;
        boolean resentInvalidJson = false;
        while (true) {
            try {
                return super.sendChatRequest(body);
            } catch (HttpClientErrorException.TooManyRequests rateLimited) {
                Duration wait = readRetryAfter(rateLimited);
                if (waits == MAX_RATE_LIMIT_WAITS || wait.toSeconds() > MAX_WAIT_SECONDS) {
                    throw rateLimited;
                }
                waits++;
                pauseFor(wait);
            } catch (HttpClientErrorException.BadRequest badRequest) {
                if (!isJsonValidationFailure(badRequest)) {
                    throw badRequest;
                }
                if (resentInvalidJson) {
                    throw new LlmException(LlmException.Reason.INVALID_ANSWER,
                            "Groq could not produce valid JSON for this part of the document", badRequest);
                }
                resentInvalidJson = true;
            }
        }
    }

    /** Groq's error code when the generated text does not match the requested JSON Schema. */
    private static boolean isJsonValidationFailure(HttpClientErrorException badRequest) {
        return badRequest.getResponseBodyAsString().contains("json_validate_failed");
    }

    @Override
    public LlmConnectionCheck testConnection() {
        try {
            ModelList models = getRestClient().get().uri("/v1/models").retrieve().body(ModelList.class);
            boolean modelFound = models != null && models.data() != null
                    && models.data().stream().anyMatch(entry -> getModel().equals(entry.id()));
            if (!modelFound) {
                return new LlmConnectionCheck(false,
                        "Connected to Groq, but model " + getModel() + " is not in your account's model list");
            }
            return new LlmConnectionCheck(true, "Connected to Groq; model " + getModel() + " is available");
        } catch (RestClientException exception) {
            return new LlmConnectionCheck(false, LlmErrors.translateFailure(getProviderName(), exception).getMessage());
        }
    }

    private void pauseFor(Duration wait) {
        try {
            rateLimitPause.pauseFor(wait);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "The wait for Groq's rate limit was interrupted",
                    exception);
        }
    }

    /** Seconds from the {@code Retry-After} header; a missing or unreadable value waits 10 s. */
    static Duration readRetryAfter(HttpClientErrorException rateLimited) {
        HttpHeaders headers = rateLimited.getResponseHeaders();
        String retryAfter = headers == null ? null : headers.getFirst(HttpHeaders.RETRY_AFTER);
        if (retryAfter == null || retryAfter.isBlank()) {
            return DEFAULT_WAIT;
        }
        try {
            double seconds = Double.parseDouble(retryAfter.strip());
            long waitMillis = (long) Math.ceil(Math.max(seconds, 1) * 1000);
            return Duration.ofMillis(waitMillis);
        } catch (NumberFormatException exception) {
            return DEFAULT_WAIT;
        }
    }
}
