package com.studytrack.api.catalog;

import jakarta.validation.Valid;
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
     * {@code questionHtml} is the AI's clearer wording; {@code originalQuestionHtml} is the document's own, null when it
     * was kept. {@code roles} are the roles that already have the topic; a topic or subtopic the catalog lacks is marked new.
     */
    public record PreviewItem(String topic, String subtopic, boolean newTopic, boolean newSubtopic, List<String> roles,
                              String questionHtml, String originalQuestionHtml, String answerHtml,
                              String suggestedRole) {
    }

    /** Whether the same file was read before; {@code hash} goes back when its questions are recorded. */
    public record FileCheck(String hash, String previewedAs, LocalDateTime previewedAt) {
    }

    /**
     * The questions found in a whole file, in the order they were shown, as their HTML without pictures.
     * {@code questions} are in the document's wording; {@code clearer}, when sent, holds the AI's wording of each.
     */
    public record PreviewedFile(@NotBlank @Size(max = 255) String fileName,
                                @NotBlank @Pattern(regexp = "[0-9a-f]{64}") String hash,
                                @NotNull @Size(max = 3000) List<@NotNull String> questions,
                                @Size(max = 3000) List<@NotNull String> clearer) {
    }

    /**
     * {@code index} of a question seen before, and where. {@code blocked} ones are in the catalog or repeat within the
     * file, and are not saved; one seen only in another file that was read can still be saved.
     */
    public record Duplicate(int index, String source, boolean blocked) {
    }

    public record DuplicateReport(List<Duplicate> duplicates) {
    }

    /**
     * One question to save under a role's topic; a missing subtopic or topic is added to await approval.
     * {@code originalQuestionHtml} is the document's wording when {@code questionHtml} has a clearer one.
     */
    public record ImportedQuestion(@NotBlank @Size(max = 200) String role, @NotBlank @Size(max = 200) String topic,
                                   @Size(max = 200) String subtopic, @NotBlank String questionHtml, String originalQuestionHtml,
                                   String answerHtml) {
    }

    public record SaveRequest(@NotNull @Size(min = 1, max = 100) List<@NotNull @Valid ImportedQuestion> questions) {
    }

    public record SaveResult(int saved, int duplicates, List<String> rejected) {
    }

    /** The items of one part; {@code parts} says how many there are in all. */
    public record DocumentPreviewResponse(int parts, List<PreviewItem> items) {
    }
}
