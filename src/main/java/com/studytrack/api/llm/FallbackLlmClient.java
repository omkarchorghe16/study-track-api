package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Asks the providers one after another and returns the first answer. Any {@link LlmException} moves on to the next
 * one, and a provider paused by {@link LlmProviderPauses} is not asked at all. When all fail, the error names what happened with each.
 */
class FallbackLlmClient implements LlmClient {
    private static final Logger log = LoggerFactory.getLogger(FallbackLlmClient.class);

    private final List<LlmConnectionSettings> chain;
    private final LlmClientFactory factory;
    private final LlmProviderPauses pauses;
    private final LlmMetrics llmMetrics;
    private final LlmUsage llmUsage;
    private LlmConnectionSettings answered;

    FallbackLlmClient(List<LlmConnectionSettings> chain, LlmClientFactory factory,
                      LlmProviderPauses pauses, LlmMetrics llmMetrics, LlmUsage llmUsage) {
        this.llmUsage = llmUsage;
        this.pauses = pauses;
        this.llmMetrics = llmMetrics;
        this.chain = List.copyOf(chain);
        this.factory = factory;
    }

    @Override
    public LlmExtractionResult extract(LlmExtractionRequest request) {
        List<LlmException> failures = new ArrayList<>();
        List<LlmProvider> skipped = new ArrayList<>();
        for (LlmConnectionSettings connection : chain) {
            if (pauses.isPaused(connection.provider())) {
                skipped.add(connection.provider());
                continue;
            }
            long startedAt = System.nanoTime();
            try {
                LlmExtractionResult result = factory.createClient(connection).extract(request);
                llmMetrics.recordSuccess(connection.provider(), startedAt);
                llmUsage.recordAnswer(connection.provider(), result.inputTokens() + result.outputTokens());
                answered = connection;
                return result;
            } catch (LlmException exception) {
                log.warn("AI provider failed, trying the next one: provider={} reason={} httpStatus={}",
                        connection.provider(), exception.getReason(), LlmErrors.findHttpStatus(exception));
                llmMetrics.recordFailure(connection.provider(), exception.getReason(), startedAt);
                pauses.record(connection.provider(), exception);
                llmUsage.recordFailure(connection.provider(), exception);
                failures.add(exception);
            }
        }
        if (failures.isEmpty()) {
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "Every AI provider is busy or has reached its "
                    + "limit. A busy one is tried again after a minute, one at its daily limit tomorrow.");
        }
        throw summarize(failures, skipped);
    }

    /**
     * Settings problems are left out unless there is nothing else. A failure that smaller pieces would solve decides
     * the reason, as the caller can act on it whatever happened with the others.
     */
    private static LlmException summarize(List<LlmException> failures, List<LlmProvider> skipped) {
        List<LlmException> told = failures.stream()
                .filter(each -> each.getReason() != LlmException.Reason.CONFIGURATION).toList();
        if (told.isEmpty()) {
            told = failures;
        }
        LlmException main = told.stream().filter(LlmException::isSolvedBySplitting).findFirst().orElse(told.getFirst());
        if (told.size() == 1 && skipped.isEmpty()) {
            return main;
        }
        String message = told.stream().map(each -> each.getMessage().replaceAll("[.\\s]+$", "")).distinct().collect(Collectors.joining(". "));
        String paused = skipped.isEmpty() ? "" : ". Not asked, as it failed or reached its limit earlier: "
                + skipped.stream().map(LlmProvider::name).collect(Collectors.joining(", "));
        return new LlmException(main.getReason(), message + paused, main);
    }

    @Override
    public LlmConnectionSettings answeredBy(LlmConnectionSettings requested) {
        return answered == null ? requested : answered;
    }

    @Override
    public LlmConnectionCheck testConnection() {
        return factory.createClient(chain.getFirst()).testConnection();
    }
}
