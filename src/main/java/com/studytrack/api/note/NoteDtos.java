package com.studytrack.api.note;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public final class NoteDtos {
    private NoteDtos() {
    }

    /** Without a kind a new entry is a note, and a changed one keeps its kind. */
    public record NoteRequest(
            NoteKind kind,
            @NotNull @Size(max = 200) String title,
            @NotNull @Size(max = 20000) String body,
            boolean done) {
    }

    public record NoteResponse(Long id, NoteKind kind, String title, String body, boolean done,
                               LocalDateTime createdAt, LocalDateTime updatedAt) {
    }
}
