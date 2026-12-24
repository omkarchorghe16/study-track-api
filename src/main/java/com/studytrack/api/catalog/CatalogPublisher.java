package com.studytrack.api.catalog;

import com.studytrack.api.item.ItemService;
import com.studytrack.api.subtopic.SubtopicDtos.CreateSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.topic.TopicService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Adds newly approved questions to the current user's copy of the topic, when they added it from the catalog.
 * Copies are matched to the catalog by subtopic names, so a renamed subtopic is skipped.
 */
@Component
class CatalogPublisher {
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final TopicService topicService;
    private final SubtopicService subtopicService;
    private final ItemService itemService;

    CatalogPublisher(CatalogSubtopicRepository catalogSubtopicRepository, TopicService topicService,
                     SubtopicService subtopicService, ItemService itemService) {
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.topicService = topicService;
        this.subtopicService = subtopicService;
        this.itemService = itemService;
    }

    /** Creates the subtopic in the current user's copy of the topic, if they have one, with its questions. */
    void addApprovedSubtopic(CatalogSubtopicEntity subtopic, List<CatalogQuestionEntity> questions) {
        Long topicId = topicService.mapCopiedTopics(List.of(subtopic.getCatalogTopicId())).get(subtopic.getCatalogTopicId());
        if (topicId != null && subtopic.getParentId() == null
                && subtopicService.findIdByPath(topicId, List.of(subtopic.getName())) == null) {
            subtopicService.createSubtopic(new CreateSubtopicRequest(topicId, null, subtopic.getName(), null, null));
        }
        addToOwnTopics(questions);
    }

    int addToOwnTopics(List<CatalogQuestionEntity> questions) {
        int added = 0;
        Map<Long, List<CatalogQuestionEntity>> bySubtopic = questions.stream().collect(
                Collectors.groupingBy(CatalogQuestionEntity::getCatalogSubtopicId, LinkedHashMap::new, Collectors.toList()));
        for (Map.Entry<Long, List<CatalogQuestionEntity>> entry : bySubtopic.entrySet()) {
            CatalogSubtopicEntity subtopic = catalogSubtopicRepository.findById(entry.getKey()).orElseThrow();
            Long topicId = topicService.mapCopiedTopics(List.of(subtopic.getCatalogTopicId())).get(subtopic.getCatalogTopicId());
            if (topicId == null) {
                continue;
            }
            Long ownSubtopicId = subtopicService.findIdByPath(topicId, namePath(subtopic));
            if (ownSubtopicId != null) {
                added += itemService.createCatalogQuestions(ownSubtopicId,
                        entry.getValue().stream().map(CatalogQuestionContent::toTemplate).toList());
            }
        }
        return added;
    }

    private List<String> namePath(CatalogSubtopicEntity subtopic) {
        List<String> names = new ArrayList<>();
        for (CatalogSubtopicEntity each = subtopic; each != null;
             each = each.getParentId() == null ? null : catalogSubtopicRepository.findById(each.getParentId()).orElse(null)) {
            names.addFirst(each.getName());
        }
        return names;
    }
}
