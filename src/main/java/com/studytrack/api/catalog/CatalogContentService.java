package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogContentDtos.ContentQuestion;
import com.studytrack.api.catalog.CatalogContentDtos.ContentSubtopic;
import com.studytrack.api.catalog.CatalogContentDtos.DraftCountResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.ApproveResponse;
import com.studytrack.api.catalog.CatalogDraftDtos.DraftUpdateRequest;
import com.studytrack.api.config.CacheConfig;
import com.studytrack.api.user.CurrentUser;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/** An admin's view of one catalog topic: show, hide, correct and delete its subtopics and questions. */
@Service
public class CatalogContentService {
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final CatalogPublisher catalogPublisher;
    private final CurrentUser currentUser;

    public CatalogContentService(CatalogTopicRepository catalogTopicRepository,
                                 CatalogSubtopicRepository catalogSubtopicRepository,
                                 CatalogQuestionRepository catalogQuestionRepository,
                                 CatalogPublisher catalogPublisher, CurrentUser currentUser) {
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

    @CacheEvict(cacheNames = CacheConfig.CATALOG_SUBTOPICS, allEntries = true)
    @Transactional
    public void setSubtopicVisible(Long id, boolean visible) {
        currentUser.requireAdmin();
        CatalogSubtopicEntity subtopic = findSubtopic(id);
        boolean approved = subtopic.isPending() && visible;
        subtopic.setVisible(visible);
        if (approved) {
            // Its questions could not reach the admin's own copy of the topic while it was waiting.
            catalogPublisher.addApprovedSubtopic(subtopic,
                    catalogQuestionRepository.findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(id).stream()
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
        findQuestion(id).revise(request.difficulty(), request.question().strip(), request.answer().strip(),
                blankToNull(request.explanation()), blankToNull(request.codeExample()));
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
    public ApproveResponse approveAll() {
        currentUser.requireAdmin();
        List<CatalogQuestionEntity> drafts = catalogQuestionRepository.findByStatusOrderByIdAsc(QuestionStatus.DRAFT);
        drafts.forEach(CatalogQuestionEntity::publish);
        return new ApproveResponse(drafts.size(), catalogPublisher.addToOwnTopics(drafts));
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
                !each.isHidden());
    }

    private static String blankToNull(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }
}
