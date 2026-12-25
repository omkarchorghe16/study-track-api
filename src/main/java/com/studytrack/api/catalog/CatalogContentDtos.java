package com.studytrack.api.catalog;

import com.studytrack.api.item.Difficulty;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public final class CatalogContentDtos {
    private CatalogContentDtos() {
    }

    public record ContentQuestion(Long id, String question, String answer, String explanation, String codeExample,
                                  Difficulty difficulty, QuestionType type, boolean draft, boolean visible) {
    }

    public record ContentSubtopic(Long catalogSubtopicId, String path, boolean visible, boolean pending,
                                  List<ContentQuestion> questions) {
    }

    public record PendingSubtopic(Long catalogSubtopicId, String role, String topic, String name, long questions) {
    }

    /** The questions of one subtopic that wait for approval. */
    public record PendingQuestions(Long catalogSubtopicId, String role, String topic, String name,
                                   List<ContentQuestion> questions) {
    }

    public record ApproveSubtopicsRequest(@NotEmpty List<Long> ids) {
    }

    public record DraftCountResponse(long drafts) {
    }

    /** @param added questions copied; {@code skipped} have a subtopic the user's topic does not have */
    public record SyncResponse(int added, int skipped) {
    }
}
