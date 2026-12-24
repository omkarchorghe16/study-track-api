package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionCheck;
import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import com.studytrack.api.llm.LlmDtos.LlmExtractionResult;

/**
 * One LLM provider, called over HTTP with Spring {@code RestClient} (no vendor SDKs). Implementations
 * translate provider errors into {@link LlmException} and never log keys, prompts or answers.
 */
public interface LlmClient {

    /** Sends the prompt and returns the model's text answer, which should be JSON matching the request's schema. */
    LlmExtractionResult extract(LlmExtractionRequest request);

    /** The provider and model that gave the last answer; with fallback it can differ from the one asked for. */
    default LlmConnectionSettings answeredBy(LlmConnectionSettings requested) {
        return requested;
    }

    /** Checks that the service answers, the key is accepted and the model exists, without generating text. */
    LlmConnectionCheck testConnection();
}
