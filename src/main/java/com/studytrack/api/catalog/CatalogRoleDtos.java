package com.studytrack.api.catalog;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/** Requests and responses for adding roles with AI. */
public final class CatalogRoleDtos {

    private CatalogRoleDtos() {
    }

    public record AvailableRoleResponse(String name, String department) {
    }

    /** The department is only used for a role that is not listed. */
    public record NewRole(@NotBlank @Size(max = 120) String name, @Size(max = 80) String department) {
    }

    public record AddRolesRequest(@NotEmpty @Size(max = 150) List<@Valid NewRole> roles) {
    }

    public record SuggestRolesRequest(@NotBlank @Size(max = 500) String question) {
    }

    /** {@code active} says this instance has the role queued; a pending role that is not can be retried. */
    public record RoleProgressResponse(Long id, String name, TopicsStatus status, String message, boolean active) {
    }
}
