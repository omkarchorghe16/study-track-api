package com.studytrack.api.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.NotNull;
import java.util.List;

/** Transport records of the catalog feature. */
public final class CatalogDtos {
    private CatalogDtos() {
    }

    public record CatalogTrackResponse(Long id, String name, String description, long topicCount) {
    }

    /** @param copiedTopicId id of the user's own topic when the user already added this one, else null */
    public record CatalogTopicResponse(Long id, Long trackId, String name, String description, String icon,
                                         long subtopicCount, long questionCount, Long copiedTopicId) {
    }

    /** Every track and topic, hidden ones included, for the admin page. */
    public record AdminCatalogTrackResponse(Long id, String name, String department,
                                            TopicsStatus topicsStatus, boolean visible,
                                            List<AdminCatalogTopicResponse> topics) {
    }

    public record AdminCatalogTopicResponse(Long id, String name, boolean visible, long questionCount) {
    }

    public record ApproveIdsRequest(@jakarta.validation.constraints.NotEmpty List<Long> ids) {
    }

    public record RenameTopicRequest(@NotBlank @Size(max = 120) String name) {
    }

    public record AddSubtopicRequest(@NotBlank @Size(max = 200) String name) {
    }

    public record AddTopicRequest(@NotBlank @Size(max = 120) String name, @Size(max = 1000) String description) {
    }

    public record VisibilityRequest(@NotNull Boolean visible) {
    }

    public record CatalogSubtopicNodeResponse(Long id, String name, List<CatalogSubtopicNodeResponse> children) {
    }

    /**
     * @param rowsRead     rows with data (not counting the header and blank lines)
     * @param rejectedRows why rows were skipped, one line each, at most the first 20
     */
    public record CatalogImportResponse(int rowsRead, int tracksAdded, int topicsAdded, int subtopicsAdded,
                                        int questionsAdded, int rejectedRowCount, List<String> rejectedRows) {
    }

    /** {@code ready} says the role is approved, so its topics can be added. */
    public record CatalogRoleSummary(Long id, String name, long topicCount, boolean ready) {
    }
}
