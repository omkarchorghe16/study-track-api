package com.studytrack.api.catalog;

import com.studytrack.api.item.Difficulty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class CatalogDraftDtos {
    private CatalogDraftDtos() {
    }

    /** One lowest-level subtopic and how many questions it has. */
    public record SubtopicCoverage(Long catalogSubtopicId, String path, long published, long drafts) {
    }

    public record DraftResponse(Long id, Long catalogSubtopicId, String path, QuestionType type, Difficulty difficulty,
                                String question, String answer, String explanation, String codeExample,
                                List<String> options, Integer correctOption, String aiModel) {
    }

    /**
     * @param options       the options of a multiple-choice question; null leaves them and the right one as they are
     * @param correctOption position of the right option, from 0; needed with {@code options}
     */
    public record DraftUpdateRequest(@NotNull Difficulty difficulty, @NotBlank @Size(max = 4000) String question,
                                     @NotBlank @Size(max = 20000) String answer, @Size(max = 20000) String explanation,
                                     @Size(max = 20000) String codeExample,
                                     @Size(max = 6) List<@NotBlank @Size(max = 500) String> options,
                                     Integer correctOption) {
    }

    public record ApproveRequest(@NotEmpty List<Long> ids) {
    }

    /** @param addedToMyTopics copies added to the admin's own topic, when they added it from the catalog */
    public record ApproveDraftsResponse(int approved, int addedToMyTopics) {
    }
}
