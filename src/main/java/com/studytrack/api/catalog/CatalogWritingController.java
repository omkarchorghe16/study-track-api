package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogWritingDtos.RoleState;
import com.studytrack.api.catalog.CatalogWritingDtos.StartRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog/writing")
@Tag(name = "Catalog writing", description = "Writing pending topics and questions with AI in the background (admin only)")
public class CatalogWritingController {
    private final CatalogWritingService catalogWritingService;

    public CatalogWritingController(CatalogWritingService catalogWritingService) {
        this.catalogWritingService = catalogWritingService;
    }

    @GetMapping
    @Operation(summary = "What is saved and what is being written, per role")
    public List<RoleState> listStates() {
        return catalogWritingService.listStates();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Start writing what a role or topic is missing; does nothing when it runs already")
    public void start(@Valid @RequestBody StartRequest request) {
        catalogWritingService.start(request.trackId(), request.topicId(), Boolean.TRUE.equals(request.topicsOnly()));
    }

    @DeleteMapping("/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Stop a role's jobs, or one topic's, after the call each is waiting for; what is written is kept")
    public void stop(@PathVariable Long trackId, @RequestParam(required = false) Long topicId) {
        catalogWritingService.stop(trackId, topicId);
    }
}
