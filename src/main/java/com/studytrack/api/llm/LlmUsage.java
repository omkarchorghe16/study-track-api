package com.studytrack.api.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What each AI provider was asked today, and its daily limit as far as the provider tells. Groq sends its limit and
 * what is left with every answer. Gemini names its limit only once it is reached, so until then only our own count is
 * known. Table {@code ai_provider_usage} has one row per provider, which the first request of a new day starts again,
 * so nothing piles up. Every running copy of the API adds to the same row. A failure to count never fails the AI call.
 */
@Component
class LlmUsage {
    private static final Logger log = LoggerFactory.getLogger(LlmUsage.class);
    /** Gemini's daily quota starts again at midnight there. */
    private static final ZoneId GEMINI_ZONE = ZoneId.of("America/Los_Angeles");
    private static final Pattern DURATION_PART = Pattern.compile("(\\d+(?:\\.\\d+)?)(ms|d|h|m|s)");
    /** One violation in Gemini's 429 answer: {@code "quotaId": "GenerateRequestsPerDay...", ..., "quotaValue": "20"}. */
    private static final Pattern GEMINI_DAY_QUOTA = Pattern.compile(
            "\"quotaId\"\\s*:\\s*\"GenerateRequestsPerDay[^\"]*\"[^\\[\\]]*?\"quotaValue\"\\s*:\\s*\"(\\d{1,9})\"");

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate ownTransaction;
    private final Clock clock;

    @Autowired
    LlmUsage(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager,
             @Value("${app.time-zone:UTC}") String zone) {
        this(jdbcTemplate, transactionManager, Clock.system(ZoneId.of(zone)));
    }

    LlmUsage(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager, Clock clock) {
        this.jdbcTemplate = jdbcTemplate;
        // Of its own, so that the count stays when the caller's work is rolled back.
        this.ownTransaction = new TransactionTemplate(transactionManager);
        this.ownTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.clock = clock;
    }

    /**
     * {@code dailyLimit} and {@code remaining} are requests, null when the provider has not told; {@code toldAt} is
     * when it did.
     */
    record Snapshot(int requests, int failedRequests, long tokens, Integer dailyLimit, Integer remaining,
                    Instant toldAt, LlmProviderProblem lastFailure, Instant lastFailedAt) {
        private static final Snapshot NONE = new Snapshot(0, 0, 0, null, null, null, null, null);
    }

    void recordRequest(LlmProvider provider, boolean failed) {
        change(provider, () -> jdbcTemplate.update("""
                UPDATE study_track.ai_provider_usage
                SET requests = requests + 1, failed_requests = failed_requests + ? WHERE provider = ?""",
                failed ? 1 : 0, provider.name()));
    }

    /** Adds the tokens of an answer, which also shows that an earlier problem has passed. */
    void recordAnswer(LlmProvider provider, long tokens) {
        change(provider, () -> jdbcTemplate.update("""
                UPDATE study_track.ai_provider_usage
                SET tokens = tokens + ?, last_failure = NULL, last_failed_at = NULL WHERE provider = ?""",
                tokens, provider.name()));
    }

    /** Keeps why the provider could not answer; failures that concern one prompt only are left out. */
    void recordFailure(LlmProvider provider, LlmException failure) {
        LlmProviderProblem problem = LlmProviderProblem.of(failure);
        if (problem != null) {
            change(provider, () -> jdbcTemplate.update("""
                    UPDATE study_track.ai_provider_usage SET last_failure = ?, last_failed_at = ? WHERE provider = ?""",
                    problem.name(), clock.instant().atOffset(ZoneOffset.UTC), provider.name()));
        }
    }

    /** Groq's request headers are about the day; other providers use the same names for other periods. */
    void readHeaders(LlmProvider provider, HttpHeaders headers) {
        Integer limit = readNumber(headers.getFirst("x-ratelimit-limit-requests"));
        Integer left = readNumber(headers.getFirst("x-ratelimit-remaining-requests"));
        if (provider == LlmProvider.GROQ && limit != null && left != null) {
            Instant now = clock.instant();
            saveLimit(provider, limit, left, now.plus(readDuration(headers.getFirst("x-ratelimit-reset-requests"))));
        }
    }

    /** Learns Gemini's daily limit from the answer that says it is reached. */
    void readLimitAnswer(LlmProvider provider, String body) {
        Matcher quota = GEMINI_DAY_QUOTA.matcher(body);
        if (provider == LlmProvider.GEMINI && quota.find()) {
            Instant tomorrow = today(provider).plusDays(1).atStartOfDay(GEMINI_ZONE).toInstant();
            saveLimit(provider, Integer.parseInt(quota.group(1)), 0, tomorrow);
        }
    }

    Snapshot find(LlmProvider provider) {
        return jdbcTemplate.query("""
                SELECT usage_date, requests, failed_requests, tokens, daily_limit, remaining, told_at, refilled_at,
                       last_failure, last_failed_at
                FROM study_track.ai_provider_usage WHERE provider = ?""", (row, number) -> {
            boolean current = !row.getObject("usage_date", LocalDate.class).isBefore(today(provider));
            Integer limit = row.getObject("daily_limit", Integer.class);
            OffsetDateTime refilledAt = row.getObject("refilled_at", OffsetDateTime.class);
            OffsetDateTime toldAt = row.getObject("told_at", OffsetDateTime.class);
            Integer remaining = row.getObject("remaining", Integer.class);
            String failure = current ? row.getString("last_failure") : null;
            OffsetDateTime failedAt = current ? row.getObject("last_failed_at", OffsetDateTime.class) : null;
            if (refilledAt != null && !clock.instant().isBefore(refilledAt.toInstant())) {
                // Google does not say what is left on a new day, so from then on our own count is all there is.
                remaining = provider == LlmProvider.GEMINI ? null : limit;
            }
            return new Snapshot(current ? row.getInt("requests") : 0, current ? row.getInt("failed_requests") : 0,
                    current ? row.getLong("tokens") : 0, limit, remaining,
                    toldAt == null ? null : toldAt.toInstant(),
                    failure == null ? null : LlmProviderProblem.valueOf(failure),
                    failedAt == null ? null : failedAt.toInstant());
        }, provider.name()).stream().findFirst().orElse(Snapshot.NONE);
    }

    private void saveLimit(LlmProvider provider, int limit, int remaining, Instant refilledAt) {
        change(provider, () -> jdbcTemplate.update("""
                UPDATE study_track.ai_provider_usage
                SET daily_limit = ?, remaining = ?, told_at = ?, refilled_at = ? WHERE provider = ?""",
                limit, remaining, clock.instant().atOffset(ZoneOffset.UTC), refilledAt.atOffset(ZoneOffset.UTC),
                provider.name()));
    }

    /** Changes the provider's row, which is first made, or started again when it is of an earlier day. */
    private void change(LlmProvider provider, Runnable update) {
        try {
            LocalDate day = today(provider);
            addRow(provider, day);
            ownTransaction.executeWithoutResult(status -> {
                jdbcTemplate.update("""
                        UPDATE study_track.ai_provider_usage
                        SET usage_date = ?, requests = 0, failed_requests = 0, tokens = 0, last_failure = NULL,
                            last_failed_at = NULL
                        WHERE provider = ? AND usage_date < ?""", day, provider.name(), day);
                update.run();
            });
        } catch (DataAccessException | TransactionException exception) {
            log.warn("AI usage not counted: provider={} exceptionType={}", provider, exception.getClass().getSimpleName());
        }
    }

    private void addRow(LlmProvider provider, LocalDate day) {
        try {
            ownTransaction.executeWithoutResult(status -> jdbcTemplate.update("""
                    INSERT INTO study_track.ai_provider_usage (provider, usage_date)
                    SELECT ?, ? WHERE NOT EXISTS (SELECT 1 FROM study_track.ai_provider_usage WHERE provider = ?)""",
                    provider.name(), day, provider.name()));
        } catch (DuplicateKeyException exception) {
            log.debug("Another request added the row first: provider={}", provider);
        }
    }

    private LocalDate today(LlmProvider provider) {
        return LocalDate.ofInstant(clock.instant(), provider == LlmProvider.GEMINI ? GEMINI_ZONE : clock.getZone());
    }

    private static Integer readNumber(String value) {
        return value != null && value.strip().matches("\\d{1,9}") ? Integer.valueOf(value.strip()) : null;
    }

    /** Groq writes "2m59.56s" or "7.66s"; nothing readable means no wait. */
    static Duration readDuration(String value) {
        Duration total = Duration.ZERO;
        Matcher part = DURATION_PART.matcher(value == null ? "" : value);
        while (part.find()) {
            double millis = switch (part.group(2)) {
                case "ms" -> 1;
                case "s" -> 1_000;
                case "m" -> 60_000;
                case "h" -> 3_600_000;
                default -> 86_400_000;
            };
            total = total.plusMillis((long) (Double.parseDouble(part.group(1)) * millis));
        }
        return total;
    }
}
