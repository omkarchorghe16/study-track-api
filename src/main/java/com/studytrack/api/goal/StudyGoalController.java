package com.studytrack.api.goal;

import com.studytrack.api.goal.StudyGoalDtos.StudyGoalRequest;
import com.studytrack.api.goal.StudyGoalDtos.StudyGoalResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/study-goal")
@Tag(name = "Study goal", description = "A target date and the questions per day it takes")
public class StudyGoalController {
    private final StudyGoalService studyGoalService;

    public StudyGoalController(StudyGoalService studyGoalService) {
        this.studyGoalService = studyGoalService;
    }

    @GetMapping
    @Operation(summary = "Get the study goal", description = "204 when none is set.")
    public ResponseEntity<StudyGoalResponse> getGoal() {
        return studyGoalService.findGoal().map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Operation(summary = "Set the study goal")
    public StudyGoalResponse setGoal(@Valid @RequestBody StudyGoalRequest request) {
        return studyGoalService.setGoal(request.targetDate());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove the study goal")
    public void deleteGoal() {
        studyGoalService.deleteGoal();
    }
}
