package com.studytrack.api.practice;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PracticeAttemptRepository extends JpaRepository<PracticeAttemptEntity, Long> {

    Optional<PracticeAttemptEntity> findByIdAndUserId(Long id, Long userId);

    List<PracticeAttemptEntity> findByUserIdOrderByStartedAtDescIdDesc(Long userId, Pageable pageable);
}
