package com.studytrack.api.subtopic;

import com.studytrack.api.content.HtmlSanitizer;
import com.studytrack.api.topic.TopicEntity;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.subtopic.SubtopicDtos.CreateSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.MoveSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.ReplaceSubtopicRequest;
import com.studytrack.api.subtopic.SubtopicDtos.DifficultyCounts;
import com.studytrack.api.subtopic.SubtopicDtos.SubtopicNodeResponse;
import com.studytrack.api.subtopic.SubtopicDtos.SubtopicResponse;
import com.studytrack.api.user.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class SubtopicService {
    private static final int MAX_SUBTOPIC_NAME_LENGTH = 200;

    private final SubtopicRepository subtopicRepository;
    private final TopicService topicService;
    private final HtmlSanitizer htmlSanitizer;
    private final CurrentUser currentUser;

    public SubtopicService(SubtopicRepository subtopicRepository, TopicService topicService, HtmlSanitizer htmlSanitizer,
                        CurrentUser currentUser) {
        this.subtopicRepository = subtopicRepository;
        this.topicService = topicService;
        this.htmlSanitizer = htmlSanitizer;
        this.currentUser = currentUser;
    }

    /** The id of the topic's subtopic with these names from the top down, or null. */
    @Transactional(readOnly = true)
    public Long findIdByPath(Long topicId, List<String> names) {
        List<SubtopicNodeResponse> level = listSubtopicTree(topicId);
        Long id = null;
        for (String name : names) {
            SubtopicNodeResponse match = level.stream().filter(each -> each.name().equals(name)).findFirst().orElse(null);
            if (match == null) {
                return null;
            }
            id = match.id();
            level = match.children();
        }
        return id;
    }

    /** Returns the topic's subtopics as a tree; siblings are ordered by sort order, then id. */
    @Transactional(readOnly = true)
    public List<SubtopicNodeResponse> listSubtopicTree(Long topicId) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        List<SubtopicEntity> subtopics = subtopicRepository.findByTopicIdOrderBySortOrderAscIdAsc(topic.getId());
        long userId = currentUser.getUserId();
        Map<Long, SubtopicRepository.SubtopicItemCount> itemCountsBySubtopic =
                subtopicRepository.countItemsBySubtopic(topic.getId(), userId).stream()
                        .collect(Collectors.toMap(SubtopicRepository.SubtopicItemCount::getSubtopicId, Function.identity()));
        Map<Long, List<SubtopicEntity>> subtopicsByParent = subtopics.stream()
                .collect(Collectors.groupingBy(subtopic -> Objects.requireNonNullElse(subtopic.getParentId(), 0L)));
        return buildNodes(0L, subtopicsByParent, new TreeCounts(itemCountsBySubtopic));
    }

    @Transactional(readOnly = true)
    public SubtopicResponse getSubtopic(Long subtopicId) {
        return toResponse(findOwnedSubtopic(subtopicId));
    }

    @Transactional
    public SubtopicResponse createSubtopic(CreateSubtopicRequest request) {
        TopicEntity topic = topicService.findOwnedTopic(request.topicId());
        if (request.parentId() != null) {
            requireSubtopicInTopic(request.parentId(), topic.getId());
        }
        SubtopicEntity subtopic = new SubtopicEntity(topic.getId());
        subtopic.setParentId(request.parentId());
        subtopic.setName(request.name().strip());
        subtopic.setDescriptionHtml(htmlSanitizer.sanitizeHtml(request.descriptionHtml()));
        subtopic.setSortOrder(request.sortOrder() != null
                ? request.sortOrder()
                : subtopicRepository.findMaxSortOrder(topic.getId(), request.parentId()) + 1);
        return toResponse(subtopicRepository.save(subtopic));
    }

    @Transactional
    public SubtopicResponse replaceSubtopic(Long subtopicId, ReplaceSubtopicRequest request) {
        currentUser.requireAdmin("edit a subtopic");
        SubtopicEntity subtopic = findOwnedSubtopic(subtopicId);
        subtopic.setName(request.name().strip());
        subtopic.setDescriptionHtml(htmlSanitizer.sanitizeHtml(request.descriptionHtml()));
        if (request.sortOrder() != null) {
            subtopic.setSortOrder(request.sortOrder());
        }
        return toResponse(subtopicRepository.saveAndFlush(subtopic));
    }

    /** Moves a subtopic under another subtopic of the same topic (or to the top level); never under itself or a descendant. */
    @Transactional
    public SubtopicResponse moveSubtopic(Long subtopicId, MoveSubtopicRequest request) {
        currentUser.requireAdmin("move a subtopic");
        SubtopicEntity subtopic = findOwnedSubtopic(subtopicId);
        Long newParentId = request.parentId();
        if (newParentId != null) {
            requireSubtopicInTopic(newParentId, subtopic.getTopicId());
            if (isSelfOrDescendant(newParentId, subtopic)) {
                throw new IllegalArgumentException("A subtopic cannot be moved under itself or one of its subtopics");
            }
        }
        subtopic.setParentId(newParentId);
        subtopic.setSortOrder(request.sortOrder());
        return toResponse(subtopicRepository.saveAndFlush(subtopic));
    }

    /** Deletes the subtopic with its subtopics and all their items (database cascade). */
    @Transactional
    public void deleteSubtopic(Long subtopicId) {
        currentUser.requireAdmin("delete a subtopic");
        subtopicRepository.delete(findOwnedSubtopic(subtopicId));
    }

    /** A subtopic to create with its subtopics; {@code sourceId} identifies it in the result of {@link #copySubtopicTree}. */
    public record SubtopicTemplate(Long sourceId, String name, List<SubtopicTemplate> children) {
    }

    /**
     * Creates the templates (and their subtopics, in order) in a topic. Returns the id of each created subtopic,
     * keyed by the template's {@code sourceId}.
     */
    @Transactional
    public Map<Long, Long> copySubtopicTree(Long topicId, List<SubtopicTemplate> templates) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        Map<Long, Long> subtopicIdsBySourceId = new HashMap<>();
        saveSubtopicTemplates(topic.getId(), null, templates, subtopicIdsBySourceId);
        return subtopicIdsBySourceId;
    }

    private void saveSubtopicTemplates(Long topicId, Long parentId, List<SubtopicTemplate> templates,
                                    Map<Long, Long> subtopicIdsBySourceId) {
        int sortOrder = 0;
        for (SubtopicTemplate template : templates) {
            SubtopicEntity subtopic = new SubtopicEntity(topicId);
            subtopic.setParentId(parentId);
            subtopic.setName(template.name());
            subtopic.setSortOrder(sortOrder);
            sortOrder++;
            SubtopicEntity saved = subtopicRepository.save(subtopic);
            subtopicIdsBySourceId.put(template.sourceId(), saved.getId());
            saveSubtopicTemplates(topicId, saved.getId(), template.children(), subtopicIdsBySourceId);
        }
    }

    /** The ids of the subtopic and of all its subtopics, at every depth; the subtopic must belong to the current user. */
    @Transactional(readOnly = true)
    public List<Long> findSubtreeSubtopicIds(Long subtopicId) {
        SubtopicEntity subtopic = findOwnedSubtopic(subtopicId);
        Map<Long, List<SubtopicEntity>> childrenByParentId = subtopicRepository
                .findByTopicIdOrderBySortOrderAscIdAsc(subtopic.getTopicId()).stream()
                .filter(each -> each.getParentId() != null)
                .collect(Collectors.groupingBy(SubtopicEntity::getParentId));
        List<Long> subtopicIds = new ArrayList<>(List.of(subtopic.getId()));
        for (int index = 0; index < subtopicIds.size(); index++) {
            childrenByParentId.getOrDefault(subtopicIds.get(index), List.of())
                    .forEach(child -> subtopicIds.add(child.getId()));
        }
        return subtopicIds;
    }

    /** The subtopic at the end of a path and how many subtopics had to be created for it. */
    public record SubtopicPathResult(SubtopicEntity subtopic, int createdSubtopicCount) {
    }

    /**
     * Walks {@code names} ("Spring Boot", "Security") down from the topic's top level, matching
     * existing subtopics by name (case-insensitive) and creating missing ones after their siblings.
     */
    @Transactional
    public SubtopicPathResult findOrCreateSubtopicPath(Long topicId, List<String> names) {
        if (names.isEmpty()) {
            throw new IllegalArgumentException("A subtopic path needs at least one name");
        }
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        List<SubtopicEntity> subtopics = new ArrayList<>(subtopicRepository.findByTopicIdOrderBySortOrderAscIdAsc(topic.getId()));
        SubtopicEntity current = null;
        int createdCount = 0;
        for (String rawName : names) {
            String name = rawName.strip();
            String subtopicName = name.length() > MAX_SUBTOPIC_NAME_LENGTH ? name.substring(0, MAX_SUBTOPIC_NAME_LENGTH) : name;
            Long parentId = current == null ? null : current.getId();
            Optional<SubtopicEntity> existing = subtopics.stream()
                    .filter(subtopic -> Objects.equals(subtopic.getParentId(), parentId))
                    .filter(subtopic -> subtopic.getName().equalsIgnoreCase(subtopicName))
                    .findFirst();
            if (existing.isPresent()) {
                current = existing.get();
                continue;
            }
            SubtopicEntity created = new SubtopicEntity(topic.getId());
            created.setParentId(parentId);
            created.setName(subtopicName);
            created.setSortOrder(subtopicRepository.findMaxSortOrder(topic.getId(), parentId) + 1);
            current = subtopicRepository.saveAndFlush(created);
            subtopics.add(current);
            createdCount++;
        }
        return new SubtopicPathResult(current, createdCount);
    }

    /** Returns the subtopic if its topic belongs to the current user; other users' subtopics are reported as missing. */
    @Transactional(readOnly = true)
    public SubtopicEntity findOwnedSubtopic(Long subtopicId) {
        return subtopicRepository.findOwnedSubtopic(subtopicId, currentUser.getUserId())
                .orElseThrow(() -> new NoSuchElementException("Subtopic " + subtopicId + " not found"));
    }

    /** Every subtopic of the topic with its name and those above it, such as "Collections Maps". */
    public Map<Long, String> findPathNames(Long topicId) {
        Map<Long, SubtopicEntity> subtopics = subtopicRepository.findByTopicIdOrderBySortOrderAscIdAsc(topicId).stream()
                .collect(Collectors.toMap(SubtopicEntity::getId, Function.identity()));
        return subtopics.values().stream().collect(Collectors.toMap(SubtopicEntity::getId, subtopic -> {
            StringBuilder names = new StringBuilder(subtopic.getName());
            for (SubtopicEntity above = subtopics.get(subtopic.getParentId()); above != null;
                    above = subtopics.get(above.getParentId())) {
                names.insert(0, above.getName() + " ");
            }
            return names.toString();
        }));
    }

    private void requireSubtopicInTopic(Long subtopicId, Long topicId) {
        SubtopicEntity parent = findOwnedSubtopic(subtopicId);
        if (!parent.getTopicId().equals(topicId)) {
            throw new IllegalArgumentException("Parent subtopic " + subtopicId + " belongs to another topic");
        }
    }

    private boolean isSelfOrDescendant(Long candidateId, SubtopicEntity subtopic) {
        Map<Long, Long> parentById = subtopicRepository.findByTopicIdOrderBySortOrderAscIdAsc(subtopic.getTopicId())
                .stream()
                .filter(each -> each.getParentId() != null)
                .collect(Collectors.toMap(SubtopicEntity::getId, SubtopicEntity::getParentId));
        Long current = candidateId;
        while (current != null) {
            if (current.equals(subtopic.getId())) {
                return true;
            }
            current = parentById.get(current);
        }
        return false;
    }

    private List<SubtopicNodeResponse> buildNodes(Long parentKey, Map<Long, List<SubtopicEntity>> subtopicsByParent,
                                               TreeCounts counts) {
        List<SubtopicNodeResponse> nodes = new ArrayList<>();
        for (SubtopicEntity subtopic : subtopicsByParent.getOrDefault(parentKey, List.of())) {
            List<SubtopicNodeResponse> children = buildNodes(subtopic.getId(), subtopicsByParent, counts);
            SubtopicRepository.SubtopicItemCount own = counts.itemCounts().get(subtopic.getId());
            long itemCount = own == null ? 0 : own.getItemCount();
            long doneCount = own == null ? 0 : own.getDoneCount();
            long totalItemCount = itemCount + children.stream().mapToLong(SubtopicNodeResponse::totalItemCount).sum();
            long totalDoneCount = doneCount + children.stream().mapToLong(SubtopicNodeResponse::totalDoneCount).sum();
            DifficultyCounts difficultyCounts = children.stream().map(SubtopicNodeResponse::difficultyCounts)
                    .reduce(own == null ? DifficultyCounts.NONE : new DifficultyCounts(own.getEasyCount(),
                            own.getEasyDoneCount(), own.getMediumCount(), own.getMediumDoneCount(), own.getHardCount(),
                            own.getHardDoneCount()), DifficultyCounts::plus);
            nodes.add(new SubtopicNodeResponse(subtopic.getId(), subtopic.getParentId(), subtopic.getName(),
                    subtopic.getDescriptionHtml(), subtopic.getSortOrder(), itemCount, totalItemCount, doneCount,
                    totalDoneCount, TopicService.percentOf(totalDoneCount, totalItemCount),
                    totalItemCount > 0 && totalDoneCount == totalItemCount,
                    totalItemCount > 0 && totalDoneCount == totalItemCount, difficultyCounts, children));
        }
        return nodes;
    }

    private record TreeCounts(Map<Long, SubtopicRepository.SubtopicItemCount> itemCounts) {
    }

    private SubtopicResponse toResponse(SubtopicEntity subtopic) {
        return new SubtopicResponse(subtopic.getId(), subtopic.getTopicId(), subtopic.getParentId(), subtopic.getName(),
                subtopic.getDescriptionHtml(), subtopic.getSortOrder(), subtopic.getCreatedAt(), subtopic.getUpdatedAt());
    }
}
