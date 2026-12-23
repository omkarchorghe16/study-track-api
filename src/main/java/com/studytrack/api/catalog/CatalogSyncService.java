package com.studytrack.api.catalog;

import com.studytrack.api.catalog.CatalogContentDtos.SyncResponse;
import com.studytrack.api.item.ItemContent;
import com.studytrack.api.item.ItemService;
import com.studytrack.api.item.ItemService.CatalogQuestionTemplate;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Copies catalog questions that the current user's copy of a topic does not have yet. A question counts as there
 * when the topic holds one with the same question text; subtopics are matched by name.
 */
@Service
public class CatalogSyncService {
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogQuestionRepository catalogQuestionRepository;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final ItemService itemService;

    public CatalogSyncService(CatalogTopicRepository catalogTopicRepository,
                              CatalogSubtopicRepository catalogSubtopicRepository,
                              CatalogQuestionRepository catalogQuestionRepository, TopicService topicService,
                              SubtopicService subtopicService, ItemService itemService) {
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogQuestionRepository = catalogQuestionRepository;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.itemService = itemService;
    }

    @Transactional
    public SyncResponse syncTopic(Long catalogTopicId) {
        Long ownTopicId = topicService.mapCopiedTopics(List.of(catalogTopicId)).get(catalogTopicId);
        if (ownTopicId == null) {
            throw new NoSuchElementException("You have not added catalog topic " + catalogTopicId);
        }
        return sync(catalogTopicId, ownTopicId);
    }

    @Transactional
    public SyncResponse syncAll() {
        List<Long> all = catalogTopicRepository.findAll().stream().map(CatalogTopicEntity::getId).toList();
        int added = 0;
        int skipped = 0;
        for (Map.Entry<Long, Long> copy : topicService.mapCopiedTopics(all).entrySet()) {
            SyncResponse each = sync(copy.getKey(), copy.getValue());
            added += each.added();
            skipped += each.skipped();
        }
        return new SyncResponse(added, skipped);
    }

    private SyncResponse sync(Long catalogTopicId, Long ownTopicId) {
        List<CatalogSubtopicEntity> subtopics = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(catalogTopicId);
        int added = 0;
        int skipped = 0;
        for (CatalogSubtopicEntity subtopic : subtopics) {
            if (!subtopic.isVisible()) {
                continue;
            }
            List<CatalogQuestionTemplate> templates = catalogQuestionRepository
                    .findByCatalogSubtopicIdOrderBySortOrderAscIdAsc(subtopic.getId()).stream()
                    .filter(CatalogQuestionEntity::isOffered)
                    .map(CatalogQuestionContent::toTemplate)
                    .toList();
            if (templates.isEmpty()) {
                continue;
            }
            Set<String> present = new HashSet<>(itemService.findItemIdsByContentHash(ownTopicId,
                    templates.stream().map(CatalogSyncService::hashOf).toList()).keySet());
            List<CatalogQuestionTemplate> missing = new ArrayList<>();
            for (CatalogQuestionTemplate template : templates) {
                if (present.add(hashOf(template))) {
                    missing.add(template);
                }
            }
            if (missing.isEmpty()) {
                continue;
            }
            Long own = subtopicService.findIdByPath(ownTopicId, namePath(subtopic, subtopics));
            if (own == null) {
                skipped += missing.size();
            } else {
                added += itemService.createCatalogQuestions(own, missing);
            }
        }
        return new SyncResponse(added, skipped);
    }

    private static String hashOf(CatalogQuestionTemplate template) {
        return ItemContent.computeContentHash(template.title(), template.questionHtml());
    }

    private static List<String> namePath(CatalogSubtopicEntity subtopic, List<CatalogSubtopicEntity> all) {
        LinkedList<String> names = new LinkedList<>();
        CatalogSubtopicEntity each = subtopic;
        while (each != null) {
            names.addFirst(each.getName());
            Long parent = each.getParentId();
            each = parent == null ? null
                    : all.stream().filter(candidate -> candidate.getId().equals(parent)).findFirst().orElse(null);
        }
        return names;
    }
}
