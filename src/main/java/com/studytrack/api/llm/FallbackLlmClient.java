package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * Asks the providers one after another and returns the first answer. Any {@link LlmException} moves on to the next
 * one. When all fail, the error reported is the first that is not a settings problem, else the first one.
 */
class FallbackLlmClient implements LlmClient {
    private static final Logger log = LoggerFactory.getLogger(FallbackLlmClient.class);

    private final List<LlmConnectionSettings> chain;
    private final LlmClientFactory factory;
    private LlmConnectionSettings answered;

    FallbackLlmClient(List<LlmConnectionSettings> chain, LlmClientFactory factory) {
        this.chain = List.copyOf(chain);
        this.factory = factory;
    }

    @Override
    public LlmExtractionResult extract(LlmExtractionRequest request) {
        LlmException failure = null;
        for (LlmConnectionSettings connection : chain) {
            try {
                LlmExtractionResult result = factory.createClient(connection).extract(request);
                answered = connection;
                return result;
            } catch (LlmException exception) {
                log.warn("AI provider failed, trying the next one: provider={} reason={}",
                        connection.provider(), exception.getReason());
                if (failure == null || failure.getReason() == LlmException.Reason.CONFIGURATION) {
                    failure = exception;
                }
            }
        }
        throw failure;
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
