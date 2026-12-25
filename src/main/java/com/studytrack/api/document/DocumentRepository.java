package com.studytrack.api.document;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<DocumentEntity, Long> {

    List<DocumentEntity> findByUserIdOrderByUploadedAtDescIdDesc(Long userId);

    Optional<DocumentEntity> findByIdAndUserId(Long id, Long userId);

    boolean existsByUserIdAndContentHash(Long userId, String contentHash);
}
