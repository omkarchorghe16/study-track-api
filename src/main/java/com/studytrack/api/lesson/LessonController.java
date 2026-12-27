package com.studytrack.api.lesson;

import com.studytrack.api.lesson.LessonDtos.LessonResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/topics/{topicId}/lesson")
@Tag(name = "Lessons", description = "AI-written explanation of a topic or subtopic, to study before its questions; shared by all users")
public class LessonController {
    private final LessonService lessonService;

    public LessonController(LessonService lessonService) {
        this.lessonService = lessonService;
    }

    @GetMapping
    @Operation(summary = "Get the saved lesson of a subtopic, or without subtopicId of the topic", description = "Never calls the AI.")
    @ApiResponse(responseCode = "404", description = "No such topic or subtopic, or no lesson is saved yet")
    public LessonResponse getLesson(@PathVariable Long topicId, @RequestParam(required = false) Long subtopicId) {
        return lessonService.getLesson(topicId, subtopicId);
    }

    @PostMapping
    @Operation(summary = "Get the lesson, writing it with the AI if none is saved",
            description = "The AI follows the prompt SUBTOPIC_LESSON, which an admin can change. The lesson is saved and shared "
                    + "by all users. With rewrite (admin only) it is written again; the saved one stays when that fails.")
    @ApiResponse(responseCode = "403", description = "rewrite, and the current user is not an admin")
    @ApiResponse(responseCode = "404", description = "No such topic or subtopic")
    @ApiResponse(responseCode = "409", description = "AI is turned off, or the provider's API key is not set on the server")
    @ApiResponse(responseCode = "424", description = "The provider failed or gave no usable lesson")
    public LessonResponse findOrCreateLesson(@PathVariable Long topicId, @RequestParam(required = false) Long subtopicId,
                                             @RequestParam(defaultValue = "false") boolean rewrite) {
        return lessonService.findOrCreateLesson(topicId, subtopicId, rewrite);
    }
}
