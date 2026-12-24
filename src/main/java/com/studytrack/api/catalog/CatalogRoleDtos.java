package com.studytrack.api.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Requests and responses for adding roles with AI. */
public final class CatalogRoleDtos {

    private CatalogRoleDtos() {
    }

    public record AvailableRoleResponse(String name, String department) {
    }

    /** The department is only used for a role that is not listed. */
    public record AddRoleRequest(@NotBlank @Size(max = 120) String name, @Size(max = 1000) String description,
                                 @Size(max = 80) String department) {
    }

    public record SuggestRolesRequest(@NotBlank @Size(max = 500) String question) {
    }

    public record AddedRoleResponse(Long id, String name, int topics, int subtopics) {
    }
}
