package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogContentDtos.ContentQuestion;
import com.studytrack.api.catalog.CatalogContentDtos.ContentSubtopic;
import com.studytrack.api.catalog.CatalogContentDtos.DraftCountResponse;
import com.studytrack.api.catalog.CatalogContentDtos.PendingQuestions;
import com.studytrack.api.catalog.CatalogContentDtos.PendingSubtopic;
import com.studytrack.api.catalog.CatalogContentDtos.SubtopicRow;
import com.studytrack.api.catalog.CatalogDraftDtos.ApproveDraftsResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftUpdateRequest;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.user.CurrentUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/** An admin's view of one catalog topic: show, hide, correct and delete its subtopics and questions. */
@Service
public class CatalogContentService {
    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CatalogPublisher catalogPublisher;
    private final CurrentUser currentUser;

    public CatalogContentService(CatalogTrackRepository catalogTrackRepository,
                                 CatalogTopicRepository catalogTopicRepository,
                                 CatalogSubtopicRepository catalogSubtopicRepository,
                                 CatalogQuestionRepository catalogQuestionRepository,
                                 CatalogPublisher catalogPublisher, CurrentUser currentUser) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.catalogPublisher = catalogPublisher;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<ContentSubtopic> listContent(Long catalogTopicId) {
        currentUser.requireAdmin();
        if (!catalogTopicRepository.existsById(catalogTopicId)) {
            throw new NoSuchElementException("Catalog topic " + catalogTopicId + " not found");
        }
        List<CatalogSubtopicEntity> all = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        if (all.isEmpty()) {
            return List.of();
        }
        Map<Long, CatalogSubtopicEntity> byId = all.stream()
                .collect(Collectors.toMap(CatalogSubtopicEntity::getId, each -> each));
        Map<Long, List<CatalogQuestionEntity>> questions = catalogQuestionRepository
                .findByCatalogSubtopicIdInOrderBySortOrderAscIdAsc(byId.keySet()).stream()
                .collect(Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId, LinkedHashMap::new,
                        Collectors.toList()));
        return all.stream().map(subtopic -> {
            String path = subtopic.getName();
            for (Long parent = subtopic.getParentId(); parent != null; parent = byId.get(parent).getParentId()) {
                path = byId.get(parent).getName() + " › " + path;
            }
            return new ContentSubtopic(subtopic.getId(), path, subtopic.isVisible(), subtopic.isPending(),
                    questions.getOrDefault(subtopic.getId(), List.of()).stream()
                            .map(CatalogContentService::toResponse).toList());
        }).toList();
    }

    /** A subtopic with the names from the top one down to its own. */
    public record SubtopicNames(Long subtopicId, List<String> names) {
    }

    /** Every subtopic of the topic, hidden ones included. */
    @Transactional(readOnly = true)
    public List<SubtopicNames> listSubtopicNames(Long catalogTopicId) {
        currentUser.requireAdmin();
        if (!catalogTopicRepository.existsById(catalogTopicId)) {
            throw new NoSuchElementException("Catalog topic " + catalogTopicId + " not found");
        }
        List<CatalogSubtopicEntity> all = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        Map<Long, CatalogSubtopicEntity> byId = all.stream()
                .collect(Collectors.toMap(CatalogSubtopicEntity::getId, each -> each));
        return all.stream().map(subtopic -> {
            LinkedList<String> names = new LinkedList<>();
            for (CatalogSubtopicEntity each = subtopic; each != null; each = byId.get(each.getParentId())) {
                names.addFirst(each.getName());
            }
            return new SubtopicNames(subtopic.getId(), List.copyOf(names));
        }).toList();
    }

    @CacheEvict(cacheNames = CacheConfig.CATALOG_SUBTOPICS, allEntries = true)
    @Transactional
    public void setSubtopicVisible(Long id, boolean visible) {
        currentUser.requireAdmin();
        show(findSubtopic(id), visible);
    }

    /** Every subtopic of the catalog, by role and topic name, each followed by those inside it. */
    @Transactional(readOnly = true)
    public List<SubtopicRow> listAll() {
        currentUser.requireAdmin();
        Map<Long, String> roles = catalogTrackRepository.findAll().stream()
                .collect(Collectors.toMap(CatalogTrackEntity::getId, CatalogTrackEntity::getName));
        Map<Long, Long> counts = catalogQuestionRepository.countBySubtopic().stream()
                .collect(Collectors.toMap(CatalogQuestionRepository.SubtopicCount::getSubtopicId,
                        CatalogQuestionRepository.SubtopicCount::getQuestions));
        Map<Long, List<CatalogSubtopicEntity>> byTopic = catalogSubtopicRepository.findAll().stream()
                .sorted(Comparator.comparingInt(CatalogSubtopicEntity::getSortOrder)
                        .thenComparing(CatalogSubtopicEntity::getId))
                .collect(Collectors.groupingBy(CatalogSubtopicEntity::getCatalogTopicId));
        List<SubtopicRow> rows = new ArrayList<>();
        catalogTopicRepository.findAll().stream()
                .sorted(Comparator.comparing((CatalogTopicEntity topic) -> roles.get(topic.getTrackId()),
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(CatalogTopicEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(topic -> {
                    List<CatalogSubtopicEntity> all = byTopic.getOrDefault(topic.getId(), List.of());
                    Map<Long, List<CatalogSubtopicEntity>> children = all.stream()
                            .filter(each -> each.getParentId() != null)
                            .collect(Collectors.groupingBy(CatalogSubtopicEntity::getParentId));
                    all.stream().filter(each -> each.getParentId() == null).forEach(each ->
                            addRows(rows, roles.get(topic.getTrackId()), topic.getName(), "", each, children, counts));
                });
        return rows;
    }

    private static void addRows(List<SubtopicRow> rows, String role, String topic, String parentPath,
                                CatalogSubtopicEntity subtopic, Map<Long, List<CatalogSubtopicEntity>> children,
                                Map<Long, Long> counts) {
        String path = parentPath + subtopic.getName();
        List<CatalogSubtopicEntity> inside = children.getOrDefault(subtopic.getId(), List.of());
        rows.add(new SubtopicRow(subtopic.getId(), role, topic, path, subtopic.isVisible(), subtopic.isPending(),
                inside.isEmpty(), counts.getOrDefault(subtopic.getId(), 0L)));
        inside.forEach(each -> addRows(rows, role, topic, path + " › ", each, children, counts));
    }

    /** The subtopics the AI added that nobody has approved yet, grouped by topic. */
    @Transactional(readOnly = true)
    public List<PendingSubtopic> listPending() {
        currentUser.requireAdmin();
        return catalogSubtopicRepository.findByPendingTrueOrderByCatalogTopicIdAscSortOrderAscIdAsc().stream()
                .map(subtopic -> {
                    CatalogTopicEntity topic = catalogTopicRepository.findById(subtopic.getCatalogTopicId()).orElseThrow();
                    return new PendingSubtopic(subtopic.getId(),
                            catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName(), topic.getName(),
                            subtopic.getName(), catalogQuestionRepository
                            .findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(subtopic.getId()).size());
                })
                .toList();
    }

    /** Every question waiting for approval, grouped by subtopic, the newest subtopic first. */
    @Transactional(readOnly = true)
    public List<PendingQuestions> listPendingQuestions() {
        currentUser.requireAdmin();
        Map<Long, List<CatalogQuestionEntity>> bySubtopic = catalogQuestionRepository
                .findByStatusOrderByIdAsc(QuestionStatus.DRAFT).stream()
                .collect(Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId, LinkedHashMap::new,
                        Collectors.toList()));
        List<PendingQuestions> pending = new ArrayList<>();
        bySubtopic.forEach((subtopicId, questions) -> {
            CatalogSubtopicEntity subtopic = findSubtopic(subtopicId);
            CatalogTopicEntity topic = catalogTopicRepository.findById(subtopic.getCatalogTopicId()).orElseThrow();
            pending.add(new PendingQuestions(subtopicId,
                    catalogTrackRepository.findById(topic.getTrackId()).orElseThrow().getName(), topic.getName(),
                    subtopic.getName(), questions.stream().map(CatalogContentService::toResponse).toList()));
        });
        return pending.reversed();
    }

    /** Approves the named waiting subtopics; ids that no longer wait are left alone. */
    @CacheEvict(cacheNames = CacheConfig.CATALOG_SUBTOPICS, allEntries = true)
    @Transactional
    public void approveSubtopics(List<Long> ids) {
        currentUser.requireAdmin();
        catalogSubtopicRepository.findAllById(ids).stream()
                .filter(CatalogSubtopicEntity::isPending)
                .forEach(subtopic -> show(subtopic, true));
    }

    private void show(CatalogSubtopicEntity subtopic, boolean visible) {
        boolean approved = subtopic.isPending() && visible;
        subtopic.setVisible(visible);
        if (approved) {
            // Its questions could not reach the admin's own copy of the topic while it was waiting.
            catalogPublisher.addApprovedSubtopic(subtopic,
                    catalogQuestionRepository.findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(subtopic.getId()).stream()
                            .filter(CatalogQuestionEntity::isOffered).toList());
        }
    }

    /** Also deletes its child subtopics and every question under them. Copies people already have are kept. */
    @CacheEvict(cacheNames = CacheConfig.CATALOG_SUBTOPICS, allEntries = true)
    @Transactional
    public void deleteSubtopic(Long id) {
        currentUser.requireAdmin();
        catalogSubtopicRepository.delete(findSubtopic(id));
    }

    @Transactional
    public void setQuestionVisible(Long id, boolean visible) {
        currentUser.requireAdmin();
        findQuestion(id).setHidden(!visible);
    }

    @Transactional
    public void updateQuestion(Long id, DraftUpdateRequest request) {
        currentUser.requireAdmin();
        CatalogQuestionEntity question = findQuestion(id);
        question.revise(request.difficulty(), request.question().strip(), request.answer().strip(),
                blankToNull(request.explanation()), blankToNull(request.codeExample()));
        question.reviseOptions(request.options(), request.correctOption());
    }

    @Transactional(readOnly = true)
    public ContentQuestion getQuestion(Long id) {
        currentUser.requireAdmin();
        return toResponse(findQuestion(id));
    }

    @Transactional
    public void deleteQuestion(Long id) {
        currentUser.requireAdmin();
        catalogQuestionRepository.delete(findQuestion(id));
    }

    @Transactional(readOnly = true)
    public DraftCountResponse countDrafts() {
        currentUser.requireAdmin();
        return new DraftCountResponse(catalogQuestionRepository.countByStatus(QuestionStatus.DRAFT));
    }

    /** Publishes every draft of every topic. */
    @Transactional
    public ApproveDraftsResponse approveAll() {
        currentUser.requireAdmin();
        List<CatalogQuestionEntity> drafts = catalogQuestionRepository.findByStatusOrderByIdAsc(QuestionStatus.DRAFT);
        drafts.forEach(CatalogQuestionEntity::publish);
        return new ApproveDraftsResponse(drafts.size(), catalogPublisher.addToOwnTopics(drafts));
    }

    private CatalogSubtopicEntity findSubtopic(Long id) {
        return catalogSubtopicRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Catalog subtopic " + id + " not found"));
    }

    private CatalogQuestionEntity findQuestion(Long id) {
        return catalogQuestionRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Catalog question " + id + " not found"));
    }

    private static ContentQuestion toResponse(CatalogQuestionEntity each) {
        return new ContentQuestion(each.getId(), each.getQuestion(), each.getAnswer(), each.getExplanation(),
                each.getCodeExample(), each.getDifficulty(), each.getType(), each.getStatus() == QuestionStatus.DRAFT,
                !each.isHidden(), each.getQuestionHtml(), each.getAnswerHtml(), each.optionList(),
                each.getCorrectOption());
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
