package com.studytrack.api.config;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JobMetricsTest {
    private final SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
    private final JobMetrics jobMetrics = new JobMetrics(meterRegistry);

    @Test
    void jobsAreCountedByKindAndResult() {
        long startedAt = System.nanoTime();

        jobMetrics.recordJob(JobMetrics.Job.ROLE_WRITING, JobMetrics.Result.FAILED, startedAt);
        jobMetrics.recordJob(JobMetrics.Job.ROLE_WRITING, JobMetrics.Result.FAILED, startedAt);
        jobMetrics.recordJob(JobMetrics.Job.IMPORT, JobMetrics.Result.COMPLETED, startedAt);

        assertEquals(2, meterRegistry.get("study.jobs").tags("kind", "role_writing", "result", "failed").timer().count());
        assertEquals(1, meterRegistry.get("study.jobs").tags("kind", "import", "result", "completed").timer().count());
    }
}
