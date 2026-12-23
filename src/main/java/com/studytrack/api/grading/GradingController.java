package com.studytrack.api.grading;

import com.studytrack.api.grading.GradingDtos.GradeRequest;
import com.studytrack.api.grading.GradingDtos.GradeResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/items/{itemId}/grade")
@Tag(name = "Grading", description = "AI feedback on a typed answer")
public class GradingController {
    private final GradingService gradingService;

    public GradingController(GradingService gradingService) {
        this.gradingService = gradingService;
    }

    @PostMapping
    @Operation(summary = "Mark a typed answer with AI")
    public GradeResponse grade(@PathVariable Long itemId, @Valid @RequestBody GradeRequest request) {
        return gradingService.grade(itemId, request.answer());
    }
}
