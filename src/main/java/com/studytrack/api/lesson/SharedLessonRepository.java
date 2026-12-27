package com.studytrack.api.lesson;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SharedLessonRepository extends JpaRepository<SharedLessonEntity, Long> {

    Optional<SharedLessonEntity> findByLessonKey(String lessonKey);
}
