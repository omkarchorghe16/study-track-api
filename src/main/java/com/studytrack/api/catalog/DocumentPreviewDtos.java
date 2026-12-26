package com.studytrack.api.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.util.List;

public final class DocumentPreviewDtos {
    private DocumentPreviewDtos() {
    }

    /**
     * One question found in the document, or (with a null {@code topic}) text the AI did not recognise as one.
     * {@code roles} are the roles that already have the topic; a topic or subtopic the catalog lacks is marked new.
     */
    public record PreviewItem(String topic, String subtopic, boolean newTopic, boolean newSubtopic, List<String> roles,
                              String questionHtml, String answerHtml) {
    }

    /** Whether the same file was read before; {@code hash} goes back when its questions are recorded. */
    public record FileCheck(String hash, String previewedAs, LocalDateTime previewedAt) {
    }

    /** The questions found in a whole file, in the order they were shown, as plain text. */
    public record PreviewedFile(@NotBlank @Size(max = 255) String fileName,
                                @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String hash,
                                @NotNull @Size(max = 3000) List<@NotNull String> questions) {
    }

    /** {@code index} of a question already known, and where: the catalog, another file, or earlier in this one. */
    public record Duplicate(int index, String source) {
    }

    public record DuplicateReport(List<Duplicate> duplicates) {
    }

    /** The items of one part; {@code parts} says how many there are in all. */
    public record DocumentPreviewResponse(int parts, List<PreviewItem> items) {
    }
}
