package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogContentDtos.PendingSubtopic;
import com.studytrack.api.catalog.CatalogContentDtos.SubtopicRow;
import com.studytrack.api.catalog.CatalogContentDtos.PendingQuestions;
import com.studytrack.api.catalog.CatalogContentDtos.ApproveSubtopicsRequest;
import com.studytrack.api.catalog.CatalogContentDtos.ContentQuestion;
import com.studytrack.api.catalog.CatalogContentDtos.ContentSubtopic;
import com.studytrack.api.catalog.CatalogContentDtos.DraftCountResponse;
import com.studytrack.api.catalog.CatalogContentDtos.FoundQuestions;
import com.studytrack.api.catalog.CatalogContentDtos.SyncResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.ApproveDraftsResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftUpdateRequest;
import com.studytrack.api.catalog.CatalogDtos.VisibilityRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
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
@RequestMapping("/api/v1")
@Tag(name = "Catalog content", description = "Manage catalog subtopics and questions, and send new ones to topics")
public class CatalogContentController {
    private final CatalogContentService contentService;
    private final CatalogQuestionSearchService searchService;
    private final CatalogSyncService syncService;

    public CatalogContentController(CatalogContentService contentService, CatalogSyncService syncService,
                                    CatalogQuestionSearchService searchService) {
        this.searchService = searchService;
        this.contentService = contentService;
        this.syncService = syncService;
    }

    @GetMapping("/admin/catalog/topics/{catalogTopicId}/content")
    @Operation(summary = "Subtopics and questions of a catalog topic, hidden ones included")
    public List<ContentSubtopic> listContent(@PathVariable Long catalogTopicId) {
        return contentService.listContent(catalogTopicId);
    }

    @GetMapping("/admin/catalog/questions")
    @Operation(summary = "Questions matching every word, in any order, one page at a time")
    public FoundQuestions searchQuestions(@RequestParam(defaultValue = "") String search,
                                          @RequestParam(defaultValue = "0") int page,
                                          @RequestParam(defaultValue = "10") int size) {
        return searchService.search(search, page, size);
    }

    @GetMapping("/admin/catalog/subtopics")
    @Operation(summary = "Every subtopic with its role, topic and number of questions")
    public List<SubtopicRow> listAll() {
        return contentService.listAll();
    }

    @GetMapping("/admin/catalog/subtopics/pending")
    @Operation(summary = "Subtopics waiting for approval, across the catalog")
    public List<PendingSubtopic> listPending() {
        return contentService.listPending();
    }

    @GetMapping("/admin/catalog/drafts/pending")
    @Operation(summary = "Questions waiting for approval, by subtopic")
    public List<PendingQuestions> listPendingQuestions() {
        return contentService.listPendingQuestions();
    }

    @PostMapping("/admin/catalog/subtopics/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Approve waiting subtopics", description = "Their questions are released with them.")
    public void approveSubtopics(@Valid @RequestBody ApproveSubtopicsRequest request) {
        contentService.approveSubtopics(request.ids());
    }

    @PatchMapping("/admin/catalog/subtopics/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Show or hide a subtopic")
    public void setSubtopicVisible(@PathVariable Long id, @Valid @RequestBody VisibilityRequest request) {
        contentService.setSubtopicVisible(id, request.visible());
    }

    @DeleteMapping("/admin/catalog/subtopics/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a subtopic and its questions from the catalog")
    public void deleteSubtopic(@PathVariable Long id) {
        contentService.deleteSubtopic(id);
    }

    @PatchMapping("/admin/catalog/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Show or hide a question")
    public void setQuestionVisible(@PathVariable Long id, @Valid @RequestBody VisibilityRequest request) {
        contentService.setQuestionVisible(id, request.visible());
    }

    @GetMapping("/admin/catalog/questions/{id}")
    @Operation(summary = "One catalog question with its options")
    public ContentQuestion getQuestion(@PathVariable Long id) {
        return contentService.getQuestion(id);
    }

    @PutMapping("/admin/catalog/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Correct a catalog question",
            description = "For multiple choice, options (2 to 6) with correctOption (from 0) replace the old ones; "
                    + "without options they stay. Copies people already have are not changed.")
    public void updateQuestion(@PathVariable Long id, @Valid @RequestBody DraftUpdateRequest request) {
        contentService.updateQuestion(id, request);
    }

    @DeleteMapping("/admin/catalog/questions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a question from the catalog")
    public void deleteQuestion(@PathVariable Long id) {
        contentService.deleteQuestion(id);
    }

    @GetMapping("/admin/catalog/drafts/count")
    @Operation(summary = "Drafts waiting across the catalog")
    public DraftCountResponse countDrafts() {
        return contentService.countDrafts();
    }

    @PostMapping("/admin/catalog/drafts/approve-all")
    @Operation(summary = "Publish every draft")
    public ApproveDraftsResponse approveAll() {
        return contentService.approveAll();
    }

    @PostMapping("/catalog/topics/{catalogTopicId}/sync")
    @Operation(summary = "Add the catalog's new questions to my copy of a topic")
    public SyncResponse syncTopic(@PathVariable Long catalogTopicId) {
        return syncService.syncTopic(catalogTopicId);
    }

    @PostMapping("/catalog/sync")
    @Operation(summary = "Add the catalog's new questions to every topic I added")
    public SyncResponse syncAll() {
        return syncService.syncAll();
    }
}
