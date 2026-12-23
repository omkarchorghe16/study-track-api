package com.studytrack.api.report;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class ReportDtos {
    private ReportDtos() {
    }

    public record ReportRequest(@NotBlank @Size(max = 1000) String note) {
    }

    public record ReportResponse(Long id, Long itemId, String title, String note, Instant createdAt) {
    }
}
