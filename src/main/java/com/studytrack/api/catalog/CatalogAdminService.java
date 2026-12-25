package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.AdminCatalogTopicResponse;
import com.studytrack.api.catalog.CatalogDtos.AddTopicRequest;
import com.studytrack.api.catalog.CatalogDtos.AdminCatalogTrackResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import com.studytrack.api.catalog.CatalogDtos.CatalogImportResponse;
import com.studytrack.api.user.CurrentUser;
import com.studytrack.api.config.CacheConfig;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

/** Catalog changes that only an admin may make. */
@Service
public class CatalogAdminService {
    private final CatalogImportService catalogImportService;
    private final CurrentUser currentUser;

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;

    public CatalogAdminService(CatalogImportService catalogImportService, CurrentUser currentUser,
                               CatalogTrackRepository catalogTrackRepository,
                               CatalogTopicRepository catalogTopicRepository) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogImportService = catalogImportService;
        this.currentUser = currentUser;
    }

    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    public CatalogImportResponse importCatalogCsv(byte[] content) {
        currentUser.requireAdmin();
        return catalogImportService.importCatalogCsv(content);
    }

    @Transactional(readOnly = true)
    public List<AdminCatalogTrackResponse> listCatalogVisibility() {
        currentUser.requireAdmin();
        return catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .map(track -> new AdminCatalogTrackResponse(track.getId(), track.getName(), track.getDepartment(),
                        track.getTopicsStatus(), track.isVisible(),
                        listTopics(track.getId())))
                .toList();
    }

    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public void setTrackVisible(Long trackId, boolean visible) {
        currentUser.requireAdmin();
        CatalogTrackEntity track = catalogTrackRepository.findById(trackId)
                .orElseThrow(() -> new NoSuchElementException("Track " + trackId + " not found"));
        track.setVisible(visible);
    }

    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public void setTopicVisible(Long catalogTopicId, boolean visible) {
        currentUser.requireAdmin();
        catalogTopicRepository.findById(catalogTopicId)
                .orElseThrow(() -> new NoSuchElementException("Catalog topic " + catalogTopicId + " not found"))
                .setVisible(visible);
    }

    /** Approves (shows) the roles; unknown ids are left alone. */
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public void approveTracks(List<Long> ids) {
        currentUser.requireAdmin();
        catalogTrackRepository.findAllById(ids).forEach(track -> track.setVisible(true));
    }

    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public void approveTopics(List<Long> ids) {
        currentUser.requireAdmin();
        catalogTopicRepository.findAllById(ids).forEach(topic -> topic.setVisible(true));
    }

    /** A topic the admin adds needs no approval: it is visible at once. */
    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    @Transactional
    public AdminCatalogTopicResponse addTopic(Long trackId, AddTopicRequest request) {
        currentUser.requireAdmin();
        if (!catalogTrackRepository.existsById(trackId)) {
            throw new NoSuchElementException("Track " + trackId + " not found");
        }
        String name = request.name().strip();
        List<CatalogTopicEntity> topics = catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId);
        if (topics.stream().anyMatch(each -> each.getName().equalsIgnoreCase(name))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This role already has a topic named " + name);
        }
        int order = topics.stream().mapToInt(CatalogTopicEntity::getSortOrder).max().orElse(-1) + 1;
        CatalogTopicEntity topic = new CatalogTopicEntity(trackId, name, order);
        String description = request.description();
        topic.describe(description == null || description.isBlank() ? null : description.strip());
        CatalogTopicEntity saved = catalogTopicRepository.save(topic);
        return new AdminCatalogTopicResponse(saved.getId(), saved.getName(), true, 0);
    }

    private List<AdminCatalogTopicResponse> listTopics(Long trackId) {
        List<CatalogTopicEntity> topics = catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId);
        Map<Long, Long> questionCounts = topics.isEmpty() ? Map.of()
                : catalogTopicRepository
                .countQuestionsByTopic(topics.stream().map(CatalogTopicEntity::getId).toList()).stream()
                .collect(Collectors.toMap(CatalogTopicRepository.TopicQuestionCount::getCatalogTopicId,
                        CatalogTopicRepository.TopicQuestionCount::getQuestionCount));
        return topics.stream()
                .map(topic -> new AdminCatalogTopicResponse(topic.getId(), topic.getName(), topic.isVisible(),
                        questionCounts.getOrDefault(topic.getId(), 0L)))
                .toList();
    }
}
