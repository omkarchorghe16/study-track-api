package com.studytrack.api.item;

import org.springframework.data.domain.Pageable;
import com.studytrack.api.item.ItemDtos.NextItemResponse;
import java.util.Arrays;
import java.util.ArrayList;
import com.studytrack.api.content.HtmlSanitizer;
import com.studytrack.api.item.ItemDtos.DuplicateCheckRequest;
import com.studytrack.api.item.ItemDtos.DuplicateItemResponse;
import com.studytrack.api.item.ItemDtos.ItemPageResponse;
import com.studytrack.api.item.ItemDtos.ItemProgressResponse;
import com.studytrack.api.item.ItemDtos.ItemRequest;
import com.studytrack.api.item.ItemDtos.ItemResponse;
import com.studytrack.api.item.ItemDtos.ItemSummaryResponse;
import com.studytrack.api.item.ItemDtos.SavedItemResponse;
import com.studytrack.api.item.ItemDtos.SavedPageResponse;
import com.studytrack.api.media.MediaService;
import com.studytrack.api.topic.TopicEntity;
import com.studytrack.api.topic.TopicService;
import com.studytrack.api.subtopic.SubtopicEntity;
import com.studytrack.api.subtopic.SubtopicService;
import com.studytrack.api.user.CurrentUser;
import java.util.Objects;
import java.util.HashMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ItemService {
    private static final int MAX_DUPLICATES = 5;

    private final StudyItemRepository studyItemRepository;
    private final TagRepository tagRepository;
    private final SubtopicService subtopicService;
    private final TopicService topicService;
    private final MediaService mediaService;
    private final HtmlSanitizer htmlSanitizer;
    private final CurrentUser currentUser;

    public ItemService(StudyItemRepository studyItemRepository, TagRepository tagRepository,
                       SubtopicService subtopicService, TopicService topicService, MediaService mediaService,
                       HtmlSanitizer htmlSanitizer, CurrentUser currentUser) {
        this.studyItemRepository = studyItemRepository;
        this.tagRepository = tagRepository;
        this.subtopicService = subtopicService;
        this.topicService = topicService;
        this.mediaService = mediaService;
        this.htmlSanitizer = htmlSanitizer;
        this.currentUser = currentUser;
    }

    /**
     * One page of the subtopic's items. With {@code includeSubtopics} the items of all its subtopics (at every depth)
     * are listed too, ordered by subtopic, then item.
     */
    @Transactional(readOnly = true)
    public ItemPageResponse listSubtopicItems(Long subtopicId, boolean includeSubtopics, Difficulty difficulty, String tag,
                                          ItemStatus status, Boolean multipleChoice, String search, int page, int size) {
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(subtopicId);
        List<Long> subtopicIds = includeSubtopics ? subtopicService.findSubtreeSubtopicIds(subtopic.getId()) : List.of(subtopic.getId());
        String tagName = tag == null || tag.isBlank() ? null : normalizeTag(tag);
        long userId = currentUser.getUserId();
        Function<Pageable, Page<StudyItemEntity>> items = pageable -> studyItemRepository.findSubtopicItems(subtopicIds,
                difficulty, tagName, status, status == ItemStatus.NOT_STARTED, multipleChoice, userId, pageable);
        return toPage(findPage(items, subtopic.getTopicId(), search, PageRequest.of(page, size)), page, size);
    }

    /** One page of the items of all the topic's subtopics, ordered by subtopic, then item. */
    @Transactional(readOnly = true)
    public ItemPageResponse listTopicItems(Long topicId, Difficulty difficulty, String tag, ItemStatus status,
                                            Boolean multipleChoice, String search, int page, int size) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        String tagName = tag == null || tag.isBlank() ? null : normalizeTag(tag);
        Function<Pageable, Page<StudyItemEntity>> items = pageable -> studyItemRepository.findTopicItems(topic.getId(),
                difficulty, tagName, status, status == ItemStatus.NOT_STARTED, multipleChoice, currentUser.getUserId(), pageable);
        return toPage(findPage(items, topic.getId(), search, PageRequest.of(page, size)), page, size);
    }

    /** The subtopics that hold a question {@link #listTopicItems} finds with the same filters. */
    @Transactional(readOnly = true)
    public Set<Long> findMatchingSubtopicIds(Long topicId, String search, Difficulty difficulty, ItemStatus status,
                                             Boolean multipleChoice) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        List<StudyItemEntity> items = studyItemRepository.findTopicItems(topic.getId(), difficulty, null, status,
                status == ItemStatus.NOT_STARTED, multipleChoice, currentUser.getUserId(), Pageable.unpaged()).getContent();
        return keepMatching(items, topic.getId(), search).stream().map(StudyItemEntity::getSubtopicId)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    /** A page of the items, or with a search of those that match it. A topic is small enough to match in memory. */
    private Page<StudyItemEntity> findPage(Function<Pageable, Page<StudyItemEntity>> items, Long topicId, String search,
                                           Pageable pageable) {
        if (search == null || search.isBlank()) {
            return items.apply(pageable);
        }
        List<StudyItemEntity> matching = keepMatching(items.apply(Pageable.unpaged()).getContent(), topicId, search);
        List<StudyItemEntity> shown = matching.stream().skip(pageable.getOffset()).limit(pageable.getPageSize()).toList();
        return new PageImpl<>(shown, pageable, matching.size());
    }

    /** Those with every word of the search somewhere in the question or in the names of its subtopics, in any order. */
    private List<StudyItemEntity> keepMatching(List<StudyItemEntity> items, Long topicId, String search) {
        String[] words = search.strip().toLowerCase(Locale.ROOT).split("\\s+");
        Map<Long, String> pathNames = subtopicService.findPathNames(topicId);
        return items.stream().filter(item -> {
            String text = (pathNames.getOrDefault(item.getSubtopicId(), "") + " " + item.getTitle()).toLowerCase(Locale.ROOT);
            return Arrays.stream(words).allMatch(text::contains);
        }).toList();
    }

    /** Where to carry on: in the topic, or in one of its subtopics with everything below it. */
    @Transactional(readOnly = true)
    public NextItemResponse findNextItem(Long topicId, Long subtopicId, Boolean multipleChoice) {
        TopicEntity topic = topicService.findOwnedTopic(topicId);
        long userId = currentUser.getUserId();
        List<StudyItemEntity> items = subtopicId == null
                ? studyItemRepository.findTopicItems(topic.getId(), null, null, null, false, multipleChoice, userId, Pageable.unpaged())
                        .getContent()
                : studyItemRepository.findSubtopicItems(
                        subtopicService.findSubtreeSubtopicIds(subtopicService.findOwnedSubtopic(subtopicId).getId()),
                        null, null, null, false, multipleChoice, userId, Pageable.unpaged()).getContent();
        List<Long> ids = items.stream().map(StudyItemEntity::getId).toList();
        Map<Long, ItemProgressResponse> progress = findProgress(ids);
        Set<Long> answered = findLastAnswers(ids).keySet();
        for (int position = 0; position < items.size(); position++) {
            StudyItemEntity item = items.get(position);
            if (item.getItemType() == ItemType.QUESTION && !answered.contains(item.getId())
                    && progress.getOrDefault(item.getId(), ItemProgressResponse.NOT_STARTED).status() != ItemStatus.DONE) {
                return new NextItemResponse(item.getId(), position);
            }
        }
        return new NextItemResponse(null, null);
    }

    private Map<Long, Boolean> findLastAnswers(List<Long> itemIds) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        return studyItemRepository.findAnswers(currentUser.getUserId(), itemIds).stream()
                .collect(Collectors.toMap(StudyItemRepository.AnswerRow::getItemId,
                        StudyItemRepository.AnswerRow::getCorrect, (earlier, later) -> later));
    }

    private ItemPageResponse toPage(Page<StudyItemEntity> items, int page, int size) {
        Map<Long, ItemProgressResponse> progressByItem = findProgress(
                items.getContent().stream().map(StudyItemEntity::getId).toList());
        Map<Long, Boolean> answers = findLastAnswers(items.getContent().stream().map(StudyItemEntity::getId).toList());
        List<ItemSummaryResponse> summaries = items.getContent().stream()
                .map(item -> toSummary(item, progressByItem.getOrDefault(item.getId(), ItemProgressResponse.NOT_STARTED),
                        answers.get(item.getId())))
                .toList();
        return new ItemPageResponse(summaries, page, size, items.getTotalElements(), items.getTotalPages());
    }

    /** One page of the questions the user bookmarked or wrote notes on. */
    @Transactional(readOnly = true)
    public SavedPageResponse listSavedItems(Difficulty difficulty, QuestionKind kind, int page, int size) {
        return toSavedPage(studyItemRepository.findSavedItems(currentUser.getUserId(), difficulty,
                kind == null ? null : kind.tag(), kind == QuestionKind.THEORY, PageRequest.of(page, size)), page, size);
    }

    /** One page of the items that have notes, ordered by topic and subtopic. */
    @Transactional(readOnly = true)
    public SavedPageResponse listNotedItems(int page, int size) {
        return toSavedPage(studyItemRepository.findNotedItems(currentUser.getUserId(), PageRequest.of(page, size)), page, size);
    }

    private SavedPageResponse toSavedPage(Page<StudyItemRepository.SavedItemRow> rows, int page, int size) {
        Map<Long, ItemProgressResponse> progress =
                findProgress(rows.getContent().stream().map(StudyItemRepository.SavedItemRow::getId).toList());
        List<SavedItemResponse> items = rows.getContent().stream()
                .map(row -> new SavedItemResponse(row.getId(), row.getTitle(), row.getDifficulty(),
                        progress.getOrDefault(row.getId(), ItemProgressResponse.NOT_STARTED).bookmarked(),
                        row.getNotesHtml(), row.getTopicId(), row.getTopicName(), row.getSubtopicId(),
                        row.getSubtopicName()))
                .toList();
        return new SavedPageResponse(items, page, size, rows.getTotalElements(), rows.getTotalPages());
    }

    @Transactional(readOnly = true)
    public ItemResponse getItem(Long itemId) {
        StudyItemEntity item = findOwnedItem(itemId);
        return toResponse(item, subtopicService.findOwnedSubtopic(item.getSubtopicId()));
    }

    /** Ids of the topic's questions, limited to {@code subtopicIds} unless that is empty. */
    @Transactional(readOnly = true)
    public List<Long> findPracticeItemIds(Long topicId, Collection<Long> subtopicIds, Difficulty difficulty) {
        boolean any = subtopicIds.isEmpty();
        return studyItemRepository.findPracticeIds(currentUser.getUserId(), topicId, any,
                any ? List.of(-1L) : subtopicIds, difficulty);
    }

    /** Adds HTML at the end of the question's notes. */
    @Transactional
    public void appendNotes(Long itemId, String html) {
        StudyItemEntity item = findOwnedItem(itemId);
        String notes = item.getNotesHtml() == null ? "" : item.getNotesHtml();
        item.setNotesHtml(htmlSanitizer.sanitizeHtml(notes + html));
        studyItemRepository.save(item);
    }

    @Transactional
    public ItemResponse createItem(ItemRequest request) {
        return createItem(request, new StudyItemEntity(ItemSource.MANUAL));
    }

    /** Creates an item from an approved import candidate: source IMPORT, linked to the job. */
    @Transactional
    public ItemResponse createImportedItem(ItemRequest request, Long importJobId) {
        return createItem(request, StudyItemEntity.fromImport(importJobId));
    }

    /** A question copied from the shared catalog; the HTML is cleaned like every other item. */
    public record CatalogQuestionTemplate(String title, String questionHtml, String answerHtml,
                                          String explanationHtml, List<String> choices, Integer correctOption,
                                          Difficulty difficulty, List<String> tags) {
    }

    /** Creates the questions in the subtopic after its existing items, source CATALOG; returns how many were created. */
    @Transactional
    public int createCatalogQuestions(Long subtopicId, List<CatalogQuestionTemplate> questions) {
        for (CatalogQuestionTemplate question : questions) {
            ItemRequest request = new ItemRequest(subtopicId, ItemType.QUESTION, question.title(),
                    question.questionHtml(), question.answerHtml(), null, question.difficulty(), question.tags(), null, null, null, null);
            StudyItemEntity item = new StudyItemEntity(ItemSource.CATALOG);
            item.setExplanationHtml(htmlSanitizer.sanitizeHtml(question.explanationHtml()));
            item.describeChoices(question.choices().isEmpty() ? null : String.join("\n", question.choices()),
                    question.correctOption());
            createItem(request, item);
        }
        return questions.size();
    }

    /**
     * Ids of existing items in the topic with the given content hashes ({@link ItemContent#computeContentHash}),
     * keyed by hash; used to flag duplicate import candidates.
     */
    @Transactional(readOnly = true)
    public Map<String, Long> findItemIdsByContentHash(Long topicId, Collection<String> contentHashes) {
        if (contentHashes.isEmpty()) {
            return Map.of();
        }
        return studyItemRepository.findContentHashMatches(topicId, contentHashes).stream()
                .collect(Collectors.toMap(StudyItemRepository.ContentHashMatch::getContentHash,
                        StudyItemRepository.ContentHashMatch::getItemId));
    }

    /**
     * Items of the subtopic's topic that have the same question as the one being written (same
     * {@link ItemContent#computeContentHash content hash}), at most {@value #MAX_DUPLICATES}.
     */
    @Transactional(readOnly = true)
    public List<DuplicateItemResponse> findDuplicateItems(DuplicateCheckRequest request) {
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(request.subtopicId());
        String contentHash = ItemContent.computeContentHash(request.title(),
                htmlSanitizer.sanitizeHtml(request.questionHtml()));
        Long excludedItemId = Objects.requireNonNullElse(request.itemId(), -1L);
        return studyItemRepository.findDuplicates(subtopic.getTopicId(), contentHash, excludedItemId,
                        PageRequest.of(0, MAX_DUPLICATES)).stream()
                .map(row -> new DuplicateItemResponse(row.getId(), row.getTitle(), row.getSubtopicId(), row.getSubtopicName()))
                .toList();
    }

    private ItemResponse createItem(ItemRequest request, StudyItemEntity item) {
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(request.subtopicId());
        applyRequest(item, request, subtopic);
        item.setSortOrder(request.sortOrder() != null
                ? request.sortOrder()
                : studyItemRepository.findMaxSortOrder(subtopic.getId()) + 1);
        StudyItemEntity saved = studyItemRepository.save(item);
        linkMedia(saved);
        return toResponse(saved, subtopic);
    }

    /** Replaces every field; changing {@code subtopicId} moves the item to another subtopic of the current user. */
    @Transactional
    public ItemResponse replaceItem(Long itemId, ItemRequest request) {
        StudyItemEntity item = findOwnedItem(itemId);
        requireAllowedToChange(item, "edit a question");
        SubtopicEntity subtopic = subtopicService.findOwnedSubtopic(request.subtopicId());
        boolean subtopicChanged = !subtopic.getId().equals(item.getSubtopicId());
        applyRequest(item, request, subtopic);
        if (request.sortOrder() != null) {
            item.setSortOrder(request.sortOrder());
        } else if (subtopicChanged) {
            item.setSortOrder(studyItemRepository.findMaxSortOrder(subtopic.getId()) + 1);
        }
        StudyItemEntity saved = studyItemRepository.saveAndFlush(item);
        linkMedia(saved);
        return toResponse(saved, subtopic);
    }

    /** Deletes the item and the images used in it. */
    @Transactional
    public void deleteItem(Long itemId) {
        StudyItemEntity item = findOwnedItem(itemId);
        requireAllowedToChange(item, "delete a question");
        mediaService.deleteItemMedia(item.getId());
        studyItemRepository.delete(item);
    }

    /** A note stays its owner's to change; everything else is study content. */
    private void requireAllowedToChange(StudyItemEntity item, String action) {
        if (item.getItemType() != ItemType.NOTE) {
            currentUser.requireAdmin(action);
        }
    }

    private void linkMedia(StudyItemEntity item) {
        Set<Long> mediaIds = new LinkedHashSet<>();
        mediaIds.addAll(htmlSanitizer.findMediaIds(item.getQuestionHtml()));
        mediaIds.addAll(htmlSanitizer.findMediaIds(item.getAnswerHtml()));
        mediaIds.addAll(htmlSanitizer.findMediaIds(item.getNotesHtml()));
        mediaService.linkItemMedia(item.getId(), mediaIds);
    }

    /** Returns the item if its subtopic belongs to the current user; other users' items are reported as missing. */
    @Transactional(readOnly = true)
    public StudyItemEntity findOwnedItem(Long itemId) {
        StudyItemEntity item = studyItemRepository.findById(itemId)
                .orElseThrow(() -> itemNotFound(itemId));
        try {
            subtopicService.findOwnedSubtopic(item.getSubtopicId());
        } catch (NoSuchElementException exception) {
            throw itemNotFound(itemId);
        }
        return item;
    }

    private NoSuchElementException itemNotFound(Long itemId) {
        return new NoSuchElementException("Item " + itemId + " not found");
    }

    private void applyRequest(StudyItemEntity item, ItemRequest request, SubtopicEntity subtopic) {
        String title = request.title().strip();
        String questionHtml = htmlSanitizer.sanitizeHtml(request.questionHtml());
        String answerHtml = htmlSanitizer.sanitizeHtml(request.answerHtml());
        item.placeInSubtopic(subtopic.getId(), subtopic.getTopicId(), currentUser.getUserId());
        item.setItemType(request.itemType());
        applyChoices(item, request);
        item.setTitle(title);
        item.setQuestionHtml(questionHtml);
        item.setAnswerHtml(answerHtml);
        item.setNotesHtml(htmlSanitizer.sanitizeHtml(request.notesHtml()));
        // Search covers the explanation as well as the short answer.
        item.setAnswerPlain(ItemContent.toPlainText(Objects.requireNonNullElse(answerHtml, "")
                + Objects.requireNonNullElse(item.getExplanationHtml(), "")));
        item.setDifficulty(request.difficulty() != null ? request.difficulty() : Difficulty.MEDIUM);
        item.setContentHash(ItemContent.computeContentHash(title, questionHtml));
        List<String> tags = new ArrayList<>(Objects.requireNonNullElse(request.tags(), List.of()));
        String choiceTag = QuestionKind.MULTIPLE_CHOICE.tag();
        if (!item.getChoices().isEmpty() && tags.stream().noneMatch(choiceTag::equalsIgnoreCase)) {
            tags.add(choiceTag);
        } else if (item.getChoices().isEmpty() && request.choices() != null) {
            tags.removeIf(choiceTag::equalsIgnoreCase);
        }
        item.replaceTags(resolveTags(tags));
    }

    /** Null leaves the options and the explanation as they are; an empty list or blank text removes them. */
    private void applyChoices(StudyItemEntity item, ItemRequest request) {
        if (request.explanationHtml() != null) {
            String explanation = htmlSanitizer.sanitizeHtml(request.explanationHtml());
            item.setExplanationHtml(explanation == null || explanation.isBlank() ? null : explanation);
        }
        List<String> choices = request.choices();
        if (choices == null) {
            return;
        }
        if (choices.isEmpty()) {
            item.describeChoices(null, null);
            return;
        }
        Integer correct = request.correctOption();
        if (choices.size() < 2 || correct == null || correct < 0 || correct >= choices.size()) {
            throw new IllegalArgumentException("Multiple choice needs 2 to 6 options and which one is right");
        }
        item.describeChoices(choices.stream().map(each -> each.replaceAll("\\s+", " ").strip())
                .collect(Collectors.joining("\n")), correct);
    }

    /** Finds the user's tags by name and creates the missing ones. */
    private Set<TagEntity> resolveTags(List<String> requestedTags) {
        if (requestedTags == null || requestedTags.isEmpty()) {
            return Set.of();
        }
        long userId = currentUser.getUserId();
        Set<String> names = requestedTags.stream().map(this::normalizeTag)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, TagEntity> existingByName = tagRepository.findByUserIdAndNameIn(userId, names).stream()
                .collect(Collectors.toMap(TagEntity::getName, Function.identity()));
        Set<TagEntity> tags = new HashSet<>(existingByName.values());
        for (String name : names) {
            if (!existingByName.containsKey(name)) {
                tags.add(tagRepository.save(new TagEntity(userId, name)));
            }
        }
        return tags;
    }

    private String normalizeTag(String tag) {
        return tag.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    private static List<String> sortedTagNames(StudyItemEntity item) {
        return item.getTags().stream().map(TagEntity::getName).sorted().toList();
    }

    /** The current user's status of each item (items without progress are left out, meaning NOT_STARTED). */
    @Transactional(readOnly = true)
    public Map<Long, ItemStatus> findItemStatuses(List<Long> itemIds) {
        Map<Long, ItemStatus> statuses = new HashMap<>();
        findProgress(itemIds).forEach((itemId, progress) -> statuses.put(itemId, progress.status()));
        return statuses;
    }

    private Map<Long, ItemProgressResponse> findProgress(List<Long> itemIds) {
        if (itemIds.isEmpty()) {
            return Map.of();
        }
        return studyItemRepository.findItemProgress(currentUser.getUserId(), itemIds).stream()
                .collect(Collectors.toMap(StudyItemRepository.ItemProgressRow::getItemId, ItemService::toProgress));
    }

    private static ItemProgressResponse toProgress(StudyItemRepository.ItemProgressRow row) {
        Integer confidence = row.getConfidence() == null ? null : row.getConfidence().intValue();
        return new ItemProgressResponse(row.getStatus(), confidence, row.isBookmarked(), row.getReviewCount(),
                row.getLastReviewedAt(), row.getNextReviewAt());
    }

    private ItemSummaryResponse toSummary(StudyItemEntity item, ItemProgressResponse progress,
                                          Boolean lastAnswerCorrect) {
        boolean hasAnswer = item.getAnswerPlain() != null || item.getAnswerHtml() != null;
        return new ItemSummaryResponse(item.getId(), item.getSubtopicId(), item.getItemType(), item.getTitle(),
                item.getDifficulty(), sortedTagNames(item), item.getSortOrder(), hasAnswer, progress.status(),
                progress.bookmarked(), item.getUpdatedAt(), lastAnswerCorrect);
    }

    private ItemResponse toResponse(StudyItemEntity item, SubtopicEntity subtopic) {
        List<Long> itemIds = studyItemRepository.findItemIdsInOrder(subtopic.getId());
        int position = itemIds.indexOf(item.getId());
        Long previousItemId = position > 0 ? itemIds.get(position - 1) : null;
        Long nextItemId = position >= 0 && position < itemIds.size() - 1 ? itemIds.get(position + 1) : null;
        ItemProgressResponse progress = findProgress(List.of(item.getId()))
                .getOrDefault(item.getId(), ItemProgressResponse.NOT_STARTED);
        return new ItemResponse(item.getId(), subtopic.getId(), subtopic.getTopicId(), item.getItemType(),
                item.getTitle(), item.getQuestionHtml(), item.getAnswerHtml(), item.getNotesHtml(),
                item.getDifficulty(), item.getSource(), sortedTagNames(item), item.getSortOrder(),
                previousItemId, nextItemId, progress, item.getCreatedAt(), item.getUpdatedAt(),
                item.getChoices(), item.getCorrectOption(), item.getExplanationHtml());
    }
}
