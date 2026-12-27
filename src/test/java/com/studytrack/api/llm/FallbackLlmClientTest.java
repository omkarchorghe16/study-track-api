package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmConnectionSettings;
import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.ResourceAccessException;

import java.net.http.HttpTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FallbackLlmClientTest {
    private static final LlmConnectionSettings GEMINI = new LlmConnectionSettings(LlmProvider.GEMINI, "gemini-3.6-flash", "http://g");
    private static final LlmConnectionSettings LITE =
            new LlmConnectionSettings(LlmProvider.GEMINI, "gemini-3.5-flash-lite", "http://g");
    private static final LlmConnectionSettings GROQ =
            new LlmConnectionSettings(LlmProvider.GROQ, "openai/gpt-oss-120b", "http://q");
    private static final LlmExtractionRequest REQUEST = new LlmExtractionRequest("s", "u", Map.of(), null, null);

    private final FakeLlmClientFactory fake = new FakeLlmClientFactory();
    private final MutableClock clock = new MutableClock();
    private final LlmProviderPauses pauses = new LlmProviderPauses(true, clock);
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final LlmUsage usage = org.mockito.Mockito.mock(LlmUsage.class);
    private final FallbackLlmClient client = clientFor(GEMINI, GROQ);

    private FallbackLlmClient clientFor(LlmConnectionSettings... chain) {
        return new FallbackLlmClient(List.of(chain), fake, pauses,
                new LlmMetrics(meterRegistry, pauses, RestLlmClientFactoryTest.properties(null, null)), usage);
    }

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
        org.mockito.Mockito.verify(usage).recordFailure(org.mockito.ArgumentMatchers.eq(LlmModel.of(GEMINI)),
                org.mockito.ArgumentMatchers.any());
        org.mockito.Mockito.verify(usage).recordAnswer(org.mockito.ArgumentMatchers.eq(LlmModel.of(GROQ)),
                org.mockito.ArgumentMatchers.anyLong());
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

    @Test
    void aProviderAtItsDayLimitIsNotCalledAgainUntilTheNextDay() {
        fake.answerWith(request -> {
            if (fake.getCreatedFor().getLast().equals(GEMINI)) {
                throw LlmException.dayLimitReached("quota used up", null);
            }
            return "answer";
        });

        client.extract(REQUEST);
        clock.now = clock.now.plus(Duration.ofHours(1));
        client.extract(REQUEST);
        assertEquals(List.of(GEMINI, GROQ, GROQ), fake.getCreatedFor());

        clock.now = clock.now.plus(Duration.ofDays(1));
        client.extract(REQUEST);
        assertEquals(List.of(GEMINI, GROQ, GROQ, GEMINI, GROQ), fake.getCreatedFor());
    }

    @Test
    void aBusyProviderIsAskedAgainAfterAFewMinutes() {
        fake.answerWith(request -> {
            if (fake.getCreatedFor().size() == 1) {
                throw new LlmException(LlmException.Reason.UNAVAILABLE, "busy");
            }
            return "answer";
        });

        client.extract(REQUEST);
        client.extract(REQUEST);
        clock.now = clock.now.plus(LlmProviderPauses.SHORT_PAUSE);
        client.extract(REQUEST);

        assertEquals(List.of(GEMINI, GROQ, GROQ, GEMINI), fake.getCreatedFor());
    }

    @Test
    void theErrorSaysWhatHappenedWithEachAndThatSmallerPiecesCanHelp() {
        fake.answerWith(request -> {
            throw fake.getCreatedFor().getLast().equals(GEMINI)
                    ? LlmException.dayLimitReached("Gemini has reached its limit for today", null)
                    : new LlmException(LlmException.Reason.TRUNCATED, "Groq's answer was cut off");
        });

        LlmException both = assertThrows(LlmException.class, () -> client.extract(REQUEST));
        LlmException groqOnly = assertThrows(LlmException.class, () -> client.extract(REQUEST));

        assertEquals("Gemini has reached its limit for today. Groq's answer was cut off", both.getMessage());
        assertTrue(both.isSolvedBySplitting());
        assertEquals("Groq's answer was cut off. Not asked, as it failed or reached its limit earlier: gemini-3.6-flash",
                groqOnly.getMessage());
    }

    @Test
    void whenEveryProviderIsPausedNothingIsCalled() {
        fake.answerWith(request -> {
            throw new LlmException(LlmException.Reason.UNAVAILABLE, "quota used up");
        });
        assertThrows(LlmException.class, () -> client.extract(REQUEST));

        LlmException failure = assertThrows(LlmException.class, () -> client.extract(REQUEST));

        assertEquals(LlmException.Reason.UNAVAILABLE, failure.getReason());
        assertTrue(failure.getMessage().startsWith("Every AI provider"));
        assertEquals(2, fake.getCreatedFor().size());
    }

    @Test
    void everyGeminiModelIsAskedBeforeGroqAndOnlyTheOneAtItsLimitIsLeftOut() {
        FallbackLlmClient all = clientFor(GEMINI, LITE, GROQ);
        fake.answerWith(request -> {
            if (fake.getCreatedFor().getLast().equals(GEMINI)) {
                throw LlmException.dayLimitReached("quota used up", null);
            }
            return "answer";
        });

        all.extract(REQUEST);
        all.extract(REQUEST);

        assertEquals(List.of(GEMINI, LITE, LITE), fake.getCreatedFor());
        assertEquals(LITE, all.answeredBy(GEMINI));
        assertEquals(0, meterRegistry.get("ai.provider.paused").tag("provider", "gemini").gauge().value());
    }

    @Test
    void aPromptOneGeminiModelCannotAnswerGoesToTheNextProvider() {
        fake.answerWith(request -> {
            if (fake.getCreatedFor().getLast().equals(GEMINI)) {
                throw new LlmException(LlmException.Reason.TRUNCATED, "cut off");
            }
            return "answer";
        });

        clientFor(GEMINI, LITE, GROQ).extract(REQUEST);

        assertEquals(List.of(GEMINI, GROQ), fake.getCreatedFor());
    }

    @Test
    void aModelThatDoesNotAnswerInTimeIsLeftOutForFiveMinutes() {
        LlmModel model = LlmModel.of(GEMINI);
        pauses.record(model, LlmErrors.translateFailure("Gemini", new ResourceAccessException("no answer",
                new HttpTimeoutException("request timed out"))));

        assertEquals(clock.now.plus(LlmProviderPauses.TIMEOUT_PAUSE), pauses.findPausedUntil(model));
    }

    @Test
    void geminisDayEndsAtMidnightPacific() {
        LlmModel model = LlmModel.of(GEMINI);
        pauses.record(model, LlmException.dayLimitReached("quota used up", null));

        assertEquals(Instant.parse("2026-12-25T08:00:00Z"), pauses.findPausedUntil(model));
    }

    @Test
    void aFailureAboutOnePromptDoesNotPauseTheProvider() {
        fake.answerWith(request -> {
            throw new LlmException(LlmException.Reason.REFUSED, "declined");
        });

        assertThrows(LlmException.class, () -> client.extract(REQUEST));
        assertThrows(LlmException.class, () -> client.extract(REQUEST));

        assertEquals(List.of(GEMINI, GROQ, GEMINI, GROQ), fake.getCreatedFor());
    }

    @Test
    void everyProviderAskedIsMeasuredAndAPausedOneShows() {
        fake.answerWith(request -> {
            if (fake.getCreatedFor().size() == 1) {
                throw new LlmException(LlmException.Reason.UNAVAILABLE, "quota used up");
            }
            return "answer";
        });

        client.extract(REQUEST);

        assertEquals(1, meterRegistry.get("ai.calls").tags("provider", "gemini", "result", "unavailable").timer().count());
        assertEquals(1, meterRegistry.get("ai.calls").tags("provider", "groq", "result", "success").timer().count());
        assertEquals(0, meterRegistry.get("ai.provider.paused").tag("provider", "gemini").gauge().value());
        pauses.record(LlmModel.of(LITE), new LlmException(LlmException.Reason.UNAVAILABLE, "busy"));
        assertEquals(1, meterRegistry.get("ai.provider.paused").tag("provider", "gemini").gauge().value());
        assertEquals(0, meterRegistry.get("ai.provider.paused").tag("provider", "groq").gauge().value());
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-12-24T12:00:00Z");

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
