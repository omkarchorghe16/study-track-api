package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDraftDtos.ApproveRequest;
import com.studytrack.api.catalog.CatalogDraftDtos.ApproveDraftsResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftUpdateRequest;
import com.studytrack.api.catalog.CatalogDraftDtos.SubtopicCoverage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog")
@Tag(name = "Catalog drafts", description = "AI-drafted questions awaiting approval (admin only)")
public class CatalogDraftController {
    private final CatalogDraftService catalogDraftService;

    public CatalogDraftController(CatalogDraftService catalogDraftService) {
        this.catalogDraftService = catalogDraftService;
    }

    @GetMapping("/topics/{catalogTopicId}/coverage")
    @Operation(summary = "Questions per lowest-level subtopic")
    public List<SubtopicCoverage> listCoverage(@PathVariable Long catalogTopicId) {
        return catalogDraftService.listCoverage(catalogTopicId);
    }

    @PostMapping("/topics/{catalogTopicId}/subtopics/missing")
    @Operation(summary = "Add the subtopics the AI finds missing in a topic, to await approval")
    public List<String> addMissingSubtopics(@PathVariable Long catalogTopicId) {
        return catalogDraftService.addMissingSubtopics(catalogTopicId);
    }

    @PostMapping("/subtopics/{catalogSubtopicId}/drafts")
    @Operation(summary = "Write questions with AI, to await approval, without repeating the topic's",
            description = "count (1 to 20) limits how many; without it the AI writes 10 to 20.")
    public List<DraftResponse> generate(@PathVariable Long catalogSubtopicId,
                                        @RequestParam(required = false) Integer count) {
        return catalogDraftService.generate(catalogSubtopicId, count);
    }

    @GetMapping("/topics/{catalogTopicId}/drafts")
    @Operation(summary = "Drafts of a catalog topic")
    public List<DraftResponse> listDrafts(@PathVariable Long catalogTopicId) {
        return catalogDraftService.listDrafts(catalogTopicId);
    }

    @PutMapping("/drafts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Edit a draft")
    public void update(@PathVariable Long id, @Valid @RequestBody DraftUpdateRequest request) {
        catalogDraftService.update(id, request);
    }

    @DeleteMapping("/drafts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Throw a draft away")
    public void delete(@PathVariable Long id) {
        catalogDraftService.delete(id);
    }

    @PostMapping("/drafts/approve")
    @Operation(summary = "Publish drafts")
    public ApproveDraftsResponse approve(@Valid @RequestBody ApproveRequest request) {
        return catalogDraftService.approve(request.ids());
    }
}
