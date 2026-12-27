package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.AddTopicRequest;
import com.studytrack.api.catalog.CatalogDtos.AddSubtopicRequest;
import com.studytrack.api.catalog.CatalogDtos.RenameTopicRequest;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import com.studytrack.api.catalog.CatalogDtos.AdminCatalogTopicResponse;
import com.studytrack.api.catalog.CatalogDtos.AdminCatalogTrackResponse;
import com.studytrack.api.catalog.CatalogDtos.ApproveIdsRequest;
import com.studytrack.api.catalog.CatalogDtos.VisibilityRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/admin/catalog")
@Tag(name = "Catalog admin", description = "Changing the shared catalog (admin only)")
public class CatalogAdminController {
    private final CatalogAdminService catalogAdminService;
    private final DocumentPreviewService documentPreviewService;
    private final PreviewedDocumentService previewedDocumentService;
    private final DocumentQuestionSaveService documentQuestionSaveService;

    public CatalogAdminController(CatalogAdminService catalogAdminService,
                                  DocumentPreviewService documentPreviewService,
                                  PreviewedDocumentService previewedDocumentService,
                                  DocumentQuestionSaveService documentQuestionSaveService) {
        this.documentQuestionSaveService = documentQuestionSaveService;
        this.catalogAdminService = catalogAdminService;
        this.documentPreviewService = documentPreviewService;
        this.previewedDocumentService = previewedDocumentService;
    }

    @PostMapping(path = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Import tracks, topics and subtopics from a CSV",
            description = "Columns: track, topic, optional subtopic_path, and optional question, answer, difficulty (a starter "
                    + "question under that subtopic). Everything is approved and visible at once; a hidden role or "
                    + "topic the file names is shown. Adds what is missing; nothing is deleted and user data is not changed. Rows without a track or topic are reported, not imported.")
    @ApiResponse(responseCode = "400", description = "Not a readable CSV (for example an unclosed quote)")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    public CatalogImportResponse importCatalogCsv(@RequestPart("file") MultipartFile file) throws IOException {
        return catalogAdminService.importCatalogCsv(file.getBytes());
    }

    @PostMapping(path = "/documents/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Read one part of a Word or PDF document with AI and show its questions by topic",
            description = "Saves nothing. Returns the number of parts; ask for each from 0. At least one AI call per part. "
                    + "Questions come in a clearer wording by the AI, with the document's own beside it. "
                    + "Word pictures are inside the HTML as data URIs; a PDF gives its text only.")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    @ApiResponse(responseCode = "409", description = "AI is off or not set up")
    @ApiResponse(responseCode = "415", description = "Not a .docx or .pdf file")
    @ApiResponse(responseCode = "424", description = "The AI provider failed or gave no usable answer")
    public DocumentPreviewDtos.DocumentPreviewResponse previewDocument(@RequestPart("file") MultipartFile file,
            @RequestParam(defaultValue = "0") int part) {
        return documentPreviewService.preview(file, part);
    }

    @PostMapping(path = "/documents/preview/check", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Say whether this question file was read before", description = "No AI call.")
    public DocumentPreviewDtos.FileCheck checkDocument(@RequestPart("file") MultipartFile file) {
        return previewedDocumentService.check(file);
    }

    @PostMapping("/documents/previewed")
    @Operation(summary = "Record a question file that was read, and say which of its questions are known already",
            description = "Known means in the catalog, in a file read earlier, or twice in this one. Adds no question. "
                    + "With keep=false nothing at all is stored.")
    public DocumentPreviewDtos.DuplicateReport recordDocument(@Valid @RequestBody DocumentPreviewDtos.PreviewedFile file,
            @RequestParam(defaultValue = "true") boolean keep) {
        return previewedDocumentService.record(file, keep);
    }

    @PostMapping("/documents/questions")
    @Operation(summary = "Save questions read from a document, to await approval",
            description = "At most 100 a call. Keeps formatting; data-URI pictures become media files. Questions the "
                    + "catalog has already are left out. A topic or subtopic the role lacks is added, to await approval.")
    public DocumentPreviewDtos.SaveResult saveDocumentQuestions(@Valid @RequestBody DocumentPreviewDtos.SaveRequest request) {
        return documentQuestionSaveService.save(request.questions());
    }

    @GetMapping("/visibility")
    @Operation(summary = "Every track and topic with its visibility, hidden ones included")
    public List<AdminCatalogTrackResponse> listCatalogVisibility() {
        return catalogAdminService.listCatalogVisibility();
    }

    @PatchMapping("/tracks/{trackId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Show or hide a track")
    public void setTrackVisible(@PathVariable Long trackId, @Valid @RequestBody VisibilityRequest request) {
        catalogAdminService.setTrackVisible(trackId, request.visible());
    }

    @PutMapping("/topics/{catalogTopicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Rename a catalog topic, and your copy of it")
    @ApiResponse(responseCode = "409", description = "A topic with this name already exists")
    public void renameTopic(@PathVariable Long catalogTopicId, @Valid @RequestBody RenameTopicRequest request) {
        catalogAdminService.renameTopic(catalogTopicId, request.name());
    }

    @DeleteMapping("/topics/{catalogTopicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete a topic from the catalog; copies people have are kept")
    public void deleteTopic(@PathVariable Long catalogTopicId) {
        catalogAdminService.deleteTopic(catalogTopicId);
    }

    @PostMapping("/topics/{catalogTopicId}/subtopics")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a subtopic to a catalog topic, visible at once")
    @ApiResponse(responseCode = "409", description = "The topic already has a subtopic with this name")
    public void addSubtopic(@PathVariable Long catalogTopicId, @Valid @RequestBody AddSubtopicRequest request) {
        catalogAdminService.addSubtopic(catalogTopicId, request.name());
    }

    @PostMapping("/tracks/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Approve several roles at once")
    public void approveTracks(@Valid @RequestBody ApproveIdsRequest request) {
        catalogAdminService.approveTracks(request.ids());
    }

    @PostMapping("/topics/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Approve several topics at once")
    public void approveTopics(@Valid @RequestBody ApproveIdsRequest request) {
        catalogAdminService.approveTopics(request.ids());
    }

    @PostMapping("/tracks/{trackId}/topics")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a topic to a role, visible at once")
    @ApiResponse(responseCode = "409", description = "The role already has a topic with this name")
    public AdminCatalogTopicResponse addTopic(@PathVariable Long trackId, @Valid @RequestBody AddTopicRequest request) {
        return catalogAdminService.addTopic(trackId, request);
    }

    @PatchMapping("/topics/{catalogTopicId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Show or hide a catalog topic")
    public void setTopicVisible(@PathVariable Long catalogTopicId, @Valid @RequestBody VisibilityRequest request) {
        catalogAdminService.setTopicVisible(catalogTopicId, request.visible());
    }
}
