package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogRoleDtos.AddRoleRequest;
import com.studytrack.api.catalog.CatalogRoleDtos.AddedRoleResponse;
import com.studytrack.api.catalog.CatalogRoleDtos.RoleSuggestionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog/roles")
@Tag(name = "Catalog roles", description = "New roles with AI (admin only)")
public class CatalogRoleController {
    private final CatalogRoleService catalogRoleService;

    public CatalogRoleController(CatalogRoleService catalogRoleService) {
        this.catalogRoleService = catalogRoleService;
    }

    @PostMapping("/suggestions")
    @Operation(summary = "Ask the AI for roles the catalog does not have yet")
    @ApiResponse(responseCode = "409", description = "AI is switched off or has no key")
    @ApiResponse(responseCode = "424", description = "The AI failed or gave no usable answer")
    public List<RoleSuggestionResponse> suggestRoles() {
        return catalogRoleService.suggestRoles();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a role with AI-written topics and subtopics, hidden until approved")
    @ApiResponse(responseCode = "409", description = "The role exists already, or AI is switched off")
    @ApiResponse(responseCode = "424", description = "The AI failed or gave no usable answer")
    public AddedRoleResponse addRole(@Valid @RequestBody AddRoleRequest request) {
        return catalogRoleService.addRole(request);
    }
}
