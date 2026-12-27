package com.studytrack.api.llm;

import com.studytrack.api.llm.LlmDtos.LlmExtractionRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.anything;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:llm-usage;MODE=PostgreSQL;DB_CLOSE_DELAY=-1")
@ActiveProfiles("test")
class LlmUsageTest {
    private static final LlmModel GEMINI = new LlmModel(LlmProvider.GEMINI, "g");
    private static final LlmModel GROQ = new LlmModel(LlmProvider.GROQ, "q");
    private static final LlmModel OPENAI = new LlmModel(LlmProvider.OPENAI, "o");

    private Instant now = Instant.parse("2026-12-26T20:00:00Z");
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private PlatformTransactionManager transactionManager;
    private LlmUsage usage;
    private final Clock clock = new Clock() {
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
    };

    @BeforeEach
    void startEmpty() {
        jdbcTemplate.update("DELETE FROM study_track.ai_provider_usage");
        usage = new LlmUsage(jdbcTemplate, transactionManager, clock);
    }

    @Test
    void aNewDayReplacesTheRowAndEveryCopyOfTheApiAddsToIt() {
        LlmUsage otherCopy = new LlmUsage(jdbcTemplate, transactionManager, clock);
        usage.recordRequest(GROQ, false);
        otherCopy.recordRequest(GROQ, true);
        usage.recordAnswer(GROQ, 300);
        assertEquals(new LlmUsage.Snapshot(2, 1, 300, null, null, null, null, null), otherCopy.find(GROQ));

        now = now.plus(Duration.ofDays(1));
        assertEquals(0, usage.find(GROQ).requests());
        usage.recordRequest(GROQ, false);

        assertEquals(new LlmUsage.Snapshot(1, 0, 0, null, null, null, null, null), usage.find(GROQ));
        assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM study_track.ai_provider_usage", Integer.class));
    }

    @Test
    void theLastProblemIsKeptUntilTheProviderAnswersOrTheDayEnds() {
        LlmException busy = new LlmException(LlmException.Reason.UNAVAILABLE, "high demand (HTTP 503)");
        usage.recordFailure(GEMINI, busy);
        assertEquals(LlmProviderProblem.BUSY, usage.find(GEMINI).lastFailure());
        assertEquals(now, usage.find(GEMINI).lastFailedAt());

        usage.recordFailure(GEMINI, LlmException.dayLimitReached("used up", null));
        usage.recordFailure(GEMINI, new LlmException(LlmException.Reason.REFUSED, "one prompt only"));
        assertEquals(LlmProviderProblem.DAY_LIMIT, usage.find(GEMINI).lastFailure());

        usage.recordAnswer(GEMINI, 5);
        assertNull(usage.find(GEMINI).lastFailure());

        usage.recordFailure(GEMINI, LlmException.dayLimitReached("used up", null));
        now = now.plus(Duration.ofDays(1));
        assertNull(usage.find(GEMINI).lastFailure());
        usage.recordRequest(GEMINI, false);
        assertNull(usage.find(GEMINI).lastFailure());
    }

    @Test
    void groqTellsItsLimitAndWhatIsLeftUntilItIsFullAgain() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-ratelimit-limit-requests", "1000");
        headers.set("x-ratelimit-remaining-requests", "977");
        headers.set("x-ratelimit-reset-requests", "2m59.56s");
        usage.readHeaders(GROQ, headers);
        usage.readHeaders(OPENAI, headers);

        assertEquals(1000, usage.find(GROQ).dailyLimit());
        assertEquals(977, usage.find(GROQ).remaining());
        assertNull(usage.find(OPENAI).dailyLimit());
        now = now.plus(Duration.ofMinutes(3));
        assertEquals(1000, usage.find(GROQ).remaining());
    }

    @Test
    void geminisLimitIsLearntWhenItIsReachedAndItsDayEndsAtMidnightPacific() {
        String body = """
                {"error":{"code":429,"message":"You exceeded your current quota","details":[{"violations":[
                {"quotaMetric":"m","quotaId":"GenerateRequestsPerMinutePerProjectPerModel-FreeTier","quotaValue":"5"},
                {"quotaMetric":"m","quotaId":"GenerateRequestsPerDayPerProjectPerModel-FreeTier",
                "quotaDimensions":{"model":"g"},"quotaValue":"20"}]}]}}""";
        RestClient.Builder builder = RestClient.builder().baseUrl("http://gemini.test");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).bufferContent().build();
        server.expect(anything()).andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON).body(body));
        builder.requestInterceptor(new LlmUsageInterceptor(GEMINI, usage));
        GeminiLlmClient client = new GeminiLlmClient(builder.build(), "g", 100);

        LlmException failure = assertThrows(LlmException.class,
                () -> client.extract(new LlmExtractionRequest("s", "u", Map.of(), null, null)));

        assertTrue(failure.isDayLimit(), "the client still reads the answer after the interceptor");
        LlmUsage.Snapshot today = usage.find(GEMINI);
        assertEquals(1, today.requests());
        assertEquals(1, today.failedRequests());
        assertEquals(20, today.dailyLimit());
        assertEquals(0, today.remaining());

        assertNull(usage.find(new LlmModel(LlmProvider.GEMINI, "g-lite")).dailyLimit(), "every model has its own limit");

        now = Instant.parse("2026-12-27T07:59:00Z");
        assertEquals(1, usage.find(GEMINI).requests());
        now = Instant.parse("2026-12-27T08:00:00Z");
        LlmUsage.Snapshot tomorrow = usage.find(GEMINI);
        assertEquals(0, tomorrow.requests());
        assertEquals(20, tomorrow.dailyLimit());
        assertNull(tomorrow.remaining());
    }
}
