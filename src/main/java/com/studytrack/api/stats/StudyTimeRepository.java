package com.studytrack.api.stats;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface StudyTimeRepository extends JpaRepository<StudyTimeEntity, Long> {

    Optional<StudyTimeEntity> findByUserIdAndStudyDate(Long userId, LocalDate studyDate);

    List<StudyTimeEntity> findByUserIdAndStudyDateGreaterThanEqual(Long userId, LocalDate from);
}
