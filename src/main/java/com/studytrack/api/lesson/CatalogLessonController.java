package com.studytrack.api.lesson;

import com.studytrack.api.lesson.LessonDtos.CatalogLessonResponse;
import com.studytrack.api.lesson.LessonDtos.SaveLessonRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/catalog/topics/{catalogTopicId}/lessons")
@Tag(name = "Catalog lessons", description = "Explanations of catalog topics that were written outside the app (admin only)")
public class CatalogLessonController {
    private final CatalogLessonService catalogLessonService;

    public CatalogLessonController(CatalogLessonService catalogLessonService) {
        this.catalogLessonService = catalogLessonService;
    }

    @GetMapping
    @Operation(summary = "The topic and its subtopics, hidden ones included, with whether each has a lesson")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    @ApiResponse(responseCode = "404", description = "No such catalog topic")
    public List<CatalogLessonResponse> listLessons(@PathVariable Long catalogTopicId) {
        return catalogLessonService.listLessons(catalogTopicId);
    }

    @PutMapping
    @Operation(summary = "Save a lesson for a catalog subtopic, or without subtopicId for the topic",
            description = "Replaces the saved one. Shared by all users, and shown as soon as its topic and subtopic are "
                    + "approved. Never calls the AI. subtopicId is the catalog's.")
    @ApiResponse(responseCode = "200", description = "Saved")
    @ApiResponse(responseCode = "400", description = "The lesson has no usable section")
    @ApiResponse(responseCode = "403", description = "The current user is not an admin")
    @ApiResponse(responseCode = "404", description = "No such catalog topic or subtopic")
    public CatalogLessonResponse replaceLesson(@PathVariable Long catalogTopicId,
                                               @RequestParam(required = false) Long subtopicId,
                                               @Valid @RequestBody SaveLessonRequest request) {
        return catalogLessonService.replaceLesson(catalogTopicId, subtopicId, request);
    }
}
