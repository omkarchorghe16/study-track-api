package com.studytrack.api.progress;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StudySessionRepository extends JpaRepository<StudySessionEntity, Long> {

    Optional<StudySessionEntity> findByUserIdAndTopicId(Long userId, Long topicId);

    Optional<StudySessionEntity> findFirstByUserIdOrderByUpdatedAtDescIdDesc(Long userId);

    List<StudySessionEntity> findTop25ByUserIdOrderByUpdatedAtDescIdDesc(Long userId);
}
