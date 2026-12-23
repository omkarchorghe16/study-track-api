package com.studytrack.api.goal;

import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.user.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@RestController
@RequestMapping("/api/v1/study-goal")
@Tag(name = "Study goal", description = "A target date and the questions per day it takes")
public class StudyGoalController {
    private final StudyGoalRepository studyGoalRepository;
    private final StudyCalendar studyCalendar;
    private final CurrentUser currentUser;

    public StudyGoalController(StudyGoalRepository studyGoalRepository, StudyCalendar studyCalendar,
                               CurrentUser currentUser) {
        this.studyGoalRepository = studyGoalRepository;
        this.studyCalendar = studyCalendar;
        this.currentUser = currentUser;
    }

    public record StudyGoalRequest(@NotNull LocalDate targetDate) {
    }

    /** {@code daysLeft} counts days after today, 0 on or after the target date. */
    public record StudyGoalResponse(LocalDate targetDate, long daysLeft, long questionsLeft, long questionsPerDay) {
    }

    @GetMapping
    @Operation(summary = "Get the study goal", description = "204 when none is set.")
    public ResponseEntity<StudyGoalResponse> getGoal() {
        return studyGoalRepository.findById(currentUser.getUserId())
                .map(goal -> ResponseEntity.ok(toResponse(goal.getTargetDate())))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping
    @Operation(summary = "Set the study goal")
    public StudyGoalResponse setGoal(@Valid @RequestBody StudyGoalRequest request) {
        if (request.targetDate().isBefore(studyCalendar.today())) {
            throw new IllegalArgumentException("The target date is in the past");
        }
        StudyGoalEntity goal = studyGoalRepository.findById(currentUser.getUserId())
                .orElseGet(() -> new StudyGoalEntity(currentUser.getUserId()));
        goal.aimFor(request.targetDate(), studyCalendar.now());
        studyGoalRepository.save(goal);
        return toResponse(goal.getTargetDate());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove the study goal")
    public void deleteGoal() {
        studyGoalRepository.findById(currentUser.getUserId()).ifPresent(studyGoalRepository::delete);
    }

    private StudyGoalResponse toResponse(LocalDate targetDate) {
        long daysLeft = Math.max(0, ChronoUnit.DAYS.between(studyCalendar.today(), targetDate));
        long left = studyGoalRepository.countQuestionsLeft(currentUser.getUserId());
        // Today counts as a study day too.
        return new StudyGoalResponse(targetDate, daysLeft, left, Math.ceilDiv(left, daysLeft + 1));
    }
}
