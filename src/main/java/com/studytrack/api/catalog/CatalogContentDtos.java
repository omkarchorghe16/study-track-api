package com.studytrack.api.catalog;

import com.studytrack.api.item.Difficulty;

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

    public record DraftCountResponse(long drafts) {
    }

    /** @param added questions copied; {@code skipped} have a subtopic the user's topic does not have */
    public record SyncResponse(int added, int skipped) {
    }
}
