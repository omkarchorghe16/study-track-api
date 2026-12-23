package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.AdminCatalogSubjectResponse;
import com.studytrack.api.catalog.CatalogDtos.AdminCatalogTrackResponse;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;

/** Catalog changes that only an admin may make. */
@Service
public class CatalogAdminService {
    private final CatalogImportService catalogImportService;
    private final CurrentUser currentUser;

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogSubjectRepository catalogSubjectRepository;

    public CatalogAdminService(CatalogImportService catalogImportService, CurrentUser currentUser,
                               CatalogTrackRepository catalogTrackRepository,
                               CatalogSubjectRepository catalogSubjectRepository) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogSubjectRepository = catalogSubjectRepository;
        this.catalogImportService = catalogImportService;
        this.currentUser = currentUser;
    }

    public CatalogImportResponse importCatalogCsv(byte[] content) {
        currentUser.requireAdmin();
        return catalogImportService.importCatalogCsv(content);
    }

    @Transactional(readOnly = true)
    public List<AdminCatalogTrackResponse> listCatalogVisibility() {
        currentUser.requireAdmin();
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(track -> new AdminCatalogTrackResponse(track.getId(), track.getName(), track.isVisible(),
                        listSubjects(track.getId())))
                .toList();
    }

    @Transactional
    public void setTrackVisible(Long trackId, boolean visible) {
        currentUser.requireAdmin();
        catalogTrackRepository.findById(trackId)
                .orElseThrow(() -> new NoSuchElementException("Track " + trackId + " not found"))
                .setVisible(visible);
    }

    @Transactional
    public void setSubjectVisible(Long catalogSubjectId, boolean visible) {
        currentUser.requireAdmin();
        catalogSubjectRepository.findById(catalogSubjectId)
                .orElseThrow(() -> new NoSuchElementException("Catalog subject " + catalogSubjectId + " not found"))
                .setVisible(visible);
    }

    private List<AdminCatalogSubjectResponse> listSubjects(Long trackId) {
        List<CatalogSubjectEntity> subjects = catalogSubjectRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId);
        Map<Long, Long> questionCounts = subjects.isEmpty() ? Map.of()
                : catalogSubjectRepository
                .countQuestionsBySubject(subjects.stream().map(CatalogSubjectEntity::getId).toList()).stream()
                .collect(Collectors.toMap(CatalogSubjectRepository.SubjectQuestionCount::getCatalogSubjectId,
                        CatalogSubjectRepository.SubjectQuestionCount::getQuestionCount));
        return subjects.stream()
                .map(subject -> new AdminCatalogSubjectResponse(subject.getId(), subject.getName(), subject.isVisible(),
                        questionCounts.getOrDefault(subject.getId(), 0L)))
                .toList();
    }
}
