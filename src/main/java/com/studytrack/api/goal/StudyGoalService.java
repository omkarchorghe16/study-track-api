package com.studytrack.api.goal;

import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.goal.StudyGoalDtos.StudyGoalResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/** The current user's target date and the pace it takes to reach it. */
@Service
public class StudyGoalService {
    private final StudyGoalRepository studyGoalRepository;
    private final StudyCalendar studyCalendar;
    private final CurrentUser currentUser;

    public StudyGoalService(StudyGoalRepository studyGoalRepository, StudyCalendar studyCalendar,
                            CurrentUser currentUser) {
        this.studyGoalRepository = studyGoalRepository;
        this.studyCalendar = studyCalendar;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public Optional<StudyGoalResponse> findGoal() {
        return studyGoalRepository.findById(currentUser.getUserId()).map(goal -> toResponse(goal.getTargetDate()));
    }

    @Transactional
    public StudyGoalResponse setGoal(LocalDate targetDate) {
        if (targetDate.isBefore(studyCalendar.today())) {
            throw new IllegalArgumentException("The target date is in the past");
        }
        StudyGoalEntity goal = studyGoalRepository.findById(currentUser.getUserId())
                .orElseGet(() -> new StudyGoalEntity(currentUser.getUserId()));
        goal.aimFor(targetDate, studyCalendar.now());
        studyGoalRepository.save(goal);
        return toResponse(goal.getTargetDate());
    }

    @Transactional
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
