package com.studytrack.api.stats;

import com.studytrack.api.config.StudyCalendar;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Collectors;

/** Time spent studying, added up per day. The app reports it while the user is active on a study page. */
@Service
public class StudyTimeService {
    private final StudyTimeRepository studyTimeRepository;
    private final StudyCalendar studyCalendar;
    private final CurrentUser currentUser;

    public StudyTimeService(StudyTimeRepository studyTimeRepository, StudyCalendar studyCalendar,
                            CurrentUser currentUser) {
        this.studyTimeRepository = studyTimeRepository;
        this.studyCalendar = studyCalendar;
        this.currentUser = currentUser;
    }

    @Transactional
    public void addToToday(int seconds) {
        long userId = currentUser.getUserId();
        LocalDate today = studyCalendar.today();
        StudyTimeEntity day = studyTimeRepository.findByUserIdAndStudyDate(userId, today)
                .orElseGet(() -> new StudyTimeEntity(userId, today));
        day.add(seconds);
        studyTimeRepository.save(day);
    }

    /** Seconds for each day from {@code from} on that has any. */
    @Transactional(readOnly = true)
    public Map<LocalDate, Integer> secondsByDay(LocalDate from) {
        return studyTimeRepository.findByUserIdAndStudyDateGreaterThanEqual(currentUser.getUserId(), from).stream()
                .collect(Collectors.toMap(StudyTimeEntity::getStudyDate, StudyTimeEntity::getSeconds));
    }
}
