package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogDtos.CatalogTopicResponse;
import com.studytrack.api.catalog.CatalogDtos.CatalogSubtopicNodeResponse;
import com.studytrack.api.catalog.CatalogDtos.CatalogRoleSummary;
import com.studytrack.api.catalog.CatalogDtos.CatalogTrackResponse;
import com.studytrack.api.item.ItemContent;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.subtopic.SubtopicService.SubtopicTemplate;
import com.studytrack.api.config.CacheConfig;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/** Browsing the shared catalog and copying one of its topics into the current user's topics. */
@Service
public class CatalogService {

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final ItemService itemService;

    public CatalogService(CatalogTrackRepository catalogTrackRepository,
                          CatalogTopicRepository catalogTopicRepository,
                          CatalogSubtopicRepository catalogSubtopicRepository,
                          CatalogQuestionRepository catalogQuestionRepository, TopicService topicService,
                          SubtopicService subtopicService, ItemService itemService) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.itemService = itemService;
    }

    /** One catalog question as the user's copy of it reads: the topic, the subtopic and the question's plain text. */
    public record CatalogQuestionRef(String topicName, String subtopicName, String questionText) {
    }

    /**
     * Every catalog question, by track, topic, subtopic and position. The text is what
     * {@link #enrollInTopic} gives the user's copy once it is stored as HTML and read back as text, so an
     * explanation saved for a reference here is found by the copy.
     */
    @Transactional(readOnly = true)
    public List<CatalogQuestionRef> listCatalogQuestions() {
        Map<Long, CatalogSubtopicEntity> subtopicsById = catalogSubtopicRepository.findAll().stream()
                .collect(Collectors.toMap(CatalogSubtopicEntity::getId, subtopic -> subtopic));
        Map<Long, CatalogTopicEntity> topicsById = catalogTopicRepository.findAll().stream()
                .collect(Collectors.toMap(CatalogTopicEntity::getId, topic -> topic));
        Map<Long, Integer> trackOrderById = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .collect(Collectors.toMap(CatalogTrackEntity::getId, CatalogTrackEntity::getSortOrder));
        return catalogQuestionRepository.findAll().stream()
                .filter(question -> question.getStatus() == QuestionStatus.PUBLISHED)
                .sorted(java.util.Comparator
                        .comparing((CatalogQuestionEntity question) -> trackOrderOf(question, subtopicsById, topicsById, trackOrderById))
                        .thenComparing(question -> topicsById.get(subtopicsById.get(question.getCatalogSubtopicId()).getCatalogTopicId()).getSortOrder())
                        .thenComparing(question -> subtopicsById.get(question.getCatalogSubtopicId()).getSortOrder())
                        .thenComparing(CatalogQuestionEntity::getSortOrder)
                        .thenComparing(CatalogQuestionEntity::getId))
                .map(question -> toQuestionRef(question, subtopicsById, topicsById))
                .toList();
    }

    private static int trackOrderOf(CatalogQuestionEntity question, Map<Long, CatalogSubtopicEntity> subtopicsById,
                                    Map<Long, CatalogTopicEntity> topicsById, Map<Long, Integer> trackOrderById) {
        CatalogTopicEntity topic = topicsById.get(subtopicsById.get(question.getCatalogSubtopicId()).getCatalogTopicId());
        return trackOrderById.getOrDefault(topic.getTrackId(), 0);
    }

    private static CatalogQuestionRef toQuestionRef(CatalogQuestionEntity question,
                                                    Map<Long, CatalogSubtopicEntity> subtopicsById,
                                                    Map<Long, CatalogTopicEntity> topicsById) {
        CatalogSubtopicEntity subtopic = subtopicsById.get(question.getCatalogSubtopicId());
        CatalogTopicEntity topic = topicsById.get(subtopic.getCatalogTopicId());
        String text = ItemContent.toPlainText(CatalogAnswerFormatter.formatToHtml(question.getQuestion()));
        return new CatalogQuestionRef(topic.getName(), subtopic.getName(), text != null ? text : question.getQuestion());
    }

    @Cacheable(CacheConfig.CATALOG_TRACKS)
    @Transactional(readOnly = true)
    public List<CatalogTrackResponse> listTracks() {
        List<CatalogTrackEntity> tracks = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc().stream()
                .filter(CatalogTrackEntity::isVisible)
                .toList();
        if (tracks.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> topicCounts = catalogTrackRepository
                .countTopicsByTrack(tracks.stream().map(CatalogTrackEntity::getId).toList()).stream()
                .collect(Collectors.toMap(CatalogTrackRepository.TrackTopicCount::getTrackId,
                        CatalogTrackRepository.TrackTopicCount::getTopicCount));
        return tracks.stream()
                .map(track -> new CatalogTrackResponse(track.getId(), track.getName(), track.getDescription(),
                        topicCounts.getOrDefault(track.getId(), 0L)))
                .toList();
    }

    /** Every role in the database, approved or not, by name. */
    @Transactional(readOnly = true)
    public List<CatalogRoleSummary> listRoles() {
        List<CatalogTrackEntity> tracks = catalogTrackRepository.findAllByOrderBySortOrderAscNameAsc();
        if (tracks.isEmpty()) {
            return List.of();
        }
        Map<Long, Long> topicCounts = catalogTrackRepository
                .countTopicsByTrack(tracks.stream().map(CatalogTrackEntity::getId).toList()).stream()
                .collect(Collectors.toMap(CatalogTrackRepository.TrackTopicCount::getTrackId,
                        CatalogTrackRepository.TrackTopicCount::getTopicCount));
        return tracks.stream()
                .sorted(Comparator.comparing(CatalogTrackEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .map(track -> new CatalogRoleSummary(track.getId(), track.getName(),
                        topicCounts.getOrDefault(track.getId(), 0L), track.isVisible()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CatalogTopicResponse> listTrackTopics(Long trackId) {
        if (catalogTrackRepository.findById(trackId).filter(CatalogTrackEntity::isVisible).isEmpty()) {
            throw new NoSuchElementException("Track " + trackId + " not found");
        }
        List<CatalogTopicEntity> topics = catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId)
                .stream()
                .filter(CatalogTopicEntity::isVisible)
                .toList();
        List<Long> topicIds = topics.stream().map(CatalogTopicEntity::getId).toList();
        Map<Long, Long> subtopicCounts = topicIds.isEmpty() ? Map.of()
                : catalogTopicRepository.countSubtopicsByTopic(topicIds).stream()
                .collect(Collectors.toMap(CatalogTopicRepository.TopicSubtopicCount::getCatalogTopicId,
                        CatalogTopicRepository.TopicSubtopicCount::getSubtopicCount));
        Map<Long, Long> questionCounts = topicIds.isEmpty() ? Map.of()
                : catalogTopicRepository.countQuestionsByTopic(topicIds).stream()
                .collect(Collectors.toMap(CatalogTopicRepository.TopicQuestionCount::getCatalogTopicId,
                        CatalogTopicRepository.TopicQuestionCount::getQuestionCount));
        Map<Long, Long> copiedTopicIds = topicService.mapListedTopics(topicIds);
        return topics.stream()
                .map(topic -> new CatalogTopicResponse(topic.getId(), topic.getTrackId(), topic.getName(),
                        topic.getDescription(), topic.getIcon(), subtopicCounts.getOrDefault(topic.getId(), 0L),
                        questionCounts.getOrDefault(topic.getId(), 0L), copiedTopicIds.get(topic.getId())))
                .toList();
    }

    /** Returns the topic's subtopics as a tree; siblings are ordered by sort order, then id. */
    @Cacheable(CacheConfig.CATALOG_SUBTOPICS)
    @Transactional(readOnly = true)
    public List<CatalogSubtopicNodeResponse> listTopicSubtopics(Long catalogTopicId) {
        findVisibleTopic(catalogTopicId);
        Map<Long, List<CatalogSubtopicEntity>> byParent = groupByParent(catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId).stream()
                .filter(CatalogSubtopicEntity::isVisible)
                .toList());
        return buildNodes(byParent, 0L);
    }

    /**
     * Copies a catalog topic, its whole subtopic tree and its starter questions into the current user's topics.
     * The user's copy is independent: later catalog changes do not touch it. Fails with 409 when the user
     * already added it.
     */
    @Transactional
    public TopicResponse enrollInTopic(Long catalogTopicId) {
        CatalogTopicEntity catalogTopic = findVisibleTopic(catalogTopicId);
        // Added before and then removed: bring that copy back, with its progress.
        Optional<TopicResponse> removed = topicService.restoreCopy(catalogTopicId);
        if (removed.isPresent()) {
            return removed.get();
        }
        TopicResponse topic = topicService.createTopicFromCatalog(catalogTopic.getId(),
                ownNameFor(catalogTopic), catalogTopic.getDescription(), catalogTopic.getIcon());
        List<CatalogSubtopicEntity> catalogSubtopics =
                catalogSubtopicRepository.findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        Map<Long, Long> subtopicIdsByCatalogSubtopicId =
                subtopicService.copySubtopicTree(topic.id(), buildTemplates(
                        groupByParent(catalogSubtopics.stream().filter(CatalogSubtopicEntity::isVisible).toList()), 0L));
        copyQuestions(catalogSubtopics, subtopicIdsByCatalogSubtopicId);
        return topicService.getTopic(topic.id());
    }

    /**
     * Roles have their own topics, so two can share a name. The second one added carries its role's name, since one
     * person's topic names are unique. A clash with a topic they wrote themselves is still refused.
     */
    private String ownNameFor(CatalogTopicEntity topic) {
        boolean takenByAnotherRole = topicService.findCatalogSource(topic.getName())
                .flatMap(catalogTopicRepository::findById)
                .filter(other -> !other.getTrackId().equals(topic.getTrackId()))
                .isPresent();
        if (!takenByAnotherRole) {
            return topic.getName();
        }
        String suffix = " (" + catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName() + ")";
        String name = topic.getName();
        return name.substring(0, Math.min(name.length(), Math.max(0, 120 - suffix.length()))) + suffix;
    }

    private void copyQuestions(List<CatalogSubtopicEntity> catalogSubtopics, Map<Long, Long> subtopicIdsByCatalogSubtopicId) {
        if (catalogSubtopics.isEmpty()) {
            return;
        }
        Map<Long, List<CatalogQuestionEntity>> questionsBySubtopicId = catalogQuestionRepository
                .findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(
                        catalogSubtopics.stream().map(CatalogSubtopicEntity::getId).toList())
                .stream()
                .filter(CatalogQuestionEntity::isOffered)
                .filter(question -> subtopicIdsByCatalogSubtopicId.containsKey(question.getCatalogSubtopicId()))
                .collect(Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId));
        questionsBySubtopicId.forEach((catalogSubtopicId, questions) -> itemService.createCatalogQuestions(
                subtopicIdsByCatalogSubtopicId.get(catalogSubtopicId), questions.stream().map(CatalogQuestionContent::toTemplate).toList()));
    }

    /** A hidden topic, or a topic of a hidden track, is reported as not found. */
    private CatalogTopicEntity findVisibleTopic(Long catalogTopicId) {
        return catalogTopicRepository.findById(catalogTopicId)
                .filter(CatalogTopicEntity::isVisible)
                .filter(topic -> catalogTrackRepository.findById(topic.getTrackId())
                        .filter(CatalogTrackEntity::isVisible).isPresent())
                .orElseThrow(() -> new NoSuchElementException("Catalog topic " + catalogTopicId + " not found"));
    }

    private static Map<Long, List<CatalogSubtopicEntity>> groupByParent(List<CatalogSubtopicEntity> subtopics) {
        return subtopics.stream()
                .collect(Collectors.groupingBy(subtopic -> Objects.requireNonNullElse(subtopic.getParentId(), 0L)));
    }

    private List<CatalogSubtopicNodeResponse> buildNodes(Map<Long, List<CatalogSubtopicEntity>> subtopicsByParent,
                                                      Long parentKey) {
        List<CatalogSubtopicNodeResponse> nodes = new ArrayList<>();
        for (CatalogSubtopicEntity subtopic : subtopicsByParent.getOrDefault(parentKey, List.of())) {
            nodes.add(new CatalogSubtopicNodeResponse(subtopic.getId(), subtopic.getName(),
                    buildNodes(subtopicsByParent, subtopic.getId())));
        }
        return nodes;
    }

    private List<SubtopicTemplate> buildTemplates(Map<Long, List<CatalogSubtopicEntity>> subtopicsByParent, Long parentKey) {
        return subtopicsByParent.getOrDefault(parentKey, List.of()).stream()
                .map(subtopic -> new SubtopicTemplate(subtopic.getId(), subtopic.getName(), buildTemplates(subtopicsByParent, subtopic.getId())))
                .toList();
    }
}
