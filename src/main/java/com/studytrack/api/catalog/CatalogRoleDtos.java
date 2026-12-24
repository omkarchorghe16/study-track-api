package com.studytrack.api.catalog;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Requests and responses for adding roles with AI. */
public final class CatalogRoleDtos {

    private CatalogRoleDtos() {
    }

    public record RoleSuggestionResponse(String name, String description) {
    }

    public record AddRoleRequest(@NotBlank @Size(max = 120) String name, @Size(max = 1000) String description) {
    }

    public record AddedRoleResponse(Long id, String name, int topics, int subtopics) {
    }
}
