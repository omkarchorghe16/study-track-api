package com.studytrack.api.catalog;

import com.studytrack.api.config.CacheConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes a saved role's topics and subtopics with AI. Each waits for the admin's approval. */
@Component
public class CatalogRoleTopicWriter {
    private static final Logger log = LoggerFactory.getLogger(CatalogRoleTopicWriter.class);

    private final CatalogTrackRepository catalogTrackRepository;
    private final CatalogTopicRepository catalogTopicRepository;
    private final CatalogSubtopicRepository catalogSubtopicRepository;
    private final CatalogRoleAi catalogRoleAi;
    private final TransactionTemplate transaction;

    public CatalogRoleTopicWriter(CatalogTrackRepository catalogTrackRepository,
                                  CatalogTopicRepository catalogTopicRepository,
                                  CatalogSubtopicRepository catalogSubtopicRepository, CatalogRoleAi catalogRoleAi,
                                  TransactionTemplate transaction) {
        this.catalogTrackRepository = catalogTrackRepository;
        this.catalogTopicRepository = catalogTopicRepository;
        this.catalogSubtopicRepository = catalogSubtopicRepository;
        this.catalogRoleAi = catalogRoleAi;
        this.transaction = transaction;
    }

    @CacheEvict(cacheNames = {CacheConfig.CATALOG_TRACKS, CacheConfig.CATALOG_SUBTOPICS}, allEntries = true)
    public void write(Long trackId) {
        try {
            CatalogTrackEntity track = catalogTrackRepository.findById(trackId).orElse(null);
            if (track == null || track.getTopicsStatus() == null) {
                return;
            }
            Syllabus syllabus = catalogRoleAi.ask(
                    CatalogRolePrompt.buildTopicsRequest(track.getName(), track.getDescription()), Syllabus.class);
            Map<String, List<String>> topics = readTopics(syllabus);
            if (topics.isEmpty()) {
                fail(trackId, "The AI gave no topics");
                return;
            }
            transaction.executeWithoutResult(status -> save(trackId, topics));
        } catch (ResponseStatusException exception) {
            fail(trackId, exception.getReason());
        } catch (RuntimeException exception) {
            log.error("Could not write the topics of a role: trackId={}", trackId, exception);
            fail(trackId, "Could not write the topics");
        }
    }

    private void save(Long trackId, Map<String, List<String>> topics) {
        CatalogTrackEntity track = catalogTrackRepository.findById(trackId).orElse(null);
        if (track == null) {
            return;
        }
        // Topics added meanwhile, by a CSV import or another instance, are left as they are.
        if (catalogTopicRepository.findByTrackIdOrderBySortOrderAscNameAsc(trackId).isEmpty()) {
            int topicOrder = 0;
            for (Map.Entry<String, List<String>> each : topics.entrySet()) {
                CatalogTopicEntity topic = new CatalogTopicEntity(trackId, each.getKey(), topicOrder++);
                topic.setVisible(false);
                Long topicId = catalogTopicRepository.save(topic).getId();
                int order = 0;
                for (String subtopic : each.getValue()) {
                    CatalogSubtopicEntity waiting = new CatalogSubtopicEntity(topicId, null, subtopic, order++);
                    waiting.awaitApproval();
                    catalogSubtopicRepository.save(waiting);
                }
            }
        }
        track.setTopicsState(null, null);
    }

    private void fail(Long trackId, String message) {
        log.warn("Topics of a role not written: trackId={}", trackId);
        transaction.executeWithoutResult(status -> catalogTrackRepository.findById(trackId)
                .ifPresent(track -> track.setTopicsState(TopicsStatus.FAILED,
                        CatalogRoleAi.clean(message, 500))));
    }

    /** Topic name to its subtopic names, in the AI's order, without blanks, repeats or empty topics. */
    private static Map<String, List<String>> readTopics(Syllabus syllabus) {
        Map<String, List<String>> topics = new LinkedHashMap<>();
        Map<String, String> seen = new LinkedHashMap<>();
        for (Topic each : CatalogRoleAi.orEmpty(syllabus.topics())) {
            String name = CatalogRoleAi.clean(each.name(), CatalogRoleAi.MAX_NAME_LENGTH);
            Map<String, String> subtopics = new LinkedHashMap<>();
            for (String subtopic : CatalogRoleAi.orEmpty(each.subtopics())) {
                String cleaned = CatalogRoleAi.clean(subtopic, 200);
                if (!cleaned.isEmpty()) {
                    subtopics.putIfAbsent(CatalogRoleAi.keyOf(cleaned), cleaned);
                }
            }
            if (!name.isEmpty() && !subtopics.isEmpty() && seen.putIfAbsent(CatalogRoleAi.keyOf(name), name) == null) {
                topics.put(name, new ArrayList<>(subtopics.values()));
            }
        }
        return topics;
    }

    private record Syllabus(List<Topic> topics) {
    }

    private record Topic(String name, List<String> subtopics) {
    }
}
