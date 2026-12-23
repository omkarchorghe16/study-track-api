package com.studytrack.api.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SubtopicProgressRepository extends JpaRepository<SubtopicProgressEntity, Long> {

    Optional<SubtopicProgressEntity> findByUserIdAndSubtopicId(Long userId, Long subtopicId);
}
