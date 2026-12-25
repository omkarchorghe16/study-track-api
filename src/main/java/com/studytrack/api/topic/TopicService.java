package com.studytrack.api.topic;

import com.studytrack.api.topic.TopicDtos.TopicRequest;
import com.studytrack.api.topic.TopicDtos.TopicResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.NoSuchElementException;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TopicService {
    private final TopicRepository topicRepository;
    private final CurrentUser currentUser;

    public TopicService(TopicRepository topicRepository, CurrentUser currentUser) {
        this.topicRepository = topicRepository;
        this.currentUser = currentUser;
    }

    @Transactional(readOnly = true)
    public List<TopicResponse> listTopics() {
        List<TopicEntity> topics = topicRepository.findByUserIdPreferredFirst(currentUser.getUserId());
        if (topics.isEmpty()) {
            return List.of();
        }
        TopicCounts counts = readCounts(topics.stream().map(TopicEntity::getId).toList());
        return topics.stream().map(topic -> toResponse(topic, counts)).toList();
    }

    @Transactional(readOnly = true)
    public TopicResponse getTopic(Long topicId) {
        return toResponseWithCounts(findOwnedTopic(topicId));
    }

    @Transactional
    public TopicResponse createTopic(TopicRequest request) {
        long userId = currentUser.getUserId();
        String name = request.name().strip();
        if (topicRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw duplicateName(name);
        }
        TopicEntity topic = new TopicEntity(userId);
        applyRequest(topic, request, name);
        topic.setSortOrder(request.sortOrder() != null
                ? request.sortOrder()
                : topicRepository.findMaxSortOrder(userId) + 1);
        TopicEntity saved = topicRepository.save(topic);
        return toResponse(saved, TopicCounts.EMPTY);
    }

    /**
     * Creates a topic copied from a catalog topic. Fails with 409 when the user already copied it or
     * already has a topic with that name.
     */
    @Transactional
    public TopicResponse createTopicFromCatalog(Long catalogTopicId, String name, String description,
                                                    String icon) {
        long userId = currentUser.getUserId();
        if (!topicRepository.findByUserIdAndCatalogTopicIdIn(userId, List.of(catalogTopicId)).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already added this topic");
        }
        if (topicRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw duplicateName(name);
        }
        TopicEntity topic = new TopicEntity(userId);
        topic.setName(name);
        topic.setDescription(blankToNull(description));
        topic.setIcon(blankToNull(icon));
        topic.setCatalogTopicId(catalogTopicId);
        topic.setSortOrder(topicRepository.findMaxSortOrder(userId) + 1);
        return toResponse(topicRepository.save(topic), TopicCounts.EMPTY);
    }

    /** Maps each given catalog topic id the user already copied to the id of the user's topic. */
    @Transactional(readOnly = true)
    public Map<Long, Long> mapCopiedTopics(List<Long> catalogTopicIds) {
        if (catalogTopicIds.isEmpty()) {
            return Map.of();
        }
        return topicRepository.findByUserIdAndCatalogTopicIdIn(currentUser.getUserId(), catalogTopicIds)
                .stream()
                .collect(Collectors.toMap(TopicEntity::getCatalogTopicId, TopicEntity::getId));
    }

    @Transactional
    public TopicResponse replaceTopic(Long topicId, TopicRequest request) {
        currentUser.requireAdmin("edit a topic");
        TopicEntity topic = findOwnedTopic(topicId);
        String name = request.name().strip();
        if (topicRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(topic.getUserId(), name, topicId)) {
            throw duplicateName(name);
        }
        applyRequest(topic, request, name);
        if (request.sortOrder() != null) {
            topic.setSortOrder(request.sortOrder());
        }
        return toResponseWithCounts(topicRepository.saveAndFlush(topic));
    }

    /** Takes the topic out of the user's list, or puts it back. Progress is kept, so anyone may do it to their own. */
    @Transactional
    public TopicResponse setRemoved(Long topicId, boolean removed) {
        TopicEntity topic = findOwnedTopic(topicId);
        topic.setArchived(removed);
        return toResponseWithCounts(topicRepository.saveAndFlush(topic));
    }

    /** The catalog topic that the current user's topic of this name was copied from, if it was copied. */
    @Transactional(readOnly = true)
    public Optional<Long> findCatalogSource(String name) {
        return topicRepository.findByUserIdAndNameIgnoreCase(currentUser.getUserId(), name)
                .map(TopicEntity::getCatalogTopicId);
    }

    /** Renames the current user's copy of a catalog topic, if they have one. */
    @Transactional
    public void renameCopy(Long catalogTopicId, String name) {
        long userId = currentUser.getUserId();
        topicRepository.findByUserIdAndCatalogTopicIdIn(userId, List.of(catalogTopicId)).forEach(topic -> {
            if (topicRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, topic.getId())) {
                throw duplicateName(name);
            }
            topic.setName(name);
        });
    }

    /** Like {@link #mapCopiedTopics}, without the topics the user removed. */
    @Transactional(readOnly = true)
    public Map<Long, Long> mapListedTopics(List<Long> catalogTopicIds) {
        return catalogTopicIds.isEmpty() ? Map.of()
                : topicRepository.findByUserIdAndCatalogTopicIdIn(currentUser.getUserId(), catalogTopicIds).stream()
                .filter(topic -> !topic.isArchived())
                .collect(Collectors.toMap(TopicEntity::getCatalogTopicId, TopicEntity::getId));
    }

    /** Puts a removed copy of the catalog topic back; empty when there is none. */
    @Transactional
    public Optional<TopicResponse> restoreCopy(Long catalogTopicId) {
        return topicRepository.findByUserIdAndCatalogTopicIdIn(currentUser.getUserId(), List.of(catalogTopicId)).stream()
                .filter(TopicEntity::isArchived)
                .findFirst()
                .map(topic -> setRemoved(topic.getId(), false));
    }

    /** Deletes the topic with all its subtopics and items (database cascade). */
    @Transactional
    public void deleteTopic(Long topicId) {
        currentUser.requireAdmin("delete a topic");
        topicRepository.delete(findOwnedTopic(topicId));
    }

    /** Returns the topic if it belongs to the current user; other users' topics are reported as missing. */
    @Transactional(readOnly = true)
    public TopicEntity findOwnedTopic(Long topicId) {
        return topicRepository.findByIdAndUserId(topicId, currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Topic " + topicId + " not found"));
    }

    private void applyRequest(TopicEntity topic, TopicRequest request, String name) {
        topic.setName(name);
        topic.setDescription(blankToNull(request.description()));
        topic.setIcon(blankToNull(request.icon()));
        topic.setArchived(Boolean.TRUE.equals(request.archived()));
    }

    private ResponseStatusException duplicateName(String name) {
        return new ResponseStatusException(HttpStatus.CONFLICT, "A topic named \"" + name + "\" already exists");
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

    private TopicResponse toResponseWithCounts(TopicEntity topic) {
        return toResponse(topic, readCounts(List.of(topic.getId())));
    }

    private TopicCounts readCounts(List<Long> topicIds) {
        long userId = currentUser.getUserId();
        Map<Long, Long> subtopicCounts = topicRepository.countSubtopicsByTopic(topicIds).stream()
                .collect(Collectors.toMap(TopicRepository.TopicCount::getTopicId,
                        TopicRepository.TopicCount::getSubtopicCount));
        Map<Long, Long> completedSubtopicCounts = topicRepository.countCompletedSubtopicsByTopic(topicIds, userId)
                .stream()
                .collect(Collectors.toMap(TopicRepository.TopicCount::getTopicId,
                        TopicRepository.TopicCount::getSubtopicCount));
        Map<Long, TopicRepository.TopicItemCount> itemCounts =
                topicRepository.countItemsByTopic(topicIds, userId).stream()
                        .collect(Collectors.toMap(TopicRepository.TopicItemCount::getTopicId, Function.identity()));
        Map<Long, String> roles = topicRepository.findRoles(topicIds).stream()
                .collect(Collectors.toMap(TopicRepository.TopicRole::getTopicId, TopicRepository.TopicRole::getRole));
        return new TopicCounts(subtopicCounts, completedSubtopicCounts, itemCounts, roles);
    }

    private TopicResponse toResponse(TopicEntity topic, TopicCounts counts) {
        Long topicId = topic.getId();
        TopicRepository.TopicItemCount items = counts.itemCounts().get(topicId);
        long itemCount = items == null ? 0 : items.getItemCount();
        long doneCount = items == null ? 0 : items.getDoneCount();
        long learningCount = items == null ? 0 : items.getLearningCount();
        return new TopicResponse(topicId, topic.getName(), topic.getDescription(), topic.getIcon(),
                topic.getSortOrder(), topic.isArchived(), counts.subtopicCounts().getOrDefault(topicId, 0L),
                counts.completedSubtopicCounts().getOrDefault(topicId, 0L), itemCount, doneCount, learningCount,
                percentOf(doneCount, itemCount), topic.getCreatedAt(), topic.getUpdatedAt(),
                counts.roles().get(topicId));
    }

    /** Whole percent, rounded down so 100 means every item is done. */
    public static int percentOf(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return (int) (part * 100 / total);
    }

    private record TopicCounts(Map<Long, Long> subtopicCounts, Map<Long, Long> completedSubtopicCounts,
                                 Map<Long, TopicRepository.TopicItemCount> itemCounts,
                               Map<Long, String> roles) {
        static final TopicCounts EMPTY = new TopicCounts(Map.of(), Map.of(), Map.of(), Map.of());
    }
}
