package com.studytrack.api.practice;

import com.studytrack.api.practice.PracticeDtos.PracticeAnswerRequest;
import com.studytrack.api.practice.PracticeDtos.AttemptResponse;
import com.studytrack.api.practice.PracticeDtos.StartPracticeRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/practice")
@Tag(name = "Practice", description = "Timed practice tests the user marks themself")
public class PracticeController {
    private final PracticeService practiceService;

    public PracticeController(PracticeService practiceService) {
        this.practiceService = practiceService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Start a test", description = "Picks random questions of a topic. 400 when none match.")
    public AttemptResponse startAttempt(@Valid @RequestBody StartPracticeRequest request) {
        return practiceService.startAttempt(request);
    }

    @GetMapping
    @Operation(summary = "List the latest 20 tests")
    public List<AttemptResponse> listAttempts() {
        return practiceService.listAttempts();
    }

    @GetMapping("/{attemptId}")
    @Operation(summary = "Get a test")
    public AttemptResponse getAttempt(@PathVariable Long attemptId) {
        return practiceService.getAttempt(attemptId);
    }

    @PutMapping("/{attemptId}/answers/{itemId}")
    @Operation(summary = "Mark an answer", description = "409 once the test is finished or its time is up.")
    public AttemptResponse markAnswer(@PathVariable Long attemptId, @PathVariable Long itemId,
                                      @Valid @RequestBody PracticeAnswerRequest request) {
        return practiceService.markAnswer(attemptId, itemId, request.result());
    }

    @PostMapping("/{attemptId}/finish")
    @Operation(summary = "Finish a test")
    public AttemptResponse finishAttempt(@PathVariable Long attemptId) {
        return practiceService.finishAttempt(attemptId);
    }
}
