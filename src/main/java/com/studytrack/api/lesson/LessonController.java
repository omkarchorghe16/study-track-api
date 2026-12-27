package com.studytrack.api.lesson;

import com.studytrack.api.lesson.LessonDtos.LessonState;
import com.studytrack.api.lesson.LessonDtos.LessonStatusResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
    @Operation(summary = "Get the lesson of a subtopic, or without subtopicId of the topic, and whether it is being written",
            description = "Never calls the AI. Ask again every few seconds while the state is WRITING.")
    @ApiResponse(responseCode = "200", description = "The state, with the saved lesson if there is one")
    @ApiResponse(responseCode = "404", description = "No such topic or subtopic")
    public LessonStatusResponse getLesson(@PathVariable Long topicId, @RequestParam(required = false) Long subtopicId) {
        return lessonService.getLesson(topicId, subtopicId);
    }

    @PostMapping
    @Operation(summary = "Have the AI write the lesson in the background, if none is saved",
            description = "Answers at once; the writing goes on whatever the caller does next. The AI follows the prompt "
                    + "SUBTOPIC_LESSON, which an admin can change. The lesson is saved and shared by all users. With rewrite "
                    + "(admin only) it is written again; the saved one stays when that fails.")
    @ApiResponse(responseCode = "200", description = "A lesson is saved already, so nothing was started")
    @ApiResponse(responseCode = "202", description = "It is being written")
    @ApiResponse(responseCode = "403", description = "rewrite, and the current user is not an admin")
    @ApiResponse(responseCode = "404", description = "No such topic or subtopic")
    @ApiResponse(responseCode = "409", description = "AI is turned off, or the provider's API key is not set on the server")
    @ApiResponse(responseCode = "503", description = "Too many lessons are waiting to be written")
    public ResponseEntity<LessonStatusResponse> startLesson(@PathVariable Long topicId,
                                                            @RequestParam(required = false) Long subtopicId,
                                                            @RequestParam(defaultValue = "false") boolean rewrite) {
        LessonStatusResponse status = lessonService.startLesson(topicId, subtopicId, rewrite);
        return ResponseEntity.status(status.state() == LessonState.WRITING ? HttpStatus.ACCEPTED : HttpStatus.OK).body(status);
    }
}
