package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogRoleDtos.AddRolesRequest;
import com.studytrack.api.catalog.CatalogRoleDtos.AvailableRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.RoleProgressResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.SuggestRolesRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog/roles")
@Tag(name = "Catalog roles", description = "Adding roles with AI-written topics (admin only)")
public class CatalogRoleController {
    private final CatalogRoleService catalogRoleService;

    public CatalogRoleController(CatalogRoleService catalogRoleService) {
        this.catalogRoleService = catalogRoleService;
    }

    @GetMapping
    @Operation(summary = "Listed roles the catalog does not have yet, by department")
    public List<AvailableRoleResponse> listAvailableRoles() {
        return catalogRoleService.listAvailableRoles();
    }

    @PostMapping("/suggestions")
    @Operation(summary = "Ask the AI for roles to add; nothing is saved")
    @ApiResponse(responseCode = "409", description = "AI is switched off")
    @ApiResponse(responseCode = "424", description = "The AI failed or gave no usable answer")
    public List<AvailableRoleResponse> suggestRoles(@Valid @RequestBody SuggestRolesRequest request) {
        return catalogRoleService.suggestRoles(request);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Save roles, hidden until approved, and write their topics in the background")
    public List<RoleProgressResponse> addRoles(@Valid @RequestBody AddRolesRequest request) {
        return catalogRoleService.addRoles(request);
    }

    @GetMapping("/progress")
    @Operation(summary = "Roles whose topics are being written or could not be")
    public List<RoleProgressResponse> listProgress() {
        return catalogRoleService.listProgress();
    }

    @PostMapping("/{trackId}/topics")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Write a role's topics again")
    public RoleProgressResponse retryTopics(@PathVariable Long trackId) {
        return catalogRoleService.retryTopics(trackId);
    }
}
