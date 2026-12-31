package com.studytrack.api.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/** The visible catalog topics by name, with the roles that have them and their subtopics. */
@Service
public class CatalogTopicIndexService {
    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;

    public CatalogTopicIndexService(CatalogTrackRepository catalogTrackRepository,
                                    CatalogTopicRepository catalogTopicRepository,
                                    CatalogSubtopicRepository catalogSubtopicRepository) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
    }

    public record IndexedTopic(String name, Set<String> roles, Set<String> subtopics) {
    }

    public record RoleTopic(String role, String topic, Set<String> subtopics) {
    }

    /** The role a catalog topic belongs to; empty when the topic is no longer there. */
    @Transactional(readOnly = true)
    public Optional<String> findRoleName(Long catalogTopicId) {
        return catalogTopicRepository.findById(catalogTopicId)
                .flatMap(topic -> catalogTrackRepository.findById(topic.getTrackId()))
                .map(CatalogTrackEntity::getName);
    }

    /** Every visible topic of every visible role, each with its own subtopics. */
    @Transactional(readOnly = true)
    public List<RoleTopic> listRoleTopics() {
        Map<Long, String> roles = catalogTrackRepository.findAll().stream()
                .filter(CatalogTrackEntity::isVisible)
                .collect(Collectors.toMap(CatalogTrackEntity::getId, CatalogTrackEntity::getName));
        Map<Long, Set<String>> subtopics = catalogSubtopicRepository.findAll().stream()
                .collect(Collectors.groupingBy(CatalogSubtopicEntity::getCatalogTopicId,
                        Collectors.mapping(CatalogSubtopicEntity::getName, Collectors.toSet())));
        return catalogTopicRepository.findAll().stream()
                .filter(topic -> topic.isVisible() && roles.containsKey(topic.getTrackId()))
                .map(topic -> new RoleTopic(roles.get(topic.getTrackId()), topic.getName(),
                        subtopics.getOrDefault(topic.getId(), Set.of())))
                .toList();
    }

    /** Topics of the same name in several roles are one entry. */
    @Transactional(readOnly = true)
    public List<IndexedTopic> listTopics() {
        Map<Long, String> roles = catalogTrackRepository.findAll().stream()
                .filter(CatalogTrackEntity::isVisible)
                .collect(Collectors.toMap(CatalogTrackEntity::getId, CatalogTrackEntity::getName));
        Map<Long, List<CatalogSubtopicEntity>> subtopics = catalogSubtopicRepository.findAll().stream()
                .collect(Collectors.groupingBy(CatalogSubtopicEntity::getCatalogTopicId));
        Map<String, IndexedTopic> byName = new LinkedHashMap<>();
        for (CatalogTopicEntity topic : catalogTopicRepository.findAll()) {
            String role = roles.get(topic.getTrackId());
            if (role == null || !topic.isVisible()) {
                continue;
            }
            IndexedTopic indexed = byName.computeIfAbsent(topic.getName().toLowerCase(Locale.ROOT),
                    key -> new IndexedTopic(topic.getName(), new TreeSet<>(), new TreeSet<>()));
            indexed.roles().add(role);
            subtopics.getOrDefault(topic.getId(), new ArrayList<>()).forEach(each -> indexed.subtopics().add(each.getName()));
        }
        return List.copyOf(byName.values());
    }
}
