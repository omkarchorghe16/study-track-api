package com.studytrack.api.catalog;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Finds the topic and subtopic new content belongs to. One the role lacks is added, hidden until an admin approves it. */
@Service
public class CatalogPlaceService {
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;

    public CatalogPlaceService(CatalogTopicRepository catalogTopicRepository,
                               CatalogSubtopicRepository catalogSubtopicRepository) {
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
    }

    @Transactional
    public Long findOrAddTopic(Long trackId, String name) {
        List<CatalogTopicEntity> topics = catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId);
        return topics.stream().filter(each -> each.getName().equalsIgnoreCase(name)).findFirst()
                .map(CatalogTopicEntity::getId)
                .orElseGet(() -> {
                    int order = topics.stream().mapToInt(CatalogTopicEntity::getSortOrder).max().orElse(-1) + 1;
                    CatalogTopicEntity topic = new CatalogTopicEntity(trackId, name, order);
                    topic.setVisible(false);
                    return catalogTopicRepository.save(topic).getId();
                });
    }

    @Transactional
    public Long findOrAddSubtopic(Long topicId, String name) {
        List<CatalogSubtopicEntity> subtopics = catalogSubtopicRepository
                .findByCatalogTopicIdOrderBySortOrderAscIdAsc(topicId);
        return subtopics.stream().filter(each -> each.getName().equalsIgnoreCase(name)).findFirst()
                .map(CatalogSubtopicEntity::getId)
                .orElseGet(() -> {
                    int order = subtopics.stream().mapToInt(CatalogSubtopicEntity::getSortOrder).max().orElse(-1) + 1;
                    CatalogSubtopicEntity subtopic = new CatalogSubtopicEntity(topicId, null, name, order);
                    subtopic.awaitApproval();
                    return catalogSubtopicRepository.save(subtopic).getId();
                });
    }
}
