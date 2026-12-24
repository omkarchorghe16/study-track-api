package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class FallbackLlmClientTest {
    private static final LlmConnectionSettings GEMINI = new LlmConnectionSettings(LlmProvider.GEMINI, "g", "http://g");
    private static final LlmConnectionSettings GROQ = new LlmConnectionSettings(LlmProvider.GROQ, "q", "http://q");
    private static final LlmExtractionRequest REQUEST = new LlmExtractionRequest("s", "u", Map.of(), null, null);

    private final FakeLlmClientFactory fake = new FakeLlmClientFactory();
    private final FallbackLlmClient client = new FallbackLlmClient(List.of(GEMINI, GROQ), fake);

    @BeforeEach
    void reset() {
        fake.reset();
    }

    @Test
    void theNextProviderAnswersWhenTheFirstFails() {
        fake.answerWith(request -> {
            if (fake.getCreatedFor().size() == 1) {
                throw new LlmException(LlmException.Reason.UNAVAILABLE, "quota used up");
            }
            return "answer";
        });

        assertEquals("answer", client.extract(REQUEST).text());
        assertEquals(List.of(GEMINI, GROQ), fake.getCreatedFor());
        assertEquals(GROQ, client.answeredBy(GEMINI));
    }

    @Test
    void whenAllFailAProviderErrorWinsOverASettingsError() {
        fake.answerWith(request -> {
            throw fake.getCreatedFor().size() == 1
                    ? new LlmException(LlmException.Reason.CONFIGURATION, "no such model")
                    : new LlmException(LlmException.Reason.UNAVAILABLE, "busy");
        });

        LlmException failure = assertThrows(LlmException.class, () -> client.extract(REQUEST));

        assertEquals("busy", failure.getMessage());
    }
}
