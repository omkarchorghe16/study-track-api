package com.studytrack.api.config;

import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Locale;

/** Counts and times the background jobs, so that one that keeps failing shows on the dashboard. */
@Component
public class JobMetrics {
    private static final String JOBS = "study.jobs";

    public enum Job { IMPORT, ROLE_WRITING, EXPLANATION_PREFILL, LESSON }

    public enum Result { COMPLETED, FAILED, STOPPED }

    private final MeterRegistry meterRegistry;

    public JobMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    /** {@code startedAt} is the {@link System#nanoTime()} at which the job began. */
    public void recordJob(Job job, Result result, long startedAt) {
        meterRegistry.timer(JOBS, "kind", tagOf(job), "result", tagOf(result))
                .record(Duration.ofNanos(System.nanoTime() - startedAt));
    }

    private static String tagOf(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
